package br.com.estapar.parking.service.revenue

import br.com.estapar.parking.domain.revenue.Revenue
import br.com.estapar.parking.domain.revenue.RevenueQuery
import br.com.estapar.parking.repository.RevenueRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.Currency
import java.util.Locale

@Service
class RevenueService(
    private val revenueRepository: RevenueRepository,
    private val clock: Clock,
) {

    @Transactional(readOnly = true)
    fun find(query: RevenueQuery): Revenue {
        val startTime = query.date.atStartOfDay(clock.zone).toInstant()
        val endOfDay = query.date.plusDays(1).atStartOfDay(clock.zone).toInstant()
        val now = clock.instant()
        val endTime = if (now < endOfDay) now else endOfDay
        val sectorId = query.sectorId.trim().uppercase(Locale.ROOT)

        val amount = if (endTime <= startTime) {
            java.math.BigDecimal.ZERO.setScale(2)
        } else {
            revenueRepository.sumBySectorAndExitTime(sectorId, startTime, endTime)
        }

        return Revenue(
            amount = amount,
            currency = Currency.getInstance("BRL"),
            timestamp = now,
        )
    }
}
