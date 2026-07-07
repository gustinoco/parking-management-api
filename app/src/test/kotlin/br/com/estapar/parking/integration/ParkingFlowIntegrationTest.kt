package br.com.estapar.parking.integration

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.ParkedEvent
import br.com.estapar.parking.domain.garage.GarageConfiguration
import br.com.estapar.parking.domain.garage.ParkingSpot
import br.com.estapar.parking.domain.garage.Sector
import br.com.estapar.parking.domain.revenue.RevenueQuery
import br.com.estapar.parking.repository.GarageRepository
import br.com.estapar.parking.repository.ParkingEventInsightRepository
import br.com.estapar.parking.service.garage.GarageInitializationService
import br.com.estapar.parking.messaging.outbox.OutboxPublisher
import br.com.estapar.parking.service.revenue.RevenueService
import br.com.estapar.parking.service.webhook.WebhookService
import com.fasterxml.jackson.databind.ObjectMapper
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.common.serialization.StringDeserializer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.kafka.test.utils.KafkaTestUtils
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.testcontainers.containers.MySQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.kafka.KafkaContainer
import org.testcontainers.utility.DockerImageName
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(
    properties = [
        "garage.kafka.topic=parking.events.integration",
        "garage.outbox.publish-delay=3600000",
    ],
)
class ParkingFlowIntegrationTest {

    @MockitoBean
    private lateinit var garageInitializationService: GarageInitializationService

    @Autowired
    private lateinit var garageRepository: GarageRepository

    @Autowired
    private lateinit var webhookService: WebhookService

    @Autowired
    private lateinit var revenueService: RevenueService

    @Autowired
    private lateinit var outboxPublisher: OutboxPublisher

    @Autowired
    private lateinit var insightRepository: ParkingEventInsightRepository

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    private val consumers = mutableListOf<org.apache.kafka.clients.consumer.Consumer<String, String>>()

    @BeforeEach
    fun setUp() {
        cleanDatabase()
        garageRepository.save(
            GarageConfiguration(
                sectors = listOf(Sector("A", BigDecimal("10.00"), 10)),
                spots = listOf(ParkingSpot(1L, "A", -23.561684, -46.655981)),
            ),
        )
    }

    @AfterEach
    fun tearDown() {
        consumers.forEach { it.close() }
        consumers.clear()
    }

