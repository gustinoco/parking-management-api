package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.parking.ParkingSession
import br.com.estapar.parking.repository.entity.ParkingSessionEntity
import br.com.estapar.parking.repository.jdbc.ParkingSessionJdbcRepository
import org.springframework.stereotype.Repository

@Repository
class ParkingSessionJdbcAdapter(
    private val repository: ParkingSessionJdbcRepository,
) : ParkingSessionRepository {

    override fun save(session: ParkingSession): ParkingSession = repository
        .save(ParkingSessionEntity.fromDomain(session))
        .toDomain()

    override fun countActive(): Long = repository.countActive()

    override fun findActiveByLicensePlateForUpdate(licensePlate: String): ParkingSession? = repository
        .findActiveByLicensePlateForUpdate(licensePlate)
        ?.toDomain()

    override fun findActiveBySpotIdForUpdate(spotId: Long): ParkingSession? = repository
        .findActiveBySpotIdForUpdate(spotId)
        ?.toDomain()

    override fun findLatestByLicensePlate(licensePlate: String): ParkingSession? = repository
        .findLatestByLicensePlate(licensePlate)
        ?.toDomain()
}
