package com.barberspot.infraestructura.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

class ConfiguracionRelojTest {

    @Test
    void elRelojUsaLaZonaHorariaDeBogota() {
        final Clock reloj = new ConfiguracionReloj().reloj();

        assertEquals(ZoneId.of("America/Bogota"), reloj.getZone());
    }
}
