package br.com.estapar.parking.exception

class ParkingSpotNotFoundException(latitude: Double, longitude: Double) :
    RuntimeException(ErrorMessages.parkingSpotNotFound(latitude, longitude))
