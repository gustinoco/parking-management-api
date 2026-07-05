package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.repository.entity.SectorEntity
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.repository.CrudRepository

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
}
