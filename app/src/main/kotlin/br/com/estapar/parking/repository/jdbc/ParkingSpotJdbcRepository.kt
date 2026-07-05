package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.repository.entity.ParkingSpotEntity
import org.springframework.data.repository.CrudRepository

interface ParkingSpotJdbcRepository : CrudRepository<ParkingSpotEntity, Long>
