package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.garage.GarageConfiguration

interface GarageRepository {
    fun replace(configuration: GarageConfiguration)

    fun findConfiguration(): GarageConfiguration?
}