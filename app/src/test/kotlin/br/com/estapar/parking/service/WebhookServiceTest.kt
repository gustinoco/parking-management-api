package br.com.estapar.parking.service

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.OutboxEvent
import br.com.estapar.parking.domain.event.ParkingEventMessage
import br.com.estapar.parking.domain.event.ParkedEvent
import br.com.estapar.parking.domain.exception.GarageFullException
import br.com.estapar.parking.domain.exception.InvalidParkingTransitionException
import br.com.estapar.parking.domain.exception.ParkingSessionNotFoundException
import br.com.estapar.parking.domain.exception.ParkingSpotOccupiedException
import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.domain.garage.ParkingSpot
import br.com.estapar.parking.domain.garage.Sector
import br.com.estapar.parking.domain.insight.ParkingEventInsight
import br.com.estapar.parking.domain.parking.ParkingSession
import br.com.estapar.parking.domain.parking.ParkingSessionStatus
import br.com.estapar.parking.repository.GarageRepository
import br.com.estapar.parking.repository.ParkingSessionRepository
import br.com.estapar.parking.repository.OutboxRepository
import br.com.estapar.parking.repository.ParkingEventInsightRepository
import br.com.estapar.parking.repository.ProcessedWebhookEventRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.Clock
import java.time.ZoneOffset

class WebhookServiceTest {
    private val garageRepository = FakeGarageRepository(capacity = 4)
    private val parkingSessionRepository = FakeParkingSessionRepository()
    private val processedEventRepository = FakeProcessedWebhookEventRepository()
    private val insightRepository = FakeParkingEventInsightRepository()
    private val outboxRepository = FakeOutboxRepository()
    private val service = WebhookService(
        garageRepository,
        parkingSessionRepository,
        processedEventRepository,
        insightRepository,
        outboxRepository,
        Clock.fixed(ENTRY_TIME, ZoneOffset.UTC),
    )

    @Test
    fun `should create entered session with dynamic price snapshot`() {
        service.process(EntryEvent(" zul0001 ", ENTRY_TIME))

        assertThat(parkingSessionRepository.sessions).hasSize(1)
        val session = parkingSessionRepository.sessions.first()
        assertThat(session.licensePlate).isEqualTo("ZUL0001")
        assertThat(session.entryTime).isEqualTo(ENTRY_TIME)
        assertThat(session.status).isEqualTo(ParkingSessionStatus.ENTERED)
        assertThat(session.priceFactor).isEqualByComparingTo(BigDecimal("0.90"))
        val insight = insightRepository.insights.single()
        assertThat(insight.eventType).isEqualTo(br.com.estapar.parking.domain.event.EventType.ENTRY)
        assertThat(insight.sessionId).isEqualTo(session.id)
        assertThat(insight.occurredAt).isEqualTo(ENTRY_TIME)
        assertThat(insight.amount).isNull()
    }

