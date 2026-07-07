package br.com.estapar.parking.service.garage

import br.com.estapar.parking.client.garage.GarageClient
import br.com.estapar.parking.repository.GarageRepository
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Service

@Service
class GarageInitializationService(
    private val garageClient: GarageClient,
    private val garageRepository: GarageRepository,
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        val configuration = garageClient.fetchConfiguration()
        garageRepository.save(configuration)
    }
}
