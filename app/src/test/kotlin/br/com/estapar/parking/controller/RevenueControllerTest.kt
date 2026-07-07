package br.com.estapar.parking.controller

import br.com.estapar.parking.repository.RevenueRepository
import br.com.estapar.parking.service.revenue.RevenueService
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class RevenueControllerTest {

    @Test
    fun `should return revenue contract`() {
        val repository = object : RevenueRepository {
            override fun sumBySectorAndExitTime(
                sectorId: String,
                startTime: Instant,
                endTime: Instant,
            ) = BigDecimal("36.45")
        }
        val clock = Clock.fixed(
            Instant.parse("2025-01-01T12:31:00Z"),
            ZoneId.of("America/Campo_Grande"),
        )
        val controller = RevenueController(RevenueService(repository, clock))
        val mockMvc = MockMvcBuilders.standaloneSetup(controller).build()

        mockMvc.get("/revenue") {
            param("date", "2025-01-01")
            param("sector", "A")
        }.andExpect {
            status { isOk() }
            jsonPath("$.amount") { value(36.45) }
            jsonPath("$.currency") { value("BRL") }
            jsonPath("$.timestamp") { value("2025-01-01T12:31:00Z") }
        }
    }
}
