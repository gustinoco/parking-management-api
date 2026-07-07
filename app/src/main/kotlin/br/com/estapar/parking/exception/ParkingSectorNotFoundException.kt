package br.com.estapar.parking.exception

class ParkingSectorNotFoundException(spotId: Long) :
    RuntimeException(ErrorMessages.parkingSectorNotFound(spotId))
