package br.com.estapar.parking.domain.event

@JvmRecord
data class ParkedEvent(
    override val licensePlate: String,
    val latitude: Double,
    val longitude: Double,
) : GarageEvent {
    override val type: EventType
        get() = EventType.PARKED
}
