package br.com.estapar.parking.domain.pricing

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.math.BigDecimal

class DynamicPricingPolicyTest {

    @ParameterizedTest
    @CsvSource(
        "0, 4, 0.90",
        "1, 4, 1.00",
        "2, 4, 1.00",
        "3, 4, 1.10",
        "4, 4, 1.25",
    )
    fun `should calculate factor from current occupancy`(
        activeVehicles: Long,
        capacity: Long,
        expectedFactor: BigDecimal,
    ) {
        val factor = DynamicPricingPolicy.factor(activeVehicles, capacity)

        assertThat(factor).isEqualByComparingTo(expectedFactor)
    }
}
