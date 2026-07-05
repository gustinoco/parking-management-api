package br.com.estapar.parking.domain.exception

class ParkingSpotOccupiedException(spotId: Long) :
    RuntimeException("Parking spot $spotId is already occupied")
