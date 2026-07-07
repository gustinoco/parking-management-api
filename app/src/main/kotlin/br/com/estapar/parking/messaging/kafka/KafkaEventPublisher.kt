package br.com.estapar.parking.messaging.kafka

import br.com.estapar.parking.messaging.EventPublisher
import org.springframework.beans.factory.annotation.Value
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

@Component
class KafkaEventPublisher(
    private val kafkaTemplate: KafkaTemplate<String, String>,
    @Value("\${garage.kafka.topic}") private val topic: String,
) : EventPublisher {

    override fun publish(key: String, payload: String) {
        kafkaTemplate.send(topic, key, payload).get(10, TimeUnit.SECONDS)
    }
}
