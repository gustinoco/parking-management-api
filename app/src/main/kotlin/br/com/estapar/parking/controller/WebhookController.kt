package br.com.estapar.parking.controller

import br.com.estapar.parking.controller.request.WebhookRequest
import br.com.estapar.parking.service.webhook.WebhookService
import jakarta.validation.Valid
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
    fun receive(@Valid @RequestBody request: WebhookRequest) {
        webhookService.process(request.toDomain())
    }
}
