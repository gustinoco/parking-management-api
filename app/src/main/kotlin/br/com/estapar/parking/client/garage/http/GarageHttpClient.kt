package br.com.estapar.parking.client.garage.http

import br.com.estapar.parking.client.garage.GarageClient
import br.com.estapar.parking.client.garage.http.dto.GarageResponse
import br.com.estapar.parking.configuration.GarageConfiguration
import br.com.estapar.parking.exception.ErrorMessages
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
        ?: error(ErrorMessages.GARAGE_SIMULATOR_EMPTY_RESPONSE)
}
