package br.com.estapar.parking.client.garage.http.dto

import br.com.estapar.parking.domain.garage.ParkingSpot

@JvmRecord
data class ParkingSpotResponse(
    val id: Long,
    val sector: String,
    val lat: Double,
    val lng: Double,
) {
    fun toDomain() = ParkingSpot(
        id = id,
        sectorId = sector,
        latitude = lat,
        longitude = lng,
    )
}
