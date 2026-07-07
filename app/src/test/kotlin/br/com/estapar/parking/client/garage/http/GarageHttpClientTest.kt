package br.com.estapar.parking.client.garage.http

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import java.math.BigDecimal

class GarageHttpClientTest {

    @Test
    fun `should fetch and map garage configuration`() {
        val restClientBuilder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(restClientBuilder).build()
        val client = GarageHttpClient(restClientBuilder, "http://localhost:3000")

        server.expect(requestTo("http://localhost:3000/garage"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(
                withSuccess(
                    """
                    {
                      "garage": [
                        {
                          "sector": "A",
                          "base_price": 10.0,
                          "max_capacity": 100
                        }
                      ],
                      "spots": [
                        {
                          "id": 1,
                          "sector": "A",
                          "lat": -23.561684,
                          "lng": -46.655981
                        }
                      ]
                    }
                    """.trimIndent(),
                    MediaType.APPLICATION_JSON,
                ),
            )

        val configuration = client.fetchConfiguration()

        assertThat(configuration.sectors).hasSize(1)
        assertThat(configuration.sectors.first().id).isEqualTo("A")
        assertThat(configuration.sectors.first().basePrice).isEqualByComparingTo(BigDecimal("10.0"))
        assertThat(configuration.sectors.first().maxCapacity).isEqualTo(100)
        assertThat(configuration.spots).hasSize(1)
        assertThat(configuration.spots.first().id).isEqualTo(1)
        assertThat(configuration.spots.first().sectorId).isEqualTo("A")

        server.verify()
    }
}
