package br.com.estapar.parking.domain.revenue

import java.math.BigDecimal
import java.time.Instant
import java.util.Currency

@JvmRecord
data class Revenue(
    val amount: BigDecimal,
    val currency: Currency,
    val timestamp: Instant,
)
