package br.com.estapar.parking.configuration

import br.com.estapar.parking.domain.garage.ParkingSpot
import br.com.estapar.parking.domain.garage.Sector

@JvmRecord
data class GarageConfiguration(
    val sectors: List<Sector>,
    val spots: List<ParkingSpot>,
)