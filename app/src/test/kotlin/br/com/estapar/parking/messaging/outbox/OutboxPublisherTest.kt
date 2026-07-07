package br.com.estapar.parking.messaging.outbox

import br.com.estapar.parking.domain.event.OutboxEvent
import br.com.estapar.parking.domain.event.ParkingEventMessage
import br.com.estapar.parking.messaging.EventPublisher
import br.com.estapar.parking.repository.OutboxRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class OutboxPublisherTest {
    private val repository = FakeOutboxRepository()
    private val messagePublisher = FakeEventPublisher()
    private val clock = Clock.fixed(PUBLISHED_AT, ZoneOffset.UTC)
    private val publisher = OutboxPublisher(repository, messagePublisher, clock, 100)

    @Test
    fun `should publish and mark outbox event`() {
        repository.pending += OUTBOX_EVENT

        publisher.publishPending()

        assertThat(messagePublisher.published).containsExactly("ZUL0001" to "{\"event\":\"ENTRY\"}")
        assertThat(repository.published).containsExactly(OUTBOX_EVENT.eventId to PUBLISHED_AT)
        assertThat(repository.failures).isEmpty()
    }

    @Test
    fun `should retain event and record failure when broker is unavailable`() {
        repository.pending += OUTBOX_EVENT
        messagePublisher.failure = IllegalStateException("Kafka unavailable")

        publisher.publishPending()

        assertThat(repository.published).isEmpty()
        assertThat(repository.failures).containsExactly(OUTBOX_EVENT.eventId to "Kafka unavailable")
    }

    private class FakeEventPublisher : EventPublisher {
        val published = mutableListOf<Pair<String, String>>()
        var failure: Exception? = null

        override fun publish(key: String, payload: String) {
            failure?.let { throw it }
            published += key to payload
        }
    }

    private class FakeOutboxRepository : OutboxRepository {
        val pending = mutableListOf<OutboxEvent>()
        val published = mutableListOf<Pair<String, Instant>>()
        val failures = mutableListOf<Pair<String, String>>()

        override fun save(message: ParkingEventMessage) = Unit

        override fun lockPending(limit: Int): List<OutboxEvent> = pending.take(limit)

        override fun markPublished(eventId: String, publishedAt: Instant) {
            published += eventId to publishedAt
        }

        override fun markFailed(eventId: String, error: String) {
            failures += eventId to error
        }
    }

    private companion object {
        val PUBLISHED_AT: Instant = Instant.parse("2025-01-01T12:00:01Z")
        val OUTBOX_EVENT = OutboxEvent(
            eventId = "event-id",
            aggregateKey = "ZUL0001",
            payload = "{\"event\":\"ENTRY\"}",
        )
    }
}
