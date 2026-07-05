package br.com.estapar.parking.repository.entity

import br.com.estapar.parking.domain.garage.ParkingSpot
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table

@JvmRecord
@Table("parking_spots")
data class ParkingSpotEntity(
    @Id
    val id: Long,
    @Column("sector_id")
    val sectorId: String,
    val latitude: Double,
    val longitude: Double,
) {
    fun toDomain() = ParkingSpot(
        id = id,
        sectorId = sectorId,
        latitude = latitude,
        longitude = longitude,
    )

    companion object {
        fun fromDomain(spot: ParkingSpot) = ParkingSpotEntity(
            id = spot.id,
            sectorId = spot.sectorId,
            latitude = spot.latitude,
            longitude = spot.longitude,
        )
    }
}
