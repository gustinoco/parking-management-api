package br.com.estapar.parking.client.garage.resilience

import br.com.estapar.parking.client.garage.GarageClient
import br.com.estapar.parking.configuration.GarageConfiguration
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry
import io.github.resilience4j.retry.Retry
import io.github.resilience4j.retry.RetryRegistry
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Primary
import org.springframework.stereotype.Component

@Primary
@Component
class ResilientGarageClient(
    @Qualifier("garageHttpClient") private val delegate: GarageClient,
    circuitBreakerRegistry: CircuitBreakerRegistry,
    retryRegistry: RetryRegistry,
) : GarageClient {
    private val circuitBreaker = circuitBreakerRegistry.circuitBreaker(CIRCUIT_BREAKER_NAME)
    private val retry = retryRegistry.retry(CIRCUIT_BREAKER_NAME)

    override fun fetchConfiguration(): GarageConfiguration {
        val protectedCall = CircuitBreaker.decorateSupplier(
            circuitBreaker,
            delegate::fetchConfiguration,
        )
        return Retry.decorateSupplier(retry, protectedCall).get()
    }

    companion object {
        const val CIRCUIT_BREAKER_NAME = "garageSimulator"
    }
}
