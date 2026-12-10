package com.barberspot.infraestructura.configuracion;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Define en UN solo lugar la zona horaria del negocio. Los casos de uso piden
 * un {@link Clock} en vez de llamar a LocalDateTime.now(), asi las reglas de
 * fechas se pueden probar con una hora fija.
 */
@Configuration
public class ConfiguracionReloj {

    public static final ZoneId ZONA_NEGOCIO = ZoneId.of("America/Bogota");

    @Bean
    public Clock reloj() {
        return Clock.system(ZONA_NEGOCIO);
    }
}
