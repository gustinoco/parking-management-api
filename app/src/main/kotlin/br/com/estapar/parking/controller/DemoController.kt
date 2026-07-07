package br.com.estapar.parking.controller

import br.com.estapar.parking.controller.response.DemoGarageResponse
import br.com.estapar.parking.controller.response.InsightResponse
import br.com.estapar.parking.service.garage.GarageQueryService
import br.com.estapar.parking.service.insight.InsightQueryService
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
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

