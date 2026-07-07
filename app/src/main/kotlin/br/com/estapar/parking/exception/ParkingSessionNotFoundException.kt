package br.com.estapar.parking.exception

class ParkingSessionNotFoundException(licensePlate: String) :
    RuntimeException("Active parking session not found for license plate $licensePlate")
