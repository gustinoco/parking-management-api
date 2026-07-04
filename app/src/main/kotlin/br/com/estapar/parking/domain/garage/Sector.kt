package br.com.estapar.parking.domain.garage

import java.math.BigDecimal

@JvmRecord
data class Sector(
    val id: String,
    val basePrice: BigDecimal,
    val maxCapacity: Int,
)
