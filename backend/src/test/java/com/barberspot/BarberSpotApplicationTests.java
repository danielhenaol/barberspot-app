package com.barberspot;

import org.junit.jupiter.api.Test;

import com.barberspot.pruebas.BaseConPostgres;

class BarberSpotApplicationTests extends BaseConPostgres {

    @Test
    void elContextoDeSpringArrancaConLaBaseDeDatos() {
        // Si la aplicacion no logra arrancar (o Flyway falla al migrar), esta prueba falla.
    }
}
