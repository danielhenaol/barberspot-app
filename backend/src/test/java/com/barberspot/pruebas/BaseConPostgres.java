package com.barberspot.pruebas;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base de las pruebas con base de datos: levanta un Postgres real y desechable (una sola vez para
 * todas las pruebas), apunta la aplicacion a el y deja que Flyway aplique las migraciones reales.
 * <p>
 * Igual que en produccion: la aplicacion se conecta con el rol de minimos privilegios y las
 * migraciones con el usuario dueno del esquema.
 */
@SpringBootTest
@ActiveProfiles("demo")
@ExtendWith(SoloConDocker.class)
public abstract class BaseConPostgres {

    protected static final String ROL_APLICACION = "barberspot_app";
    protected static final String CLAVE_ROL_APLICACION = "clave-solo-para-pruebas";

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static {
        POSTGRES.withInitScript("pruebas/crear-rol-app.sql");
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        POSTGRES.start();
        registro.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registro.add("spring.datasource.username", () -> ROL_APLICACION);
        registro.add("spring.datasource.password", () -> CLAVE_ROL_APLICACION);
        registro.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registro.add("spring.flyway.user", POSTGRES::getUsername);
        registro.add("spring.flyway.password", POSTGRES::getPassword);
    }

    /** Conexion con el usuario dueno (el de las migraciones): ve todo. */
    protected static Connection conexionComoAdministrador() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    /** Conexion con el rol limitado que usa la aplicacion. */
    protected static Connection conexionComoAplicacion() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), ROL_APLICACION, CLAVE_ROL_APLICACION);
    }
}
