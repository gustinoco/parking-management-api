package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.repository.RevenueRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.time.Instant

@Repository
class RevenueJdbcRepository(
    private val jdbcTemplate: NamedParameterJdbcTemplate,
) : RevenueRepository {

    override fun sumBySectorAndExitTime(
        sectorId: String,
        startTime: Instant,
        endTime: Instant,
    ): BigDecimal {
        val parameters = MapSqlParameterSource()
            .addValue("sectorId", sectorId)
            .addValue("startTime", startTime)
            .addValue("endTime", endTime)

        return requireNotNull(
            jdbcTemplate.queryForObject(REVENUE_SQL, parameters, BigDecimal::class.java),
        ).setScale(2)
    }

    private companion object {
        val REVENUE_SQL = """
            SELECT COALESCE(SUM(parking_sessions.amount), 0)
            FROM parking_sessions
            INNER JOIN parking_spots ON parking_spots.id = parking_sessions.spot_id
            WHERE parking_sessions.status = 'EXITED'
              AND parking_spots.sector_id = :sectorId
              AND parking_sessions.exit_time >= :startTime
              AND parking_sessions.exit_time < :endTime
        """.trimIndent()
    }
}
