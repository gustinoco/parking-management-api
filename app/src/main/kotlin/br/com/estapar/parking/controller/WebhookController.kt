package br.com.estapar.parking.controller

import br.com.estapar.parking.domain.WebhookRequest
import br.com.estapar.parking.service.WebhookService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class WebhookController(
    private val webhookService: WebhookService,
) {
    @PostMapping("/webhook")
    @ResponseStatus(HttpStatus.OK)
    fun receive(@RequestBody request: WebhookRequest) {
        webhookService.process(request.toDomain())
    }
}
