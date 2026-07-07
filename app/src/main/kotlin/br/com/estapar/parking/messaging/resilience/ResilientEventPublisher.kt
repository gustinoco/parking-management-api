package br.com.estapar.parking.messaging.resilience

import br.com.estapar.parking.messaging.EventPublisher
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component

@Primary
@Component
class ResilientEventPublisher(
    @Qualifier("kafkaEventPublisher") private val delegate: EventPublisher,
    circuitBreakerRegistry: CircuitBreakerRegistry,
) : EventPublisher {
    private val circuitBreaker = circuitBreakerRegistry.circuitBreaker(CIRCUIT_BREAKER_NAME)

    override fun publish(key: String, payload: String) {
        circuitBreaker.executeRunnable {
            delegate.publish(key, payload)
        }
    }

    companion object {
        const val CIRCUIT_BREAKER_NAME = "kafkaPublisher"
    }
}
