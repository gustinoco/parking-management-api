package br.com.estapar.parking.controller

import br.com.estapar.parking.exception.ApiExceptionHandler
import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.exception.ErrorMessages
import br.com.estapar.parking.exception.GarageFullException
import br.com.estapar.parking.service.webhook.WebhookService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.context.support.StaticApplicationContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class WebhookControllerTest {
    private lateinit var webhookService: WebhookService
    private lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUp() {
        webhookService = Mockito.mock(WebhookService::class.java)
        val validator = LocalValidatorFactoryBean().apply {
            setApplicationContext(StaticApplicationContext())
            afterPropertiesSet()
        }
        val clock = Clock.fixed(Instant.parse("2025-01-01T12:00:00Z"), ZoneOffset.UTC)

        mockMvc = MockMvcBuilders
            .standaloneSetup(WebhookController(webhookService))
            .setControllerAdvice(ApiExceptionHandler(clock))
            .setValidator(validator)
            .build()
    }

    @Test
    fun `should reject event when required event field is missing`() {
        mockMvc.post("/webhook") {
            contentType = org.springframework.http.MediaType.APPLICATION_JSON
            content =
                """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "ENTRY"
                }
                """.trimIndent()
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_REQUEST") }
            jsonPath("$.message") { value(ErrorMessages.requiredForEvent("entry_time", "ENTRY")) }
            jsonPath("$.path") { value("/webhook") }
            jsonPath("$.timestamp") { value("2025-01-01T12:00:00Z") }
        }
    }

    @Test
    fun `should reject blank license plate`() {
        mockMvc.post("/webhook") {
            contentType = org.springframework.http.MediaType.APPLICATION_JSON
            content =
                """
                {
                  "license_plate": " ",
                  "event_type": "EXIT",
                  "exit_time": "2025-01-01T13:00:00Z"
                }
                """.trimIndent()
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_REQUEST") }
            jsonPath("$.message") { value(ErrorMessages.fieldError("licensePlate", ErrorMessages.LICENSE_PLATE_REQUIRED)) }
        }
    }

    @Test
    fun `should map garage full to conflict`() {
        Mockito.doThrow(GarageFullException())
            .`when`(webhookService)
            .process(EntryEvent("ZUL0001", Instant.parse("2025-01-01T12:00:00Z")))

        mockMvc.post("/webhook") {
            contentType = org.springframework.http.MediaType.APPLICATION_JSON
            content =
                """
                {
                  "license_plate": "ZUL0001",
                  "event_type": "ENTRY",
                  "entry_time": "2025-01-01T12:00:00Z"
                }
                """.trimIndent()
        }.andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("CONFLICT") }
            jsonPath("$.message") { value(ErrorMessages.GARAGE_FULL) }
        }
    }

    @Test
    fun `should reject malformed json without exposing parser details`() {
        mockMvc.post("/webhook") {
            contentType = org.springframework.http.MediaType.APPLICATION_JSON
            content = "{invalid-json}"
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_REQUEST") }
            jsonPath("$.message") { value(ErrorMessages.MALFORMED_JSON_REQUEST) }
        }
    }
}
