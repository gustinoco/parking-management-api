package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.repository.entity.ParkingSpotEntity
import br.com.estapar.parking.repository.entity.SectorEntity
import br.com.estapar.parking.repository.jdbc.ParkingSpotJdbcRepository
import br.com.estapar.parking.repository.jdbc.SectorJdbcRepository
import org.springframework.data.jdbc.core.JdbcAggregateTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class GarageJdbcRepository(
    private val sectorRepository: SectorJdbcRepository,
    private val parkingSpotRepository: ParkingSpotJdbcRepository,
    private val jdbcAggregateTemplate: JdbcAggregateTemplate,
) : GarageRepository {

    @Transactional
    override fun replace(configuration: GarageConfiguration) {
        parkingSpotRepository.deleteAll()
        sectorRepository.deleteAll()

        jdbcAggregateTemplate.insertAll(configuration.sectors.map(SectorEntity::fromDomain))
        jdbcAggregateTemplate.insertAll(configuration.spots.map(ParkingSpotEntity::fromDomain))
    }

    @Transactional(readOnly = true)
    override fun findConfiguration(): GarageConfiguration? {
        val sectors = sectorRepository.findAll().map(SectorEntity::toDomain)
        val spots = parkingSpotRepository.findAll().map(ParkingSpotEntity::toDomain)

        if (sectors.isEmpty() && spots.isEmpty()) {
            return null
        }

        return GarageConfiguration(
            sectors = sectors,
            spots = spots,
        )
    }
}
