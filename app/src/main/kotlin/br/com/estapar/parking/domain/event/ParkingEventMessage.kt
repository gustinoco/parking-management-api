package br.com.estapar.parking.domain.event

import br.com.estapar.parking.domain.insight.ParkingEventInsight
import java.math.BigDecimal
import java.time.Instant

@JvmRecord
data class ParkingEventMessage(
    val eventId: String,
    val eventType: EventType,
    val licensePlate: String,
    val sessionId: Long,
    val sectorId: String?,
    val spotId: Long?,
    val occurredAt: Instant,
    val processedAt: Instant,
    val entryTime: Instant,
    val durationMinutes: Long?,
    val priceFactor: BigDecimal,
    val basePriceSnapshot: BigDecimal?,
    val amount: BigDecimal?,
) {
    companion object {
        fun from(insight: ParkingEventInsight) = ParkingEventMessage(
            eventId = insight.eventId,
            eventType = insight.eventType,
            licensePlate = insight.licensePlate,
            sessionId = insight.sessionId,
            sectorId = insight.sectorId,
            spotId = insight.spotId,
            occurredAt = insight.occurredAt,
            processedAt = insight.processedAt,
            entryTime = insight.entryTime,
            durationMinutes = insight.durationMinutes,
            priceFactor = insight.priceFactor,
            basePriceSnapshot = insight.basePriceSnapshot,
            amount = insight.amount,
        )
    }
}
