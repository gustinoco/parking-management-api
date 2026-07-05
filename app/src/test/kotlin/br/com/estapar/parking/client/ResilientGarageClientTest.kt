package br.com.estapar.parking.client

import br.com.estapar.parking.domain.garage.GarageClient
import br.com.estapar.parking.domain.garage.GarageConfiguration
import io.github.resilience4j.circuitbreaker.CallNotPermittedException
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import io.github.resilience4j.retry.RetryConfig
import io.github.resilience4j.retry.RetryRegistry
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Duration

class ResilientGarageClientTest {

    @Test
    fun `should retry failures and open circuit`() {
        val delegate = StubGarageClient(failure = IllegalStateException("Simulator unavailable"))
        val circuitBreakerRegistry = circuitBreakerRegistry(minimumCalls = 3)
        val client = ResilientGarageClient(delegate, circuitBreakerRegistry, retryRegistry(maxAttempts = 3))

        assertThatThrownBy(client::fetchConfiguration)
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessage("Simulator unavailable")

        assertThat(delegate.calls).isEqualTo(3)
        assertThat(circuitBreakerRegistry.circuitBreaker(ResilientGarageClient.CIRCUIT_BREAKER_NAME).state)
            .isEqualTo(CircuitBreaker.State.OPEN)

        assertThatThrownBy(client::fetchConfiguration)
            .isInstanceOf(CallNotPermittedException::class.java)
        assertThat(delegate.calls).isEqualTo(3)
    }

    @Test
    fun `should keep circuit closed after successful call`() {
        val delegate = StubGarageClient(configuration = GarageConfiguration(emptyList(), emptyList()))
        val circuitBreakerRegistry = circuitBreakerRegistry(minimumCalls = 3)
        val client = ResilientGarageClient(delegate, circuitBreakerRegistry, retryRegistry(maxAttempts = 3))

        assertThat(client.fetchConfiguration()).isEqualTo(GarageConfiguration(emptyList(), emptyList()))
        assertThat(delegate.calls).isEqualTo(1)
        assertThat(circuitBreakerRegistry.circuitBreaker(ResilientGarageClient.CIRCUIT_BREAKER_NAME).state)
            .isEqualTo(CircuitBreaker.State.CLOSED)
    }

    private fun circuitBreakerRegistry(minimumCalls: Int): CircuitBreakerRegistry = CircuitBreakerRegistry.of(
        CircuitBreakerConfig.custom()
            .slidingWindowSize(minimumCalls)
            .minimumNumberOfCalls(minimumCalls)
            .failureRateThreshold(50f)
            .waitDurationInOpenState(Duration.ofMinutes(1))
            .build(),
    )

    private fun retryRegistry(maxAttempts: Int): RetryRegistry = RetryRegistry.of(
        RetryConfig.custom<GarageConfiguration>()
            .maxAttempts(maxAttempts)
            .waitDuration(Duration.ZERO)
            .build(),
    )

    private class StubGarageClient(
        private val configuration: GarageConfiguration? = null,
        private val failure: RuntimeException? = null,
    ) : GarageClient {
        var calls = 0

        override fun fetchConfiguration(): GarageConfiguration {
            calls++
            failure?.let { throw it }
            return requireNotNull(configuration)
        }
    }
}
