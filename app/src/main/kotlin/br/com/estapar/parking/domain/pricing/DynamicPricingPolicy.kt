package br.com.estapar.parking.domain.pricing

import br.com.estapar.parking.exception.ErrorMessages
import java.math.BigDecimal

object DynamicPricingPolicy {
    private val DISCOUNT_FACTOR = BigDecimal("0.90")
    private val BASE_FACTOR = BigDecimal("1.00")
    private val TEN_PERCENT_INCREASE_FACTOR = BigDecimal("1.10")
    private val TWENTY_FIVE_PERCENT_INCREASE_FACTOR = BigDecimal("1.25")

    fun factor(activeVehicles: Long, capacity: Long): BigDecimal {
        require(capacity > 0) { ErrorMessages.GARAGE_CAPACITY_NOT_POSITIVE }
        require(activeVehicles in 0..capacity) { ErrorMessages.ACTIVE_VEHICLES_OUT_OF_CAPACITY }

        return when {
            activeVehicles * 4 < capacity -> DISCOUNT_FACTOR
            activeVehicles * 2 <= capacity -> BASE_FACTOR
            activeVehicles * 4 <= capacity * 3 -> TEN_PERCENT_INCREASE_FACTOR
            else -> TWENTY_FIVE_PERCENT_INCREASE_FACTOR
        }
    }
}
