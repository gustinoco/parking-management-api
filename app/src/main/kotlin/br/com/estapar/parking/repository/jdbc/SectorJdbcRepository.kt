package br.com.estapar.parking.repository.jdbc

import br.com.estapar.parking.repository.entity.SectorEntity
import org.springframework.data.repository.CrudRepository

interface SectorJdbcRepository : CrudRepository<SectorEntity, String>
