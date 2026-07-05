package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.repository.entity.SectorEntity
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.repository.CrudRepository
import org.springframework.data.repository.query.Param

interface SectorJdbcRepository : CrudRepository<SectorEntity, String> {

    @Query(
        """
        SELECT sector_id, base_price, max_capacity
        FROM sectors
        ORDER BY sector_id
        FOR UPDATE
        """,
    )
    fun lockAll(): List<SectorEntity>

    @Query(
        """
        SELECT sectors.sector_id, sectors.base_price, sectors.max_capacity
        FROM sectors
        INNER JOIN parking_spots ON parking_spots.sector_id = sectors.sector_id
        WHERE parking_spots.id = :spotId
        """,
    )
    fun findBySpotId(@Param("spotId") spotId: Long): SectorEntity?
}
