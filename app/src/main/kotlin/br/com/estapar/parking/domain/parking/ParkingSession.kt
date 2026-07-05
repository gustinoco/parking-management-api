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
    val basePriceSnapshot: BigDecimal?,
    val amount: BigDecimal?,
) {
    fun parkedAt(spotId: Long, basePrice: BigDecimal): ParkingSession {
        check(status == ParkingSessionStatus.ENTERED) {
            "Only an entered parking session can be parked"
        }

        return copy(
            spotId = spotId,
            status = ParkingSessionStatus.PARKED,
            basePriceSnapshot = basePrice,
        )
    }

    fun exitedAt(exitTime: Instant, amount: BigDecimal): ParkingSession {
        check(status == ParkingSessionStatus.PARKED) {
            "Only a parked session can be exited"
        }
        require(!exitTime.isBefore(entryTime)) {
            "Exit time must not be before entry time"
        }

        return copy(
            exitTime = exitTime,
            status = ParkingSessionStatus.EXITED,
            amount = amount,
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
            basePriceSnapshot = null,
            amount = null,
        )
    }
}
