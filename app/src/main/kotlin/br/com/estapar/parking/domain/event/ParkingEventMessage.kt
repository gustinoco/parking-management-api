package br.com.estapar.parking.domain.event

import br.com.estapar.parking.domain.parking.ParkingSession
import java.math.BigDecimal
import java.time.Instant

@JvmRecord
data class ParkingEventMessage(
    val eventId: String,
    val eventType: EventType,
    val licensePlate: String,
    val occurredAt: Instant,
    val spotId: Long?,
    val amount: BigDecimal?,
) {
    companion object {
        fun from(
            eventId: String,
            event: GarageEvent,
            session: ParkingSession,
            processedAt: Instant,
        ) = ParkingEventMessage(
            eventId = eventId,
            eventType = event.type,
            licensePlate = session.licensePlate,
            occurredAt = when (event) {
                is EntryEvent -> event.entryTime
                is ParkedEvent -> processedAt
                is ExitEvent -> event.exitTime
            },
            spotId = session.spotId,
            amount = session.amount,
        )
    }
}
