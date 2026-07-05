package br.com.estapar.parking.repository

import java.math.BigDecimal
import java.time.Instant

interface RevenueRepository {
    fun sumBySectorAndExitTime(
        sectorId: String,
        startTime: Instant,
        endTime: Instant,
    ): BigDecimal
}
