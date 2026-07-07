package br.com.estapar.parking.controller.response

import br.com.estapar.parking.domain.revenue.Revenue
import com.fasterxml.jackson.annotation.JsonFormat
import java.math.BigDecimal
import java.time.Instant

@JvmRecord
data class RevenueResponse(
    val amount: BigDecimal,
    val currency: String,
    @get:JsonFormat(shape = JsonFormat.Shape.STRING)
    val timestamp: Instant,
) {
    companion object {
        fun fromDomain(revenue: Revenue) = RevenueResponse(
            amount = revenue.amount,
            currency = revenue.currency.currencyCode,
            timestamp = revenue.timestamp,
        )
    }
}
