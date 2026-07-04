package br.com.estapar.parking.domain.garage

@JvmRecord
data class ParkingSpot(
    val id: Long,
    val sectorId: String,
    val latitude: Double,
    val longitude: Double,
)
