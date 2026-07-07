package br.com.estapar.parking.controller.response


@JvmRecord data class DemoSpotResponse(
    val id: Long,
    val sectorId: String,
    val latitude: Double,
    val longitude: Double,
)