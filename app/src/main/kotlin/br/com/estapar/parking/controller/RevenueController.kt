package br.com.estapar.parking.controller

import br.com.estapar.parking.controller.response.RevenueResponse
import br.com.estapar.parking.domain.revenue.RevenueQuery
import br.com.estapar.parking.exception.ErrorMessages
import br.com.estapar.parking.service.revenue.RevenueService
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.PastOrPresent
import jakarta.validation.constraints.Size
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@Validated
class RevenueController(
    private val revenueService: RevenueService,
) {

    @GetMapping("/revenue")
    fun find(
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @PastOrPresent(message = ErrorMessages.DATE_PAST_OR_PRESENT)
        date: LocalDate,
        @RequestParam
        @NotBlank(message = ErrorMessages.SECTOR_REQUIRED)
        @Size(max = 20, message = ErrorMessages.SECTOR_MAX_SIZE)
        sector: String,
    ): RevenueResponse = RevenueResponse.fromDomain(
        revenueService.find(RevenueQuery(date, sector)),
    )
}
