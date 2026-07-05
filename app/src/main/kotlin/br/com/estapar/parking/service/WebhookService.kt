package br.com.estapar.parking.service

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.GarageEvent
import br.com.estapar.parking.domain.event.ParkedEvent
import br.com.estapar.parking.domain.exception.GarageFullException
import br.com.estapar.parking.domain.exception.GarageNotConfiguredException
import br.com.estapar.parking.domain.parking.ParkingSession
import br.com.estapar.parking.domain.pricing.DynamicPricingPolicy
import br.com.estapar.parking.repository.GarageRepository
import br.com.estapar.parking.repository.ParkingSessionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale

@Service
class WebhookService(
    private val garageRepository: GarageRepository,
    private val parkingSessionRepository: ParkingSessionRepository,
) {
    @Transactional
    fun process(event: GarageEvent) {
        when (event) {
            is EntryEvent -> processEntry(event)
            is ParkedEvent -> Unit
            is ExitEvent -> Unit
        }
    }

    private fun processEntry(event: EntryEvent) {
        val sectors = garageRepository.lockSectors()
        if (sectors.isEmpty()) throw GarageNotConfiguredException()

        val licensePlate = event.licensePlate.trim().uppercase(Locale.ROOT)
        require(licensePlate.isNotEmpty()) { "License plate must not be blank" }

        val activeSession = parkingSessionRepository.findActiveByLicensePlateForUpdate(licensePlate)
        if (activeSession != null) return

        val capacity = sectors.sumOf { it.maxCapacity.toLong() }
        val activeVehicles = parkingSessionRepository.countActive()
        if (activeVehicles >= capacity) throw GarageFullException()

        parkingSessionRepository.save(
            ParkingSession.entered(
                licensePlate = licensePlate,
                entryTime = event.entryTime,
                priceFactor = DynamicPricingPolicy.factor(activeVehicles, capacity),
            ),
        )
    }
}
