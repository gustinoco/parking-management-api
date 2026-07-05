package br.com.estapar.parking.service

import br.com.estapar.parking.domain.exception.GarageNotConfiguredException
import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.repository.GarageRepository
import org.springframework.stereotype.Service

@Service
class GarageQueryService(
    private val garageRepository: GarageRepository,
) {
    fun findConfiguration(): GarageConfiguration =
        garageRepository.findConfiguration() ?: throw GarageNotConfiguredException()
}
