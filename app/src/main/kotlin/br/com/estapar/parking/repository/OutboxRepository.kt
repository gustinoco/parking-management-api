package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.event.OutboxEvent
import br.com.estapar.parking.domain.event.ParkingEventMessage
import java.time.Instant

interface OutboxRepository {
    fun save(message: ParkingEventMessage)

    fun lockPending(limit: Int): List<OutboxEvent>

    fun markPublished(eventId: String, publishedAt: Instant)

    fun markFailed(eventId: String, error: String)
}
