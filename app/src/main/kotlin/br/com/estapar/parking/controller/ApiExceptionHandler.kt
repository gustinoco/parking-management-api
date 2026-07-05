package br.com.estapar.parking.controller

import br.com.estapar.parking.domain.exception.GarageFullException
import br.com.estapar.parking.domain.exception.GarageNotConfiguredException
import br.com.estapar.parking.domain.exception.InvalidParkingTransitionException
import br.com.estapar.parking.domain.exception.InvalidWebhookEventException
import br.com.estapar.parking.domain.exception.ParkingSectorNotFoundException
import br.com.estapar.parking.domain.exception.ParkingSessionNotFoundException
import br.com.estapar.parking.domain.exception.ParkingSpotNotFoundException
import br.com.estapar.parking.domain.exception.ParkingSpotOccupiedException
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import java.time.Clock
import java.time.Instant

@RestControllerAdvice
class ApiExceptionHandler(
    private val clock: Clock,
) {

    @ExceptionHandler(
        ParkingSessionNotFoundException::class,
        ParkingSpotNotFoundException::class,
        ParkingSectorNotFoundException::class,
    )
    fun handleNotFound(exception: RuntimeException, request: HttpServletRequest) =
        response(HttpStatus.NOT_FOUND, ApiErrorCode.RESOURCE_NOT_FOUND, exception.message, request)

    @ExceptionHandler(
        GarageFullException::class,
        ParkingSpotOccupiedException::class,
        InvalidParkingTransitionException::class,
    )
    fun handleConflict(exception: RuntimeException, request: HttpServletRequest) =
        response(HttpStatus.CONFLICT, ApiErrorCode.CONFLICT, exception.message, request)

    @ExceptionHandler(GarageNotConfiguredException::class)
    fun handleUnavailable(exception: GarageNotConfiguredException, request: HttpServletRequest) =
        response(HttpStatus.SERVICE_UNAVAILABLE, ApiErrorCode.SERVICE_UNAVAILABLE, exception.message, request)

    @ExceptionHandler(InvalidWebhookEventException::class)
    fun handleInvalidRequest(exception: InvalidWebhookEventException, request: HttpServletRequest) =
        response(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, exception.message, request)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleBeanValidation(exception: MethodArgumentNotValidException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val message = exception.bindingResult.fieldErrors
            .joinToString("; ") { "${it.field}: ${it.defaultMessage ?: "invalid value"}" }
        return response(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, message, request)
    }

    @ExceptionHandler(
        HandlerMethodValidationException::class,
        ConstraintViolationException::class,
    )
    fun handleConstraintValidation(exception: Exception, request: HttpServletRequest) =
        response(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, "Request validation failed", request)

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableMessage(exception: HttpMessageNotReadableException, request: HttpServletRequest) =
        response(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, "Malformed JSON request", request)

    @ExceptionHandler(
        MissingServletRequestParameterException::class,
        MethodArgumentTypeMismatchException::class,
    )
    fun handleRequestParameter(exception: Exception, request: HttpServletRequest) =
        response(HttpStatus.BAD_REQUEST, ApiErrorCode.INVALID_REQUEST, exception.message, request)

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(exception: Exception, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        logger.error("Unexpected error while processing {}", request.requestURI, exception)
        return response(HttpStatus.INTERNAL_SERVER_ERROR, ApiErrorCode.INTERNAL_ERROR, "Unexpected internal error", request)
    }

    private fun response(
        status: HttpStatus,
        code: ApiErrorCode,
        message: String?,
        request: HttpServletRequest,
    ): ResponseEntity<ErrorResponse> = ResponseEntity.status(status).body(
        ErrorResponse(
            timestamp = Instant.now(clock),
            status = status.value(),
            error = status.reasonPhrase,
            code = code,
            message = message ?: status.reasonPhrase,
            path = request.requestURI,
        ),
    )

    companion object {
        private val logger = LoggerFactory.getLogger(ApiExceptionHandler::class.java)
    }
}
