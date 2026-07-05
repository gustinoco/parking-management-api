package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.event.EventType

interface ProcessedWebhookEventRepository {
    fun exists(eventId: String): Boolean

    fun save(eventId: String, eventType: EventType, licensePlate: String)
}
