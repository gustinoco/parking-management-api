package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.repository.entity.ParkingSpotEntity
import br.com.estapar.parking.repository.entity.SectorEntity
import br.com.estapar.parking.repository.jdbc.ParkingSpotJdbcRepository
import br.com.estapar.parking.repository.jdbc.SectorJdbcRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class GarageJdbcRepository(
    private val sectorRepository: SectorJdbcRepository,
    private val parkingSpotRepository: ParkingSpotJdbcRepository,
    private val jdbcTemplate: NamedParameterJdbcTemplate,
) : GarageRepository {

    @Transactional
    override fun save(configuration: GarageConfiguration) {
        upsertSectors(configuration)
        upsertParkingSpots(configuration)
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

    override fun lockSectors() = sectorRepository.lockAll().map(SectorEntity::toDomain)

    override fun findSpotByCoordinatesForUpdate(
        latitude: Double,
        longitude: Double,
    ) = parkingSpotRepository.findByCoordinatesForUpdate(latitude, longitude)?.toDomain()

    override fun findSectorBySpotId(spotId: Long) = sectorRepository.findBySpotId(spotId)?.toDomain()

    private fun upsertSectors(configuration: GarageConfiguration) {
        if (configuration.sectors.isEmpty()) return

        val parameters = configuration.sectors.map { sector ->
            MapSqlParameterSource()
                .addValue("sectorId", sector.id)
                .addValue("basePrice", sector.basePrice)
                .addValue("maxCapacity", sector.maxCapacity)
        }.toTypedArray()

        jdbcTemplate.batchUpdate(UPSERT_SECTOR_SQL, parameters)
    }

    private fun upsertParkingSpots(configuration: GarageConfiguration) {
        if (configuration.spots.isEmpty()) return

        val parameters = configuration.spots.map { spot ->
            MapSqlParameterSource()
                .addValue("id", spot.id)
                .addValue("sectorId", spot.sectorId)
                .addValue("latitude", spot.latitude)
                .addValue("longitude", spot.longitude)
        }.toTypedArray()

        jdbcTemplate.batchUpdate(UPSERT_PARKING_SPOT_SQL, parameters)
    }

    private companion object {
        val UPSERT_SECTOR_SQL = """
            INSERT INTO sectors (sector_id, base_price, max_capacity)
            VALUES (:sectorId, :basePrice, :maxCapacity) AS incoming
            ON DUPLICATE KEY UPDATE
                base_price = incoming.base_price,
                max_capacity = incoming.max_capacity
        """.trimIndent()

        val UPSERT_PARKING_SPOT_SQL = """
            INSERT INTO parking_spots (id, sector_id, latitude, longitude)
            VALUES (:id, :sectorId, :latitude, :longitude) AS incoming
            ON DUPLICATE KEY UPDATE
                sector_id = incoming.sector_id,
                latitude = incoming.latitude,
                longitude = incoming.longitude
        """.trimIndent()
    }
}
