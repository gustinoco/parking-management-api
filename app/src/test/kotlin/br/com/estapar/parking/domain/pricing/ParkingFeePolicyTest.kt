package br.com.estapar.parking.domain.pricing

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatIllegalArgumentException
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.math.BigDecimal
import java.time.Instant

class ParkingFeePolicyTest {

    @ParameterizedTest
    @CsvSource(
        "0, 0.00",
        "1800000, 0.00",
        "1800001, 9.00",
        "3600000, 9.00",
        "3600001, 18.00",
        "7200000, 18.00",
    )
    fun `should calculate fee with free period and rounded hours`(
        durationMillis: Long,
        expectedAmount: BigDecimal,
    ) {
        val amount = ParkingFeePolicy.calculate(
            entryTime = ENTRY_TIME,
            exitTime = ENTRY_TIME.plusMillis(durationMillis),
            basePrice = BigDecimal("10.00"),
            priceFactor = BigDecimal("0.90"),
        )

        assertThat(amount).isEqualByComparingTo(expectedAmount)
    }

    @Test
    fun `should reject exit before entry`() {
        assertThatIllegalArgumentException().isThrownBy {
            ParkingFeePolicy.calculate(
                entryTime = ENTRY_TIME,
                exitTime = ENTRY_TIME.minusMillis(1),
                basePrice = BigDecimal.TEN,
                priceFactor = BigDecimal.ONE,
            )
        }
    }

    private companion object {
        val ENTRY_TIME: Instant = Instant.parse("2025-01-01T12:00:00Z")
    }
}
