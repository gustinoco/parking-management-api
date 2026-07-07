package br.com.estapar.parking.exception

class ParkingSpotOccupiedException(spotId: Long) :
    RuntimeException("Parking spot $spotId is already occupied")
