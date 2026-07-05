package br.com.estapar.parking.domain.event

@JvmRecord
data class OutboxEvent(
    val eventId: String,
    val aggregateKey: String,
    val payload: String,
)
