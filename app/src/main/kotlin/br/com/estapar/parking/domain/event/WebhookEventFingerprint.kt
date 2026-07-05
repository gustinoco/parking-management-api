package br.com.estapar.parking.domain.event

import java.math.BigDecimal
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.HexFormat
import java.util.Locale

object WebhookEventFingerprint {
    fun from(event: GarageEvent): String {
        val licensePlate = event.licensePlate.trim().uppercase(Locale.ROOT)
        val naturalKey = when (event) {
            is EntryEvent -> "${event.type}|$licensePlate|${event.entryTime}"
            is ParkedEvent -> "${event.type}|$licensePlate|${coordinate(event.latitude)}|${coordinate(event.longitude)}"
            is ExitEvent -> "${event.type}|$licensePlate|${event.exitTime}"
        }

        return HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256")
                .digest(naturalKey.toByteArray(StandardCharsets.UTF_8)),
        )
    }

    private fun coordinate(value: Double): String = BigDecimal
        .valueOf(value)
        .stripTrailingZeros()
        .toPlainString()
}
