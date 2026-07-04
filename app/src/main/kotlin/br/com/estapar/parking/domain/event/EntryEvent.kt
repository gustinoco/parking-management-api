package br.com.estapar.parking.domain.event

import java.time.Instant

@JvmRecord
data class EntryEvent(
    override val licensePlate: String,
    val entryTime: Instant,
) : GarageEvent {
    override val type: EventType
        get() = EventType.ENTRY
}
