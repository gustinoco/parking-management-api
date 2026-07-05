package br.com.estapar.parking.repository

import br.com.estapar.parking.domain.insight.ParkingEventInsight

interface ParkingEventInsightRepository {
    fun save(insight: ParkingEventInsight)
}
