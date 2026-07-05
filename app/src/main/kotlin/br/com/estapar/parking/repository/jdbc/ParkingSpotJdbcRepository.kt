package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.repository.entity.ParkingSpotEntity
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.repository.CrudRepository
import org.springframework.data.repository.query.Param

interface ParkingSpotJdbcRepository : CrudRepository<ParkingSpotEntity, Long> {

    @Query(
        """
        SELECT id, sector_id, latitude, longitude
        FROM parking_spots
        WHERE latitude = :latitude AND longitude = :longitude
        LIMIT 1
        FOR UPDATE
        """,
    )
    fun findByCoordinatesForUpdate(
        @Param("latitude") latitude: Double,
        @Param("longitude") longitude: Double,
    ): ParkingSpotEntity?
}
