package br.com.estapar.parking.service.webhook

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.GarageEvent
import br.com.estapar.parking.domain.event.ParkedEvent
import br.com.estapar.parking.domain.event.ParkingEventMessage
import br.com.estapar.parking.domain.event.WebhookEventFingerprint
import br.com.estapar.parking.exception.GarageFullException
import br.com.estapar.parking.exception.GarageNotConfiguredException
import br.com.estapar.parking.exception.ErrorMessages
import br.com.estapar.parking.exception.InvalidParkingTransitionException
import br.com.estapar.parking.exception.ParkingSessionNotFoundException
import br.com.estapar.parking.exception.ParkingSectorNotFoundException
import br.com.estapar.parking.exception.ParkingSpotNotFoundException
import br.com.estapar.parking.exception.ParkingSpotOccupiedException
import br.com.estapar.parking.domain.insight.ParkingEventInsight
import br.com.estapar.parking.domain.parking.ParkingSession
import br.com.estapar.parking.domain.parking.ParkingSessionStatus
import br.com.estapar.parking.domain.pricing.DynamicPricingPolicy
import br.com.estapar.parking.domain.pricing.ParkingFeePolicy
import br.com.estapar.parking.repository.GarageRepository
import br.com.estapar.parking.repository.ParkingSessionRepository
import br.com.estapar.parking.repository.ParkingEventInsightRepository
import br.com.estapar.parking.repository.OutboxRepository
import br.com.estapar.parking.repository.ProcessedWebhookEventRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.Locale

@Service
class WebhookService(
    private val garageRepository: GarageRepository,
    private val parkingSessionRepository: ParkingSessionRepository,
    private val processedEventRepository: ProcessedWebhookEventRepository,
    private val insightRepository: ParkingEventInsightRepository,
    private val outboxRepository: OutboxRepository,
    private val clock: Clock,
) {
    @Transactional
    fun process(event: GarageEvent) {
        val eventId = WebhookEventFingerprint.from(event)
        if (processedEventRepository.exists(eventId)) return

        val session = when (event) {
            is EntryEvent -> processEntry(event)
            is ParkedEvent -> processParked(event)
            is ExitEvent -> processExit(event)
        }

        val processedAt = clock.instant()
        val sectorId = session.spotId
            ?.let(garageRepository::findSectorBySpotId)
            ?.id
        val insight = ParkingEventInsight.from(
            eventId = eventId,
            event = event,
            session = session,
            sectorId = sectorId,
            processedAt = processedAt,
        )

        processedEventRepository.save(
            eventId = eventId,
            eventType = event.type,
            licensePlate = normalizeLicensePlate(event.licensePlate),
        )
        insightRepository.save(insight)
        outboxRepository.save(ParkingEventMessage.from(insight))
    }

    private fun processEntry(event: EntryEvent): ParkingSession {
        val sectors = garageRepository.lockSectors()
        if (sectors.isEmpty()) throw GarageNotConfiguredException()

        val licensePlate = normalizeLicensePlate(event.licensePlate)

        val activeSession = parkingSessionRepository.findActiveByLicensePlateForUpdate(licensePlate)
        if (activeSession != null) return activeSession

        val capacity = sectors.sumOf { it.maxCapacity.toLong() }
        val activeVehicles = parkingSessionRepository.countActive()
        if (activeVehicles >= capacity) throw GarageFullException()

        return parkingSessionRepository.save(
            ParkingSession.entered(
                licensePlate = licensePlate,
                entryTime = event.entryTime,
                priceFactor = DynamicPricingPolicy.factor(activeVehicles, capacity),
            ),
        )
    }

    private fun processParked(event: ParkedEvent): ParkingSession {
        val licensePlate = normalizeLicensePlate(event.licensePlate)
        val session = parkingSessionRepository.findActiveByLicensePlateForUpdate(licensePlate)
            ?: throw ParkingSessionNotFoundException(licensePlate)
        val spot = garageRepository.findSpotByCoordinatesForUpdate(event.latitude, event.longitude)
            ?: throw ParkingSpotNotFoundException(event.latitude, event.longitude)

        if (session.status == ParkingSessionStatus.PARKED) {
            if (session.spotId == spot.id) return session
            throw InvalidParkingTransitionException(
                ErrorMessages.vehicleAlreadyParkedAtSpot(licensePlate, session.spotId),
            )
        }

        val occupyingSession = parkingSessionRepository.findActiveBySpotIdForUpdate(spot.id)
        if (occupyingSession != null && occupyingSession.licensePlate != licensePlate) {
            throw ParkingSpotOccupiedException(spot.id)
        }

        val sector = garageRepository.findSectorBySpotId(spot.id)
            ?: throw ParkingSectorNotFoundException(spot.id)

        return parkingSessionRepository.save(session.parkedAt(spot.id, sector.basePrice))
    }

    private fun processExit(event: ExitEvent): ParkingSession {
        val licensePlate = normalizeLicensePlate(event.licensePlate)
        val session = parkingSessionRepository.findActiveByLicensePlateForUpdate(licensePlate)

        if (session == null) {
            val latestSession = parkingSessionRepository.findLatestByLicensePlate(licensePlate)
            if (latestSession?.status == ParkingSessionStatus.EXITED && latestSession.exitTime == event.exitTime) {
                return latestSession
            }
            throw ParkingSessionNotFoundException(licensePlate)
        }

        if (session.status != ParkingSessionStatus.PARKED || session.spotId == null) {
            throw InvalidParkingTransitionException(
                ErrorMessages.vehicleCannotExitBeforeParking(licensePlate),
            )
        }

        val basePrice = requireNotNull(session.basePriceSnapshot) {
            ErrorMessages.missingBasePriceSnapshot(session.id)
        }
        val amount = ParkingFeePolicy.calculate(
            entryTime = session.entryTime,
            exitTime = event.exitTime,
            basePrice = basePrice,
            priceFactor = session.priceFactor,
        )

        return parkingSessionRepository.save(session.exitedAt(event.exitTime, amount))
    }

    private fun normalizeLicensePlate(licensePlate: String): String {
        val normalizedLicensePlate = licensePlate.trim().uppercase(Locale.ROOT)
        require(normalizedLicensePlate.isNotEmpty()) { ErrorMessages.LICENSE_PLATE_REQUIRED }
        return normalizedLicensePlate
    }
}
