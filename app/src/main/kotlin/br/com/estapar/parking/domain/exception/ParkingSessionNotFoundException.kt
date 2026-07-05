package br.com.estapar.parking.domain.exception

class ParkingSessionNotFoundException(licensePlate: String) :
    RuntimeException("Active parking session not found for license plate $licensePlate")
