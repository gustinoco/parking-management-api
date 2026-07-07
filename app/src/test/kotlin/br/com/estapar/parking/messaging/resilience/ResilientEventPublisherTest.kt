package br.com.estapar.parking.messaging.resilience

import br.com.estapar.parking.messaging.EventPublisher
import io.github.resilience4j.circuitbreaker.CallNotPermittedException
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Duration

class ResilientEventPublisherTest {

    @Test
    fun `should open circuit and stop calling unavailable broker`() {
        val delegate = StubEventPublisher(IllegalStateException("Kafka unavailable"))
        val registry = CircuitBreakerRegistry.of(
            CircuitBreakerConfig.custom()
                .slidingWindowSize(2)
                .minimumNumberOfCalls(2)
                .failureRateThreshold(50f)
                .waitDurationInOpenState(Duration.ofMinutes(1))
                .build(),
        )
        val publisher = ResilientEventPublisher(delegate, registry)

        repeat(2) {
            assertThatThrownBy { publisher.publish("ZUL0001", "{}") }
                .isInstanceOf(IllegalStateException::class.java)
        }

        assertThat(registry.circuitBreaker(ResilientEventPublisher.CIRCUIT_BREAKER_NAME).state)
            .isEqualTo(CircuitBreaker.State.OPEN)
        assertThatThrownBy { publisher.publish("ZUL0001", "{}") }
            .isInstanceOf(CallNotPermittedException::class.java)
        assertThat(delegate.calls).isEqualTo(2)
    }

    private class StubEventPublisher(
        private val failure: RuntimeException,
    ) : EventPublisher {
        var calls = 0

        override fun publish(key: String, payload: String) {
            calls++
            throw failure
        }
    }
}
