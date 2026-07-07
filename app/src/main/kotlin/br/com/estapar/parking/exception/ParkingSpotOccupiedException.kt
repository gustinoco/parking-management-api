package br.com.estapar.parking.exception

class ParkingSpotOccupiedException(spotId: Long) :
    RuntimeException(ErrorMessages.parkingSpotOccupied(spotId))
