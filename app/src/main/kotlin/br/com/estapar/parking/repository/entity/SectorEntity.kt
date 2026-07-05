package br.com.estapar.parking.repository.entity

import br.com.estapar.parking.domain.garage.Sector
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.math.BigDecimal

@JvmRecord
@Table("sectors")
data class SectorEntity(
    @Id
    @Column("sector_id")
    val id: String,
    @Column("base_price")
    val basePrice: BigDecimal,
    @Column("max_capacity")
    val maxCapacity: Int,
) {
    fun toDomain() = Sector(
        id = id,
        basePrice = basePrice,
        maxCapacity = maxCapacity,
    )

    companion object {
        fun fromDomain(sector: Sector) = SectorEntity(
            id = sector.id,
            basePrice = sector.basePrice,
            maxCapacity = sector.maxCapacity,
        )
    }
}
