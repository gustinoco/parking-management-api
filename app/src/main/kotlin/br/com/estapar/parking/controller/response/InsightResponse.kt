package br.com.estapar.parking.controller.response

import br.com.estapar.parking.domain.event.EventType
import br.com.estapar.parking.domain.insight.ParkingEventInsight
import java.math.BigDecimal
import java.time.Instant


@JvmRecord
data class InsightResponse(
    val eventType: EventType,
    val maskedLicensePlate: String,
    val sectorId: String?,
    val spotId: Long?,
    val occurredAt: Instant,
    val durationMinutes: Long?,
    val priceFactor: BigDecimal,
    val amount: BigDecimal?,
) {
    companion object {
        fun fromDomain(insight: ParkingEventInsight) = InsightResponse(
            eventType = insight.eventType,
            maskedLicensePlate = insight.licensePlate.masked(),
            sectorId = insight.sectorId,
            spotId = insight.spotId,
            occurredAt = insight.occurredAt,
            durationMinutes = insight.durationMinutes,
            priceFactor = insight.priceFactor,
            amount = insight.amount,
        )

        private fun String.masked(): String = when {
            length <= 3 -> "***"
            length <= 5 -> take(1) + "***" + takeLast(1)
            else -> take(3) + "***" + takeLast(2)
        }
    }
}