package br.com.estapar.parking.domain.parking

import java.math.BigDecimal
import java.time.Instant

@JvmRecord
data class ParkingSession(
    val id: Long?,
    val licensePlate: String,
    val entryTime: Instant,
    val exitTime: Instant?,
    val spotId: Long?,
    val status: ParkingSessionStatus,
    val priceFactor: BigDecimal,
    val amount: BigDecimal?,
) {
    fun parkedAt(spotId: Long): ParkingSession {
        check(status == ParkingSessionStatus.ENTERED) {
            "Only an entered parking session can be parked"
        }

        return copy(
            spotId = spotId,
            status = ParkingSessionStatus.PARKED,
        )
    }

    companion object {
        fun entered(
            licensePlate: String,
            entryTime: Instant,
            priceFactor: BigDecimal,
        ) = ParkingSession(
            id = null,
            licensePlate = licensePlate,
            entryTime = entryTime,
            exitTime = null,
            spotId = null,
            status = ParkingSessionStatus.ENTERED,
            priceFactor = priceFactor,
            amount = null,
        )
    }
}
