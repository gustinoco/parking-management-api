package br.com.estapar.parking.controller

import br.com.estapar.parking.domain.revenue.RevenueQuery
import br.com.estapar.parking.service.RevenueService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
class RevenueController(
    private val revenueService: RevenueService,
) {

    @GetMapping("/revenue")
    fun find(
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        date: LocalDate,
        @RequestParam sector: String,
    ): RevenueResponse = RevenueResponse.fromDomain(
        revenueService.find(RevenueQuery(date, sector)),
    )
}
