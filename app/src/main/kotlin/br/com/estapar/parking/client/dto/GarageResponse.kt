package br.com.estapar.parking.client.dto

import br.com.estapar.parking.domain.garage.GarageConfiguration

@JvmRecord
data class GarageResponse(
    val garage: List<SectorResponse>,
    val spots: List<ParkingSpotResponse>,
) {
    fun toDomain() = GarageConfiguration(
        sectors = garage.map(SectorResponse::toDomain),
        spots = spots.map(ParkingSpotResponse::toDomain),
    )
}
