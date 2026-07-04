package br.com.estapar.parking.domain.garage

@JvmRecord
data class GarageConfiguration(
    val sectors: List<Sector>,
    val spots: List<ParkingSpot>,
)
