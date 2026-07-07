package br.com.estapar.parking.client.garage

import br.com.estapar.parking.configuration.GarageConfiguration

interface GarageClient {
    fun fetchConfiguration(): GarageConfiguration
}