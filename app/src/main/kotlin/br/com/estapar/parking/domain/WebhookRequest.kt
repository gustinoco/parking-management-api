package br.com.estapar.parking.domain

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.EventType
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.GarageEvent
import br.com.estapar.parking.domain.event.ParkedEvent
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.Instant

@JvmRecord
data class WebhookRequest(
    @param:JsonProperty("license_plate")
    val licensePlate: String,
    @param:JsonProperty("event_type")
    val eventType: EventType,
    @param:JsonProperty("entry_time")
    val entryTime: Instant?,
    @param:JsonProperty("exit_time")
    val exitTime: Instant?,
    val lat: Double?,
    val lng: Double?,
) {
    fun toDomain(): GarageEvent {
        if (eventType == EventType.ENTRY) {
            return EntryEvent(licensePlate, requireNotNull(entryTime))
        }
        if (eventType == EventType.PARKED) {
            return ParkedEvent(licensePlate, requireNotNull(lat), requireNotNull(lng))
        }
        return ExitEvent(licensePlate, requireNotNull(exitTime))
    }
}
