package br.com.estapar.parking.repository.entity

import br.com.estapar.parking.domain.parking.ParkingSession
import br.com.estapar.parking.domain.parking.ParkingSessionStatus
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.math.BigDecimal
import java.time.Instant

@JvmRecord
@Table("parking_sessions")
data class ParkingSessionEntity(
    @Id
    val id: Long?,
    @Column("license_plate")
    val licensePlate: String,
    @Column("entry_time")
    val entryTime: Instant,
    @Column("exit_time")
    val exitTime: Instant?,
    @Column("spot_id")
    val spotId: Long?,
    val status: ParkingSessionStatus,
    @Column("price_factor")
    val priceFactor: BigDecimal,
    @Column("base_price_snapshot")
    val basePriceSnapshot: BigDecimal?,
    val amount: BigDecimal?,
) {
    fun toDomain() = ParkingSession(
        id = id,
        licensePlate = licensePlate,
        entryTime = entryTime,
        exitTime = exitTime,
        spotId = spotId,
        status = status,
        priceFactor = priceFactor,
        basePriceSnapshot = basePriceSnapshot,
        amount = amount,
    )

    companion object {
        fun fromDomain(session: ParkingSession) = ParkingSessionEntity(
            id = session.id,
            licensePlate = session.licensePlate,
            entryTime = session.entryTime,
            exitTime = session.exitTime,
            spotId = session.spotId,
            status = session.status,
            priceFactor = session.priceFactor,
            basePriceSnapshot = session.basePriceSnapshot,
            amount = session.amount,
        )
    }
}
