package br.com.estapar.parking.controller.request

import br.com.estapar.parking.domain.event.EntryEvent
import br.com.estapar.parking.domain.event.EventType
import br.com.estapar.parking.domain.event.ExitEvent
import br.com.estapar.parking.domain.event.GarageEvent
import br.com.estapar.parking.domain.event.ParkedEvent
import br.com.estapar.parking.exception.ErrorMessages
import br.com.estapar.parking.exception.InvalidWebhookEventException
import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant

@JvmRecord
data class WebhookRequest(
    @param:JsonProperty("license_plate")
    @field:NotBlank(message = ErrorMessages.LICENSE_PLATE_REQUIRED)
    @field:Size(max = 10, message = ErrorMessages.LICENSE_PLATE_MAX_SIZE)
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
            return EntryEvent(
                licensePlate,
                entryTime.requiredFor("entry_time", EventType.ENTRY),
            )
        }
        if (eventType == EventType.PARKED) {
            val latitude = lat.requiredFor("lat", EventType.PARKED)
            val longitude = lng.requiredFor("lng", EventType.PARKED)
            validateCoordinates(latitude, longitude)
            return ParkedEvent(licensePlate, latitude, longitude)
        }
        return ExitEvent(
            licensePlate,
            exitTime.requiredFor("exit_time", EventType.EXIT),
        )
    }

    private fun <T> T?.requiredFor(field: String, type: EventType): T =
        this ?: throw InvalidWebhookEventException(ErrorMessages.requiredForEvent(field, type.name))

    private fun validateCoordinates(latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || latitude !in -90.0..90.0) {
            throw InvalidWebhookEventException(ErrorMessages.LATITUDE_OUT_OF_RANGE)
        }
        if (!longitude.isFinite() || longitude !in -180.0..180.0) {
            throw InvalidWebhookEventException(ErrorMessages.LONGITUDE_OUT_OF_RANGE)
        }
    }
}