    @Test
    fun `should persist complete flow calculate revenue and publish outbox to kafka`() {
        val consumer = kafkaConsumer("complete-flow")
        consumer.subscribe(listOf(TOPIC))

        webhookService.process(EntryEvent(PLATE, Instant.parse("2025-01-01T12:00:00Z")))
        webhookService.process(ParkedEvent(PLATE, -23.561684, -46.655981))
        webhookService.process(ExitEvent(PLATE, Instant.parse("2025-01-01T13:01:00Z")))

        val session = jdbcTemplate.queryForMap(
            """
            SELECT status, spot_id, price_factor, base_price_snapshot, amount
            FROM parking_sessions
            WHERE license_plate = ?
            """.trimIndent(),
            PLATE,
        )
        assertThat(session["status"]).isEqualTo("EXITED")
        assertThat((session["spot_id"] as Number).toLong()).isEqualTo(1L)
        assertThat(session["price_factor"] as BigDecimal).isEqualByComparingTo("0.90")
        assertThat(session["base_price_snapshot"] as BigDecimal).isEqualByComparingTo("10.00")
        assertThat(session["amount"] as BigDecimal).isEqualByComparingTo("18.00")

        val revenue = revenueService.find(RevenueQuery(LocalDate.of(2025, 1, 1), "A"))
        assertThat(revenue.amount).isEqualByComparingTo("18.00")
        assertThat(count("processed_webhook_events")).isEqualTo(3)
        assertThat(count("parking_event_insights")).isEqualTo(3)
        assertThat(count("outbox_events")).isEqualTo(3)

        val exitInsight = jdbcTemplate.queryForMap(
            """
            SELECT sector_id, spot_id, duration_minutes, price_factor,
                   base_price_snapshot, amount
            FROM parking_event_insights
            WHERE event_type = 'EXIT'
            """.trimIndent(),
        )
        assertThat(exitInsight["sector_id"]).isEqualTo("A")
        assertThat((exitInsight["spot_id"] as Number).toLong()).isEqualTo(1L)
        assertThat((exitInsight["duration_minutes"] as Number).toLong()).isEqualTo(61L)
        assertThat(exitInsight["price_factor"] as BigDecimal).isEqualByComparingTo("0.90")
        assertThat(exitInsight["base_price_snapshot"] as BigDecimal).isEqualByComparingTo("10.00")
        assertThat(exitInsight["amount"] as BigDecimal).isEqualByComparingTo("18.00")

        val recentInsights = insightRepository.findRecent(3)
        assertThat(recentInsights).hasSize(3)
        assertThat(recentInsights.first().eventType.name).isEqualTo("EXIT")
        assertThat(recentInsights.first().amount).isEqualByComparingTo("18.00")

        outboxPublisher.publishPending()

        val records = KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(10), 3)
        assertThat(records.count()).isEqualTo(3)
        assertThat(records.map { it.key() }).containsOnly(PLATE)
        val messages = records.map { objectMapper.readTree(it.value()) }
        assertThat(messages.map { it["eventType"].asText() })
            .containsExactlyInAnyOrder("ENTRY", "PARKED", "EXIT")
        val exitMessage = messages.single { it["eventType"].asText() == "EXIT" }
        assertThat(exitMessage["sectorId"].asText()).isEqualTo("A")
        assertThat(exitMessage["durationMinutes"].asLong()).isEqualTo(61L)
        assertThat(exitMessage["priceFactor"].decimalValue()).isEqualByComparingTo("0.90")
        assertThat(exitMessage["basePriceSnapshot"].decimalValue()).isEqualByComparingTo("10.00")
        assertThat(exitMessage["amount"].decimalValue()).isEqualByComparingTo("18.00")
        assertThat(
            requireNotNull(
                jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM outbox_events WHERE published_at IS NOT NULL",
                    Long::class.java,
                ),
            ),
        ).isEqualTo(3L)
    }

    @Test
    fun `should process concurrent duplicate webhook only once`() {
        val event = EntryEvent(PLATE, Instant.parse("2025-01-01T12:00:00Z"))
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)

        try {
            val tasks = (1..2).map {
                executor.submit {
                    start.await()
                    webhookService.process(event)
                }
            }
            start.countDown()
            tasks.forEach { it.get(10, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }

        assertThat(count("parking_sessions")).isEqualTo(1)
        assertThat(count("processed_webhook_events")).isEqualTo(1)
        assertThat(count("parking_event_insights")).isEqualTo(1)
        assertThat(count("outbox_events")).isEqualTo(1)
    }

    private fun kafkaConsumer(groupId: String): org.apache.kafka.clients.consumer.Consumer<String, String> {
        val properties = KafkaTestUtils.consumerProps(kafka.bootstrapServers, groupId, "true")
        properties[ConsumerConfig.AUTO_OFFSET_RESET_CONFIG] = "earliest"
        return DefaultKafkaConsumerFactory(properties, StringDeserializer(), StringDeserializer())
            .createConsumer()
            .also(consumers::add)
    }

    private fun count(table: String): Int = requireNotNull(
        jdbcTemplate.queryForObject("SELECT COUNT(*) FROM $table", Int::class.java),
    )

    private fun cleanDatabase() {
        jdbcTemplate.execute("DELETE FROM outbox_events")
        jdbcTemplate.execute("DELETE FROM parking_event_insights")
        jdbcTemplate.execute("DELETE FROM processed_webhook_events")
        jdbcTemplate.execute("DELETE FROM parking_sessions")
        jdbcTemplate.execute("DELETE FROM parking_spots")
        jdbcTemplate.execute("DELETE FROM sectors")
    }

    companion object {
        private const val TOPIC = "parking.events.integration"
        private const val PLATE = "ZUL0001"

        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer<Nothing>(DockerImageName.parse("mysql:8.4.10"))

        @Container
        @ServiceConnection
        @JvmStatic
        val kafka = KafkaContainer(DockerImageName.parse("apache/kafka:4.3.1"))
    }
}
