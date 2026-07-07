package br.com.estapar.parking.messaging.outbox

import br.com.estapar.parking.messaging.EventPublisher
import br.com.estapar.parking.repository.OutboxRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Service
class OutboxPublisher(
    private val outboxRepository: OutboxRepository,
    private val eventPublisher: EventPublisher,
    private val clock: Clock,
    @Value("\${garage.outbox.batch-size:100}") private val batchSize: Int,
) {

    @Scheduled(fixedDelayString = "\${garage.outbox.publish-delay:1000}")
    @Transactional
    fun publishPending() {
        outboxRepository.lockPending(batchSize).forEach { event ->
            try {
                eventPublisher.publish(event.aggregateKey, event.payload)
                outboxRepository.markPublished(event.eventId, clock.instant())
            } catch (exception: Exception) {
                outboxRepository.markFailed(event.eventId, exception.message ?: exception.javaClass.simpleName)
            }
        }
    }
}
