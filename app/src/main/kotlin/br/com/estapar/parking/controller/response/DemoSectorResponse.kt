package br.com.estapar.parking.controller.response

import java.math.BigDecimal

@JvmRecord
data class DemoSectorResponse(
    val id: String,
    val basePrice: BigDecimal,
    val maxCapacity: Int,
)