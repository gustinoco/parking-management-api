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
)
