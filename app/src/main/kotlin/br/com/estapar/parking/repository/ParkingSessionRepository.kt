package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.parking.ParkingSession

interface ParkingSessionRepository {
    fun save(session: ParkingSession): ParkingSession

    fun countActive(): Long

    fun findActiveByLicensePlateForUpdate(licensePlate: String): ParkingSession?

    fun findActiveBySpotIdForUpdate(spotId: Long): ParkingSession?

    fun findLatestByLicensePlate(licensePlate: String): ParkingSession?
}
