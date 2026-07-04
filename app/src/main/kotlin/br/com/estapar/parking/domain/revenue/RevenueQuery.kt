package br.com.estapar.parking.domain.revenue

import java.time.LocalDate

@JvmRecord
data class RevenueQuery(
    val date: LocalDate,
    val sectorId: String,
)
