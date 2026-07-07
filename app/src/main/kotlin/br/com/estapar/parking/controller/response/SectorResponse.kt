package br.com.estapar.parking.client.garage.http.dto

import br.com.estapar.parking.domain.garage.Sector
import com.fasterxml.jackson.annotation.JsonAlias
import com.fasterxml.jackson.annotation.JsonProperty
import java.math.BigDecimal

@JvmRecord
data class SectorResponse(
    val sector: String,
    @param:JsonAlias("base_price")
    val basePrice: BigDecimal,
    @param:JsonProperty("max_capacity")
    val maxCapacity: Int,
) {
    fun toDomain() = Sector(
        id = sector,
        basePrice = basePrice,
        maxCapacity = maxCapacity,
    )
}