    @Test
    fun `should ignore duplicate entry for active license plate`() {
        parkingSessionRepository.sessions += activeSession("ZUL0001").copy(id = 1)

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

    @Test
    fun `should bind entered vehicle to parking spot`() {
        service.process(EntryEvent("ZUL0001", ENTRY_TIME))

        service.process(ParkedEvent("ZUL0001", SPOT_LATITUDE, SPOT_LONGITUDE))

        assertThat(parkingSessionRepository.sessions).hasSize(1)
        assertThat(parkingSessionRepository.sessions.first().status).isEqualTo(ParkingSessionStatus.PARKED)
        assertThat(parkingSessionRepository.sessions.first().spotId).isEqualTo(1L)
        assertThat(parkingSessionRepository.sessions.first().basePriceSnapshot)
            .isEqualByComparingTo(BigDecimal.TEN)
    }

    @Test
    fun `should ignore duplicate parked event for same spot`() {
        service.process(EntryEvent("ZUL0001", ENTRY_TIME))
        service.process(ParkedEvent("ZUL0001", SPOT_LATITUDE, SPOT_LONGITUDE))

        service.process(ParkedEvent("ZUL0001", SPOT_LATITUDE, SPOT_LONGITUDE))

        assertThat(parkingSessionRepository.sessions).hasSize(1)
        assertThat(parkingSessionRepository.sessions.first().spotId).isEqualTo(1L)
    }

    @Test
    fun `should reject parked event without active entry`() {
        assertThatThrownBy {
            service.process(ParkedEvent("ZUL0001", SPOT_LATITUDE, SPOT_LONGITUDE))
        }.isInstanceOf(ParkingSessionNotFoundException::class.java)
    }

    @Test
    fun `should reject parking spot occupied by another vehicle`() {
        parkingSessionRepository.sessions += activeSession("ZUL0001")
            .copy(id = 1, spotId = 1, status = ParkingSessionStatus.PARKED)
        parkingSessionRepository.sessions += activeSession("ZUL0002").copy(id = 2)

        assertThatThrownBy {
            service.process(ParkedEvent("ZUL0002", SPOT_LATITUDE, SPOT_LONGITUDE))
        }.isInstanceOf(ParkingSpotOccupiedException::class.java)
    }

    @Test
    fun `should reject moving parked vehicle to another spot`() {
        parkingSessionRepository.sessions += activeSession("ZUL0001")
            .copy(id = 1, spotId = 1, status = ParkingSessionStatus.PARKED)

        assertThatThrownBy {
            service.process(ParkedEvent("ZUL0001", SECOND_SPOT_LATITUDE, SECOND_SPOT_LONGITUDE))
        }.isInstanceOf(InvalidParkingTransitionException::class.java)
    }

    @Test
    fun `should exit parked vehicle and release spot`() {
        service.process(EntryEvent("ZUL0001", ENTRY_TIME))
        service.process(ParkedEvent("ZUL0001", SPOT_LATITUDE, SPOT_LONGITUDE))

        service.process(ExitEvent("ZUL0001", ENTRY_TIME.plusSeconds(31 * 60)))

        val session = parkingSessionRepository.sessions.single()
        assertThat(session.status).isEqualTo(ParkingSessionStatus.EXITED)
        assertThat(session.exitTime).isEqualTo(ENTRY_TIME.plusSeconds(31 * 60))
        assertThat(session.amount).isEqualByComparingTo(BigDecimal("9.00"))
        assertThat(parkingSessionRepository.findActiveBySpotIdForUpdate(1)).isNull()
        val insight = insightRepository.insights.last()
        assertThat(insight.sectorId).isEqualTo("A")
        assertThat(insight.spotId).isEqualTo(1L)
        assertThat(insight.durationMinutes).isEqualTo(31L)
        assertThat(insight.basePriceSnapshot).isEqualByComparingTo(BigDecimal.TEN)
        assertThat(insight.amount).isEqualByComparingTo(BigDecimal("9.00"))
    }

    @Test
    fun `should ignore duplicate exit with same timestamp`() {
        val exitTime = ENTRY_TIME.plusSeconds(31 * 60)
        service.process(EntryEvent("ZUL0001", ENTRY_TIME))
        service.process(ParkedEvent("ZUL0001", SPOT_LATITUDE, SPOT_LONGITUDE))
        service.process(ExitEvent("ZUL0001", exitTime))

        service.process(ExitEvent("ZUL0001", exitTime))

        assertThat(parkingSessionRepository.sessions).hasSize(1)
        assertThat(parkingSessionRepository.sessions.single().status).isEqualTo(ParkingSessionStatus.EXITED)
        assertThat(outboxRepository.messages).hasSize(3)
    }

    @Test
    fun `should reject exit before parked event`() {
        service.process(EntryEvent("ZUL0001", ENTRY_TIME))

        assertThatThrownBy {
            service.process(ExitEvent("ZUL0001", ENTRY_TIME.plusSeconds(60)))
        }.isInstanceOf(InvalidParkingTransitionException::class.java)
    }

    @Test
    fun `should ignore old entry retried after completed session`() {
        val entryEvent = EntryEvent("ZUL0001", ENTRY_TIME)
        service.process(entryEvent)
        service.process(ParkedEvent("ZUL0001", SPOT_LATITUDE, SPOT_LONGITUDE))
        service.process(ExitEvent("ZUL0001", ENTRY_TIME.plusSeconds(31 * 60)))

        service.process(entryEvent)

        assertThat(parkingSessionRepository.sessions).hasSize(1)
        assertThat(parkingSessionRepository.sessions.single().status).isEqualTo(ParkingSessionStatus.EXITED)
    }

    private fun activeSession(licensePlate: String) = ParkingSession.entered(
        licensePlate = licensePlate,
        entryTime = ENTRY_TIME,
        priceFactor = BigDecimal("1.00"),
    )

    private class FakeGarageRepository(capacity: Int) : GarageRepository {
        private val sectors = listOf(Sector("A", BigDecimal.TEN, capacity))
        private val spots = listOf(
            ParkingSpot(1, "A", SPOT_LATITUDE, SPOT_LONGITUDE),
            ParkingSpot(2, "A", SECOND_SPOT_LATITUDE, SECOND_SPOT_LONGITUDE),
        )

        override fun save(configuration: GarageConfiguration) = Unit

        override fun findConfiguration(): GarageConfiguration? = null

        override fun lockSectors(): List<Sector> = sectors

        override fun findSpotByCoordinatesForUpdate(
            latitude: Double,
            longitude: Double,
        ): ParkingSpot? = spots.firstOrNull {
            it.latitude == latitude && it.longitude == longitude
        }

        override fun findSectorBySpotId(spotId: Long): Sector? = spots
            .firstOrNull { it.id == spotId }
            ?.let { spot -> sectors.firstOrNull { it.id == spot.sectorId } }
    }

    private class FakeParkingSessionRepository : ParkingSessionRepository {
        val sessions = mutableListOf<ParkingSession>()

        override fun save(session: ParkingSession): ParkingSession {
            val persistedSession = if (session.id == null) {
                session.copy(id = sessions.size.toLong() + 1)
            } else {
                session
            }
            val index = sessions.indexOfFirst { it.id == persistedSession.id }
            if (index >= 0) {
                sessions[index] = persistedSession
            } else {
                sessions += persistedSession
            }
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

        override fun findLatestByLicensePlate(licensePlate: String): ParkingSession? = sessions
            .lastOrNull { it.licensePlate == licensePlate }
    }

    private class FakeProcessedWebhookEventRepository : ProcessedWebhookEventRepository {
        private val eventIds = mutableSetOf<String>()

        override fun exists(eventId: String): Boolean = eventId in eventIds

        override fun save(
            eventId: String,
            eventType: br.com.estapar.parking.domain.event.EventType,
            licensePlate: String,
        ) {
            eventIds += eventId
        }
    }

    private class FakeOutboxRepository : OutboxRepository {
        val messages = mutableListOf<ParkingEventMessage>()

        override fun save(message: ParkingEventMessage) {
            messages += message
        }

        override fun lockPending(limit: Int): List<OutboxEvent> = emptyList()

        override fun markPublished(eventId: String, publishedAt: Instant) = Unit

        override fun markFailed(eventId: String, error: String) = Unit
    }

    private class FakeParkingEventInsightRepository : ParkingEventInsightRepository {
        val insights = mutableListOf<ParkingEventInsight>()

        override fun save(insight: ParkingEventInsight) {
            if (insights.none { it.eventId == insight.eventId }) {
                insights += insight
            }
        }

        override fun findRecent(limit: Int): List<ParkingEventInsight> = insights.takeLast(limit).reversed()
    }

    private companion object {
        val ENTRY_TIME: Instant = Instant.parse("2025-01-01T12:00:00Z")
        const val SPOT_LATITUDE = -23.561684
        const val SPOT_LONGITUDE = -46.655981
        const val SECOND_SPOT_LATITUDE = -23.561685
        const val SECOND_SPOT_LONGITUDE = -46.655982
    }
}
