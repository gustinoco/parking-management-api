package br.com.estapar.parking.controller

import br.com.estapar.parking.domain.event.EventType
import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.domain.insight.ParkingEventInsight
import br.com.estapar.parking.service.GarageQueryService
import br.com.estapar.parking.service.InsightQueryService
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.Instant

@Validated
@RestController
class DemoController(
    private val garageQueryService: GarageQueryService,
    private val insightQueryService: InsightQueryService,
) {

    @GetMapping("/api/garage")
    fun garage(): DemoGarageResponse = DemoGarageResponse.fromDomain(
        garageQueryService.findConfiguration(),
    )

    @GetMapping("/api/insights")
    fun recentInsights(
        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        limit: Int,
    ): List<InsightResponse> = insightQueryService.findRecent(limit).map(InsightResponse::fromDomain)
}

@JvmRecord
data class DemoGarageResponse(
    val sectors: List<DemoSectorResponse>,
    val spots: List<DemoSpotResponse>,
) {
    companion object {
        fun fromDomain(configuration: GarageConfiguration) = DemoGarageResponse(
            sectors = configuration.sectors.map {
                DemoSectorResponse(it.id, it.basePrice, it.maxCapacity)
            },
            spots = configuration.spots.map {
                DemoSpotResponse(it.id, it.sectorId, it.latitude, it.longitude)
            },
        )
    }
}

@JvmRecord
data class DemoSectorResponse(
    val id: String,
    val basePrice: BigDecimal,
    val maxCapacity: Int,
)

@JvmRecord
data class DemoSpotResponse(
    val id: Long,
    val sectorId: String,
    val latitude: Double,
    val longitude: Double,
)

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
