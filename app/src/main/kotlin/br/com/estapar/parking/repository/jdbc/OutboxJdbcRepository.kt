package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.domain.event.OutboxEvent
import br.com.estapar.parking.domain.event.ParkingEventMessage
import br.com.estapar.parking.repository.OutboxRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.Instant

@Repository
class OutboxJdbcRepository(
    private val jdbcTemplate: NamedParameterJdbcTemplate,
    private val objectMapper: ObjectMapper,
) : OutboxRepository {

    override fun save(message: ParkingEventMessage) {
        val parameters = MapSqlParameterSource()
            .addValue("eventId", message.eventId)
            .addValue("aggregateKey", message.licensePlate)
            .addValue("eventType", message.eventType.name)
            .addValue("payload", objectMapper.writeValueAsString(message))
            .addValue("occurredAt", message.occurredAt)

        jdbcTemplate.update(
            """
            INSERT IGNORE INTO outbox_events (
                event_id, aggregate_key, event_type, payload, occurred_at
            ) VALUES (
                :eventId, :aggregateKey, :eventType, :payload, :occurredAt
            )
            """.trimIndent(),
            parameters,
        )
    }

    override fun lockPending(limit: Int): List<OutboxEvent> = jdbcTemplate.query(
        """
        SELECT event_id, aggregate_key, payload
        FROM outbox_events
        WHERE published_at IS NULL
        ORDER BY sequence_id
        LIMIT :limit
        FOR UPDATE SKIP LOCKED
        """.trimIndent(),
        mapOf("limit" to limit),
    ) { resultSet, _ -> resultSet.toOutboxEvent() }

    override fun markPublished(eventId: String, publishedAt: Instant) {
        jdbcTemplate.update(
            """
            UPDATE outbox_events
            SET published_at = :publishedAt,
                attempts = attempts + 1,
                last_error = NULL
            WHERE event_id = :eventId
            """.trimIndent(),
            mapOf("eventId" to eventId, "publishedAt" to publishedAt),
        )
    }

    override fun markFailed(eventId: String, error: String) {
        jdbcTemplate.update(
            """
            UPDATE outbox_events
            SET attempts = attempts + 1,
                last_error = :error
            WHERE event_id = :eventId
            """.trimIndent(),
            mapOf("eventId" to eventId, "error" to error.take(1000)),
        )
    }

    private fun ResultSet.toOutboxEvent() = OutboxEvent(
        eventId = getString("event_id"),
        aggregateKey = getString("aggregate_key"),
        payload = getString("payload"),
    )
}
