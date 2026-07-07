package br.com.estapar.parking.controller.response

import br.com.estapar.parking.configuration.GarageConfiguration

@JvmRecord
data class DemoGarageResponse(
    val sectors: List<DemoSectorResponse>,
    val spots: List<DemoSpotResponse>,
) {
    companion object {
        fun fromDomain(configuration: GarageConfiguration) = DemoGarageResponse(
            sectors = configuration.sectors.map {
                DemoSectorResponse(it.id, it.basePrice, it.maxCapacity)
            },
            spots = configuration.spots.map {
                DemoSpotResponse(it.id, it.sectorId, it.latitude, it.longitude)
            },
        )
    }
}