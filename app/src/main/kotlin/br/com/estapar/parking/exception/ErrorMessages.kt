package br.com.estapar.parking.exception

object ErrorMessages {
    const val GARAGE_NOT_CONFIGURED = "Garagem não configurada"
    const val GARAGE_FULL = "Garagem sem vagas disponíveis"
    const val REQUEST_VALIDATION_FAILED = "Falha na validação da requisição"
    const val MALFORMED_JSON_REQUEST = "JSON da requisição está malformado"
    const val UNEXPECTED_INTERNAL_ERROR = "Erro interno inesperado"
    const val INVALID_VALUE = "valor inválido"
    const val LICENSE_PLATE_REQUIRED = "placa do veículo é obrigatória"
    const val LICENSE_PLATE_MAX_SIZE = "placa do veículo deve ter no máximo 10 caracteres"
    const val SECTOR_REQUIRED = "setor é obrigatório"
    const val SECTOR_MAX_SIZE = "setor deve ter no máximo 20 caracteres"
    const val DATE_PAST_OR_PRESENT = "data deve ser atual ou passada"
    const val LATITUDE_OUT_OF_RANGE = "latitude deve estar entre -90 e 90"
    const val LONGITUDE_OUT_OF_RANGE = "longitude deve estar entre -180 e 180"
    const val GARAGE_SIMULATOR_EMPTY_RESPONSE = "Simulador da garagem retornou uma resposta vazia"
    const val UNEXPECTED_ERROR_LOG = "Erro inesperado ao processar {}"
    const val PERSISTED_PARKING_SESSION_ID_REQUIRED = "Sessão de estacionamento persistida deve ter identificador"
    const val ONLY_ENTERED_SESSION_CAN_BE_PARKED = "Somente uma sessão de estacionamento iniciada pode ser estacionada"
    const val ONLY_PARKED_SESSION_CAN_BE_EXITED = "Somente uma sessão estacionada pode ser finalizada"
    const val EXIT_TIME_BEFORE_ENTRY_TIME = "Horário de saída não pode ser anterior ao horário de entrada"
    const val BASE_PRICE_NEGATIVE = "Preço base não pode ser negativo"
    const val PRICE_FACTOR_NOT_POSITIVE = "Fator de preço deve ser maior que zero"
    const val GARAGE_CAPACITY_NOT_POSITIVE = "Capacidade da garagem deve ser maior que zero"
    const val ACTIVE_VEHICLES_OUT_OF_CAPACITY = "Quantidade de veículos ativos deve estar dentro da capacidade da garagem"

    fun requiredForEvent(field: String, eventType: String) = "$field é obrigatório para evento $eventType"

    fun parkingSectorNotFound(spotId: Long) = "Setor não encontrado para a vaga $spotId"

    fun parkingSessionNotFound(licensePlate: String) =
        "Sessão ativa de estacionamento não encontrada para a placa $licensePlate"

    fun parkingSpotNotFound(latitude: Double, longitude: Double) =
        "Vaga não encontrada nas coordenadas $latitude, $longitude"

    fun parkingSpotOccupied(spotId: Long) = "Vaga $spotId já está ocupada"

    fun vehicleAlreadyParkedAtSpot(licensePlate: String, spotId: Long?) =
        "Veículo $licensePlate já está estacionado na vaga $spotId"

    fun vehicleCannotExitBeforeParking(licensePlate: String) =
        "Veículo $licensePlate não pode sair antes de estacionar"

    fun missingBasePriceSnapshot(sessionId: Long?) =
        "Preço base não encontrado para a sessão de estacionamento $sessionId"

    fun fieldError(field: String, message: String) = "$field: $message"
}
