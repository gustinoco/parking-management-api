package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.domain.garage.ParkingSpot
import br.com.estapar.parking.domain.garage.Sector

interface GarageRepository {
    fun save(configuration: GarageConfiguration)

    fun findConfiguration(): GarageConfiguration?

    fun lockSectors(): List<Sector>

    fun findSpotByCoordinatesForUpdate(latitude: Double, longitude: Double): ParkingSpot?

    fun findSectorBySpotId(spotId: Long): Sector?
}
