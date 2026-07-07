package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.domain.event.EventType
import br.com.estapar.parking.repository.ProcessedWebhookEventRepository
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class ProcessedWebhookEventJdbcRepository(
    private val jdbcTemplate: NamedParameterJdbcTemplate,
) : ProcessedWebhookEventRepository {

    override fun exists(eventId: String): Boolean = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM processed_webhook_events WHERE event_id = :eventId",
        mapOf("eventId" to eventId),
        Long::class.java,
    ) != 0L

    override fun save(eventId: String, eventType: EventType, licensePlate: String) {
        val parameters = MapSqlParameterSource()
            .addValue("eventId", eventId)
            .addValue("eventType", eventType.name)
            .addValue("licensePlate", licensePlate)

        jdbcTemplate.update(
            """
            INSERT IGNORE INTO processed_webhook_events (event_id, event_type, license_plate)
            VALUES (:eventId, :eventType, :licensePlate)
            """.trimIndent(),
            parameters,
        )
    }
}
