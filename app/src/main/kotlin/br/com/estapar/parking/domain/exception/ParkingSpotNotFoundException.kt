package br.com.estapar.parking.domain.exception

class ParkingSpotNotFoundException(latitude: Double, longitude: Double) :
    RuntimeException("Parking spot not found at coordinates $latitude, $longitude")
