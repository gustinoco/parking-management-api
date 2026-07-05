package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.repository.entity.ParkingSessionEntity
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.repository.CrudRepository
import org.springframework.data.repository.query.Param

interface ParkingSessionJdbcRepository : CrudRepository<ParkingSessionEntity, Long> {

    @Query("SELECT COUNT(*) FROM parking_sessions WHERE status IN ('ENTERED', 'PARKED')")
    fun countActive(): Long

    @Query(
        """
        SELECT id, license_plate, entry_time, exit_time, spot_id, status,
               price_factor, base_price_snapshot, amount
        FROM parking_sessions
        WHERE active_license_plate = :licensePlate
        FOR UPDATE
        """,
    )
    fun findActiveByLicensePlateForUpdate(
        @Param("licensePlate") licensePlate: String,
    ): ParkingSessionEntity?

    @Query(
        """
        SELECT id, license_plate, entry_time, exit_time, spot_id, status,
               price_factor, base_price_snapshot, amount
        FROM parking_sessions
        WHERE active_spot_id = :spotId
        FOR UPDATE
        """,
    )
    fun findActiveBySpotIdForUpdate(
        @Param("spotId") spotId: Long,
    ): ParkingSessionEntity?

    @Query(
        """
        SELECT id, license_plate, entry_time, exit_time, spot_id, status,
               price_factor, base_price_snapshot, amount
        FROM parking_sessions
        WHERE license_plate = :licensePlate
        ORDER BY id DESC
        LIMIT 1
        """,
    )
    fun findLatestByLicensePlate(
        @Param("licensePlate") licensePlate: String,
    ): ParkingSessionEntity?
}
