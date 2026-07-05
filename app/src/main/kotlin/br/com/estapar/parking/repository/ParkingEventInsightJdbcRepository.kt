package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.insight.ParkingEventInsight
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository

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
}
