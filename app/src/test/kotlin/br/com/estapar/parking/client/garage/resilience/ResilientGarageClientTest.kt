package br.com.estapar.parking.client.garage.resilience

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

    @Test
    fun `should close half open circuit after successful probe`() {
        val configuration = GarageConfiguration(emptyList(), emptyList())
        val delegate = StubGarageClient(configuration, IllegalStateException("Simulator unavailable"))
        val circuitBreakerRegistry = circuitBreakerRegistry(minimumCalls = 1, permittedHalfOpenCalls = 1)
        val client = ResilientGarageClient(delegate, circuitBreakerRegistry, retryRegistry(maxAttempts = 1))
        val circuitBreaker = circuitBreakerRegistry.circuitBreaker(ResilientGarageClient.CIRCUIT_BREAKER_NAME)

        assertThatThrownBy(client::fetchConfiguration)
            .isInstanceOf(IllegalStateException::class.java)
        assertThat(circuitBreaker.state).isEqualTo(CircuitBreaker.State.OPEN)

        circuitBreaker.transitionToHalfOpenState()
        delegate.failure = null

        assertThat(client.fetchConfiguration()).isEqualTo(configuration)
        assertThat(circuitBreaker.state).isEqualTo(CircuitBreaker.State.CLOSED)
        assertThat(delegate.calls).isEqualTo(2)
    }

    private fun circuitBreakerRegistry(
        minimumCalls: Int,
        permittedHalfOpenCalls: Int = 10,
    ): CircuitBreakerRegistry = CircuitBreakerRegistry.of(
        CircuitBreakerConfig.custom()
            .slidingWindowSize(minimumCalls)
            .minimumNumberOfCalls(minimumCalls)
            .failureRateThreshold(50f)
            .permittedNumberOfCallsInHalfOpenState(permittedHalfOpenCalls)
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
        var failure: RuntimeException? = null,
    ) : GarageClient {
        var calls = 0

        override fun fetchConfiguration(): GarageConfiguration {
            calls++
            failure?.let { throw it }
            return requireNotNull(configuration)
        }
    }
}
