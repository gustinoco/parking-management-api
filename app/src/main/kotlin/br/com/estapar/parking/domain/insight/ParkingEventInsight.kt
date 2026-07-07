package br.com.estapar.parking.domain.insight

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.EventType
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.GarageEvent
import br.com.estapar.parking.domain.event.ParkedEvent
import br.com.estapar.parking.domain.parking.ParkingSession
import br.com.estapar.parking.exception.ErrorMessages
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant

@JvmRecord
data class ParkingEventInsight(
    val eventId: String,
    val sessionId: Long,
    val eventType: EventType,
    val licensePlate: String,
    val sectorId: String?,
    val spotId: Long?,
    val occurredAt: Instant,
    val processedAt: Instant,
    val entryTime: Instant,
    val durationMinutes: Long?,
    val priceFactor: BigDecimal,
    val basePriceSnapshot: BigDecimal?,
    val amount: BigDecimal?,
    val insightVersion: Short = 1,
) {
    companion object {
        fun from(
            eventId: String,
            event: GarageEvent,
            session: ParkingSession,
            sectorId: String?,
            processedAt: Instant,
        ) = ParkingEventInsight(
            eventId = eventId,
            sessionId = requireNotNull(session.id) { ErrorMessages.PERSISTED_PARKING_SESSION_ID_REQUIRED },
            eventType = event.type,
            licensePlate = session.licensePlate,
            sectorId = sectorId,
            spotId = session.spotId,
            occurredAt = when (event) {
                is EntryEvent -> event.entryTime
                is ParkedEvent -> processedAt
                is ExitEvent -> event.exitTime
            },
            processedAt = processedAt,
            entryTime = session.entryTime,
            durationMinutes = session.exitTime?.let { Duration.between(session.entryTime, it).toMinutes() },
            priceFactor = session.priceFactor,
            basePriceSnapshot = session.basePriceSnapshot,
            amount = session.amount,
        )
    }
}
