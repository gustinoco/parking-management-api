package br.com.estapar.parking.messaging

interface EventPublisher {
    fun publish(key: String, payload: String)
}
