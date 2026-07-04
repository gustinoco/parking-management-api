package br.com.estapar.parking.domain.event

import java.time.Instant

@JvmRecord
data class ExitEvent(
    override val licensePlate: String,
    val exitTime: Instant,
) : GarageEvent {
    override val type: EventType
        get() = EventType.EXIT
}
