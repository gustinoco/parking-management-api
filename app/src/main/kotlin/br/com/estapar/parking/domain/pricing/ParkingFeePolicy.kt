package br.com.estapar.parking.domain.pricing

import br.com.estapar.parking.exception.ErrorMessages
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant

object ParkingFeePolicy {
    private val FREE_PERIOD = Duration.ofMinutes(30)
    private const val SECONDS_PER_HOUR = 3_600L

    fun calculate(
        entryTime: Instant,
        exitTime: Instant,
        basePrice: BigDecimal,
        priceFactor: BigDecimal,
    ): BigDecimal {
        val duration = Duration.between(entryTime, exitTime)
        require(!duration.isNegative) { ErrorMessages.EXIT_TIME_BEFORE_ENTRY_TIME }
        require(basePrice.signum() >= 0) { ErrorMessages.BASE_PRICE_NEGATIVE }
        require(priceFactor.signum() > 0) { ErrorMessages.PRICE_FACTOR_NOT_POSITIVE }

        if (duration <= FREE_PERIOD) return BigDecimal.ZERO.setScale(2)

        val billedHours = duration.seconds / SECONDS_PER_HOUR +
            if (duration.seconds % SECONDS_PER_HOUR != 0L || duration.nano != 0) 1 else 0

        return basePrice
            .multiply(priceFactor)
            .multiply(BigDecimal.valueOf(billedHours))
            .setScale(2, RoundingMode.HALF_UP)
    }
}
