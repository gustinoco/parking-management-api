package br.com.estapar.parking.controller.request

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.ParkedEvent
import br.com.estapar.parking.exception.ErrorMessages
import br.com.estapar.parking.exception.InvalidWebhookEventException
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

class WebhookRequestTest {
    private val objectMapper = jacksonObjectMapper().registerModule(JavaTimeModule())

    @Test
    fun `should deserialize entry event`() {
        val request = objectMapper.readValue<WebhookRequest>(
            """
            {
              "license_plate": "ZUL0001",
              "entry_time": "2025-01-01T12:00:00.000Z",
              "event_type": "ENTRY"
            }
            """.trimIndent(),
        )

        assertThat(request.toDomain()).isEqualTo(
            EntryEvent("ZUL0001", Instant.parse("2025-01-01T12:00:00Z")),
        )
    }

    @Test
    fun `should deserialize parked event`() {
        val request = objectMapper.readValue<WebhookRequest>(
            """
            {
              "license_plate": "ZUL0001",
              "lat": -23.561684,
              "lng": -46.655981,
              "event_type": "PARKED"
            }
            """.trimIndent(),
        )

        assertThat(request.toDomain()).isEqualTo(
            ParkedEvent("ZUL0001", -23.561684, -46.655981),
        )
    }

    @Test
    fun `should deserialize exit event`() {
        val request = objectMapper.readValue<WebhookRequest>(
            """
            {
              "license_plate": "ZUL0001",
              "exit_time": "2025-01-01T13:00:00.000Z",
              "event_type": "EXIT"
            }
            """.trimIndent(),
        )

        assertThat(request.toDomain()).isEqualTo(
            ExitEvent("ZUL0001", Instant.parse("2025-01-01T13:00:00Z")),
        )
    }

    @Test
    fun `should reject coordinates outside geographic bounds`() {
        val request = WebhookRequest(
            licensePlate = "ZUL0001",
            eventType = br.com.estapar.parking.domain.event.EventType.PARKED,
            entryTime = null,
            exitTime = null,
            lat = -91.0,
            lng = -46.655981,
        )

        assertThatThrownBy(request::toDomain)
            .isInstanceOf(InvalidWebhookEventException::class.java)
            .hasMessage(ErrorMessages.LATITUDE_OUT_OF_RANGE)
    }
}
