package br.com.estapar.parking.exception

class ParkingSectorNotFoundException(spotId: Long) :
    RuntimeException("Sector not found for parking spot $spotId")
