package br.com.estapar.parking.infra.web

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
    val entryTime: Instant? = null,
    @param:JsonProperty("exit_time")
    val exitTime: Instant? = null,
    val lat: Double? = null,
    val lng: Double? = null,
) {
    fun toDomain(): GarageEvent = when (eventType) {
        EventType.ENTRY -> EntryEvent(licensePlate, requireNotNull(entryTime))
        EventType.PARKED -> ParkedEvent(licensePlate, requireNotNull(lat), requireNotNull(lng))
        EventType.EXIT -> ExitEvent(licensePlate, requireNotNull(exitTime))
    }
}
