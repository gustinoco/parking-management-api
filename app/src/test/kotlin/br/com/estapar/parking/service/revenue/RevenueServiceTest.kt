package br.com.estapar.parking.service.revenue

import br.com.estapar.parking.domain.revenue.RevenueQuery
import br.com.estapar.parking.repository.RevenueRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class RevenueServiceTest {
    private val repository = FakeRevenueRepository(BigDecimal("36.45"))
    private val clock = Clock.fixed(NOW, TIME_ZONE)
    private val service = RevenueService(repository, clock)

    @Test
    fun `should sum current day revenue until now`() {
        val revenue = service.find(RevenueQuery(LocalDate.parse("2025-01-01"), " a "))

        assertThat(repository.sectorId).isEqualTo("A")
        assertThat(repository.startTime).isEqualTo(Instant.parse("2025-01-01T04:00:00Z"))
        assertThat(repository.endTime).isEqualTo(NOW)
        assertThat(revenue.amount).isEqualByComparingTo(BigDecimal("36.45"))
        assertThat(revenue.currency.currencyCode).isEqualTo("BRL")
        assertThat(revenue.timestamp).isEqualTo(NOW)
    }

    @Test
    fun `should not query repository for future date`() {
        val revenue = service.find(RevenueQuery(LocalDate.parse("2025-01-02"), "A"))

        assertThat(repository.invocations).isZero()
        assertThat(revenue.amount).isEqualByComparingTo(BigDecimal.ZERO)
    }

    private class FakeRevenueRepository(
        private val amount: BigDecimal,
    ) : RevenueRepository {
        var invocations = 0
        var sectorId: String? = null
        var startTime: Instant? = null
        var endTime: Instant? = null

        override fun sumBySectorAndExitTime(
            sectorId: String,
            startTime: Instant,
            endTime: Instant,
        ): BigDecimal {
            invocations++
            this.sectorId = sectorId
            this.startTime = startTime
            this.endTime = endTime
            return amount
        }
    }

    private companion object {
        val NOW: Instant = Instant.parse("2025-01-01T12:31:00Z")
        val TIME_ZONE: ZoneId = ZoneId.of("America/Campo_Grande")
    }
}
