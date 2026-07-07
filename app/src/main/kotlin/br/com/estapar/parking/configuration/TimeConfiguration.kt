package br.com.estapar.parking.configuration

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import java.time.Clock
import java.time.ZoneId

@Configuration
@EnableScheduling
class TimeConfiguration {

    @Bean
    fun clock(@Value("\${garage.time-zone}") timeZone: String): Clock =
        Clock.system(ZoneId.of(timeZone))
}
