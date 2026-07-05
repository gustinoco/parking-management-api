package br.com.estapar.parking.domain.exception

class ParkingSectorNotFoundException(spotId: Long) :
    RuntimeException("Sector not found for parking spot $spotId")
