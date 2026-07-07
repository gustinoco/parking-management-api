package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.domain.insight.ParkingEventInsight
import br.com.estapar.parking.repository.ParkingEventInsightRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.ResultSet

@Repository
class ParkingEventInsightJdbcRepository(
    private val jdbcTemplate: NamedParameterJdbcTemplate,
) : ParkingEventInsightRepository {

    override fun save(insight: ParkingEventInsight) {
        val parameters = MapSqlParameterSource()
            .addValue("eventId", insight.eventId)
            .addValue("sessionId", insight.sessionId)
            .addValue("eventType", insight.eventType.name)
            .addValue("licensePlate", insight.licensePlate)
            .addValue("sectorId", insight.sectorId)
            .addValue("spotId", insight.spotId)
            .addValue("occurredAt", insight.occurredAt)
            .addValue("processedAt", insight.processedAt)
            .addValue("entryTime", insight.entryTime)
            .addValue("durationMinutes", insight.durationMinutes)
            .addValue("priceFactor", insight.priceFactor)
            .addValue("basePriceSnapshot", insight.basePriceSnapshot)
            .addValue("amount", insight.amount)
            .addValue("insightVersion", insight.insightVersion)

        jdbcTemplate.update(
            """
            INSERT INTO parking_event_insights (
                event_id, session_id, event_type, license_plate, sector_id,
                spot_id, occurred_at, processed_at, entry_time, duration_minutes,
                price_factor, base_price_snapshot, amount, insight_version
            ) VALUES (
                :eventId, :sessionId, :eventType, :licensePlate, :sectorId,
                :spotId, :occurredAt, :processedAt, :entryTime, :durationMinutes,
                :priceFactor, :basePriceSnapshot, :amount, :insightVersion
            ) AS incoming
            ON DUPLICATE KEY UPDATE event_id = incoming.event_id
            """.trimIndent(),
            parameters,
        )
    }

    override fun findRecent(limit: Int): List<ParkingEventInsight> = jdbcTemplate.query(
        """
        SELECT event_id, session_id, event_type, license_plate, sector_id,
               spot_id, occurred_at, processed_at, entry_time, duration_minutes,
               price_factor, base_price_snapshot, amount, insight_version
        FROM parking_event_insights
        ORDER BY processed_at DESC, event_id DESC
        LIMIT :limit
        """.trimIndent(),
        mapOf("limit" to limit),
    ) { resultSet, _ -> resultSet.toInsight() }

    private fun ResultSet.toInsight() = ParkingEventInsight(
        eventId = getString("event_id"),
        sessionId = getLong("session_id"),
        eventType = br.com.estapar.parking.domain.event.EventType.valueOf(getString("event_type")),
        licensePlate = getString("license_plate"),
        sectorId = getString("sector_id"),
        spotId = getObject("spot_id", Long::class.java),
        occurredAt = getTimestamp("occurred_at").toInstant(),
        processedAt = getTimestamp("processed_at").toInstant(),
        entryTime = getTimestamp("entry_time").toInstant(),
        durationMinutes = getObject("duration_minutes", Long::class.java),
        priceFactor = getBigDecimal("price_factor"),
        basePriceSnapshot = getBigDecimal("base_price_snapshot"),
        amount = getBigDecimal("amount"),
        insightVersion = getShort("insight_version"),
    )
}
