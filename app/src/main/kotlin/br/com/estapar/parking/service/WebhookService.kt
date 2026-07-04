package br.com.estapar.parking.app

import br.com.estapar.parking.domain.event.GarageEvent
import org.springframework.stereotype.Service

@Service
class WebhookService {
    fun process(event: GarageEvent) {
    }
}
