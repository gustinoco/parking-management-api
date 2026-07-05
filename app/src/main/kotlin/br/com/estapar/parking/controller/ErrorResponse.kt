package br.com.estapar.parking.controller

import com.fasterxml.jackson.annotation.JsonFormat
import java.time.Instant

@JvmRecord
data class ErrorResponse(
    @get:JsonFormat(shape = JsonFormat.Shape.STRING)
    val timestamp: Instant,
    val status: Int,
    val error: String,
    val code: ApiErrorCode,
    val message: String,
    val path: String,
)
