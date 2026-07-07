package br.com.estapar.parking.controller

import br.com.estapar.parking.domain.event.EventType
import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.domain.garage.ParkingSpot
import br.com.estapar.parking.domain.garage.Sector
import br.com.estapar.parking.domain.insight.ParkingEventInsight
import br.com.estapar.parking.service.garage.GarageQueryService
import br.com.estapar.parking.service.insight.InsightQueryService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.math.BigDecimal
import java.time.Instant

class DemoControllerTest {
    private val garageQueryService = Mockito.mock(GarageQueryService::class.java)
    private val insightQueryService = Mockito.mock(InsightQueryService::class.java)
    private val mockMvc = MockMvcBuilders
        .standaloneSetup(DemoController(garageQueryService, insightQueryService))
        .build()

    @BeforeEach
    fun setUp() {
        Mockito.reset(garageQueryService, insightQueryService)
    }

    @Test
    fun `should expose garage configuration for demo`() {
        Mockito.`when`(garageQueryService.findConfiguration()).thenReturn(
            GarageConfiguration(
                sectors = listOf(Sector("A", BigDecimal("10.00"), 10)),
                spots = listOf(ParkingSpot(1, "A", -23.561684, -46.655981)),
            ),
        )

        mockMvc.get("/api/garage").andExpect {
            status { isOk() }
            jsonPath("$.sectors[0].id") { value("A") }
            jsonPath("$.sectors[0].maxCapacity") { value(10) }
            jsonPath("$.spots[0].id") { value(1) }
            jsonPath("$.spots[0].sectorId") { value("A") }
        }
    }

    @Test
    fun `should expose recent insight with masked plate`() {
        Mockito.`when`(insightQueryService.findRecent(20)).thenReturn(listOf(EXIT_INSIGHT))

        mockMvc.get("/api/insights").andExpect {
            status { isOk() }
            jsonPath("$[0].eventType") { value("EXIT") }
            jsonPath("$[0].maskedLicensePlate") { value("ZUL***01") }
            jsonPath("$[0].sectorId") { value("A") }
            jsonPath("$[0].amount") { value(18.00) }
        }
    }

    private companion object {
        val EXIT_INSIGHT = ParkingEventInsight(
            eventId = "event-id",
            sessionId = 1,
            eventType = EventType.EXIT,
            licensePlate = "ZUL0001",
            sectorId = "A",
            spotId = 1,
            occurredAt = Instant.parse("2025-01-01T13:01:00Z"),
            processedAt = Instant.parse("2025-01-01T13:01:01Z"),
            entryTime = Instant.parse("2025-01-01T12:00:00Z"),
            durationMinutes = 61,
            priceFactor = BigDecimal("0.90"),
            basePriceSnapshot = BigDecimal("10.00"),
            amount = BigDecimal("18.00"),
        )
    }
}
