package br.com.estapar.parking.service

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.exception.GarageFullException
import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.domain.garage.Sector
import br.com.estapar.parking.domain.parking.ParkingSession
import br.com.estapar.parking.domain.parking.ParkingSessionStatus
import br.com.estapar.parking.repository.GarageRepository
import br.com.estapar.parking.repository.ParkingSessionRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant

class WebhookServiceTest {
    private val garageRepository = FakeGarageRepository(capacity = 4)
    private val parkingSessionRepository = FakeParkingSessionRepository()
    private val service = WebhookService(garageRepository, parkingSessionRepository)

    @Test
    fun `should create entered session with dynamic price snapshot`() {
        service.process(EntryEvent(" zul0001 ", ENTRY_TIME))

        assertThat(parkingSessionRepository.sessions).hasSize(1)
        val session = parkingSessionRepository.sessions.first()
        assertThat(session.licensePlate).isEqualTo("ZUL0001")
        assertThat(session.entryTime).isEqualTo(ENTRY_TIME)
        assertThat(session.status).isEqualTo(ParkingSessionStatus.ENTERED)
        assertThat(session.priceFactor).isEqualByComparingTo(BigDecimal("0.90"))
    }

    @Test
    fun `should ignore duplicate entry for active license plate`() {
        parkingSessionRepository.sessions += activeSession("ZUL0001")

        service.process(EntryEvent("ZUL0001", ENTRY_TIME.plusSeconds(60)))

        assertThat(parkingSessionRepository.sessions).hasSize(1)
    }

    @Test
    fun `should reject entry when garage is full`() {
        repeat(4) { index ->
            parkingSessionRepository.sessions += activeSession("ZUL000$index")
        }

        assertThatThrownBy {
            service.process(EntryEvent("ZUL9999", ENTRY_TIME))
        }.isInstanceOf(GarageFullException::class.java)
    }

    private fun activeSession(licensePlate: String) = ParkingSession.entered(
        licensePlate = licensePlate,
        entryTime = ENTRY_TIME,
        priceFactor = BigDecimal("1.00"),
    )

    private class FakeGarageRepository(capacity: Int) : GarageRepository {
        private val sectors = listOf(Sector("A", BigDecimal.TEN, capacity))

        override fun save(configuration: GarageConfiguration) = Unit

        override fun findConfiguration(): GarageConfiguration? = null

        override fun lockSectors(): List<Sector> = sectors
    }

    private class FakeParkingSessionRepository : ParkingSessionRepository {
        val sessions = mutableListOf<ParkingSession>()

        override fun save(session: ParkingSession): ParkingSession {
            val persistedSession = session.copy(id = sessions.size.toLong() + 1)
            sessions += persistedSession
            return persistedSession
        }

        override fun countActive(): Long = sessions.count {
            it.status == ParkingSessionStatus.ENTERED || it.status == ParkingSessionStatus.PARKED
        }.toLong()

        override fun findActiveByLicensePlateForUpdate(licensePlate: String): ParkingSession? = sessions
            .firstOrNull {
                it.licensePlate == licensePlate && it.status != ParkingSessionStatus.EXITED
            }

        override fun findActiveBySpotIdForUpdate(spotId: Long): ParkingSession? = sessions
            .firstOrNull {
                it.spotId == spotId && it.status == ParkingSessionStatus.PARKED
            }
    }

    private companion object {
        val ENTRY_TIME: Instant = Instant.parse("2025-01-01T12:00:00Z")
    }
}
