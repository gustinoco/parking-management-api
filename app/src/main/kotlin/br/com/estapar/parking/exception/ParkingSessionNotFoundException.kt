package br.com.estapar.parking.exception

class ParkingSessionNotFoundException(licensePlate: String) :
    RuntimeException(ErrorMessages.parkingSessionNotFound(licensePlate))
