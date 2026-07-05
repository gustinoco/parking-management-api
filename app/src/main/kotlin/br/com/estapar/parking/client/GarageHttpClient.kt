package br.com.estapar.parking.client

import br.com.estapar.parking.client.dto.GarageResponse
import br.com.estapar.parking.domain.garage.GarageClient
import br.com.estapar.parking.domain.garage.GarageConfiguration
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class GarageHttpClient(
    restClientBuilder: RestClient.Builder,
    @Value("\${garage.simulator.base-url}") baseUrl: String,
) : GarageClient {
    private val restClient = restClientBuilder.baseUrl(baseUrl).build()

    override fun fetchConfiguration(): GarageConfiguration = restClient
        .get()
        .uri("/garage")
        .retrieve()
        .body(GarageResponse::class.java)
        ?.toDomain()
        ?: error("Garage simulator returned an empty response")
}
