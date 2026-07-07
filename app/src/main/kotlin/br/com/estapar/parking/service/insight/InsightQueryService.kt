package br.com.estapar.parking.service.insight

import br.com.estapar.parking.domain.insight.ParkingEventInsight
import br.com.estapar.parking.repository.ParkingEventInsightRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class InsightQueryService(
    private val insightRepository: ParkingEventInsightRepository,
) {
    @Transactional(readOnly = true)
    fun findRecent(limit: Int): List<ParkingEventInsight> = insightRepository.findRecent(limit)
}
