package br.com.estapar.parking.configuration

import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate

@Configuration(proxyBeanMethods = false)
class OutboxMetricsConfiguration(
    meterRegistry: MeterRegistry,
    jdbcTemplate: JdbcTemplate,
) {
    init {
        Gauge.builder("parking.outbox.pending", jdbcTemplate) { template ->
            template.count(
                "SELECT COUNT(*) FROM outbox_events WHERE published_at IS NULL",
            )
        }.description("Number of outbox events waiting for publication")
            .register(meterRegistry)

        Gauge.builder("parking.outbox.failed", jdbcTemplate) { template ->
            template.count(
                """
                SELECT COUNT(*)
                FROM outbox_events
                WHERE published_at IS NULL AND attempts > 0
                """.trimIndent(),
            )
        }.description("Number of unpublished outbox events with failed attempts")
            .register(meterRegistry)
    }

    private fun JdbcTemplate.count(sql: String): Double =
        queryForObject(sql, Long::class.java)?.toDouble() ?: 0.0
}
