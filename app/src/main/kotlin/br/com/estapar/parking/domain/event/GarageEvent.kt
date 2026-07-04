package br.com.estapar.parking.domain.event

sealed interface GarageEvent {
    val licensePlate: String
    val type: EventType
}
