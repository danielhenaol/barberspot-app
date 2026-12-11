package com.barberspot.infraestructura.persistencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.barberspot.pruebas.BaseConPostgres;

class MigracionesTest extends BaseConPostgres {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void todasLasMigracionesSeAplicaronSinErrores() throws SQLException {
        try (Connection conexion = conexionComoAdministrador();
             Statement consulta = conexion.createStatement();
             ResultSet filas = consulta.executeQuery(
                     "SELECT count(*) FILTER (WHERE NOT success), count(*) FROM flyway_schema_history")) {
            filas.next();
            assertThat(filas.getInt(1)).as("migraciones fallidas").isZero();
            assertThat(filas.getInt(2)).as("migraciones aplicadas (V1..V5 y los datos demo)").isGreaterThanOrEqualTo(6);
        }
    }

    @Test
    void todasLasTablasTienenSeguridadPorFilasActivada() throws SQLException {
        List<String> sinProteccion = new ArrayList<>();
        try (Connection conexion = conexionComoAdministrador();
             Statement consulta = conexion.createStatement();
             ResultSet filas = consulta.executeQuery(
                     "SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                             + "WHERE n.nspname = 'public' AND c.relkind = 'r' "
                             + "AND c.relname <> 'flyway_schema_history' AND NOT c.relrowsecurity")) {
            while (filas.next()) {
                sinProteccion.add(filas.getString(1));
            }
        }
        assertThat(sinProteccion).as("tablas sin seguridad por filas").isEmpty();
    }

    @Test
    void elRolDeLaAplicacionPuedeLeerTodasLasTablas() throws SQLException {
        List<String> tablas = new ArrayList<>();
        try (Connection conexion = conexionComoAdministrador();
             Statement consulta = conexion.createStatement();
             ResultSet filas = consulta.executeQuery(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' "
                             + "AND table_type = 'BASE TABLE' AND table_name <> 'flyway_schema_history'")) {
            while (filas.next()) {
                tablas.add(filas.getString(1));
            }
        }
        assertThat(tablas).as("tablas del negocio").isNotEmpty();
        // Si una migracion futura crea una tabla y olvida el GRANT, esta prueba la delata.
        try (Connection conexion = conexionComoAplicacion(); Statement consulta = conexion.createStatement()) {
            for (String tabla : tablas) {
                consulta.executeQuery("SELECT 1 FROM " + tabla + " LIMIT 1").close();
            }
        }
    }

    @Test
    void elRolDeLaAplicacionNoPuedeCambiarLaEstructura() throws SQLException {
        try (Connection conexion = conexionComoAplicacion(); Statement consulta = conexion.createStatement()) {
            SQLException borrarTabla = assertThrows(SQLException.class, () -> consulta.execute("DROP TABLE citas"));
            assertThat(borrarTabla.getSQLState()).as("DROP TABLE").isEqualTo("42501");

            SQLException crearTabla = assertThrows(SQLException.class,
                    () -> consulta.execute("CREATE TABLE intruso (id integer)"));
            assertThat(crearTabla.getSQLState()).as("CREATE TABLE").isEqualTo("42501");
        }
    }

    @Test
    void elRolDeLaAplicacionNoPuedeBorrarCitas() throws SQLException {
        try (Connection conexion = conexionComoAplicacion(); Statement consulta = conexion.createStatement()) {
            SQLException error = assertThrows(SQLException.class, () -> consulta.execute("DELETE FROM citas"));
            assertThat(error.getSQLState()).isEqualTo("42501");
        }
    }

    @Test
    void losDatosDemoSeCargaron() {
        assertThat(contar("SELECT count(*) FROM usuarios WHERE rol = 'ADMINISTRADOR'")).isGreaterThanOrEqualTo(1);
        assertThat(contar("SELECT count(*) FROM usuarios WHERE rol = 'BARBERO'")).isGreaterThanOrEqualTo(2);
        assertThat(contar("SELECT count(*) FROM usuarios WHERE rol = 'CLIENTE'")).isGreaterThanOrEqualTo(2);
        assertThat(contar("SELECT count(*) FROM servicios")).isGreaterThanOrEqualTo(4);
        assertThat(contar("SELECT count(*) FROM citas WHERE estado = 'FINALIZADA'")).isGreaterThanOrEqualTo(10);
        // La agenda se bloquea en intervalos completos de 30 minutos (45 -> 60).
        assertThat(contar("SELECT count(*) FROM citas WHERE minutos_bloqueados % 30 <> 0")).isZero();
        assertThat(contar("SELECT count(*) FROM citas WHERE minutos_bloqueados > duracion_min")).isGreaterThanOrEqualTo(1);
    }

    private int contar(String sql) {
        Integer total = jdbc.queryForObject(sql, Integer.class);
        return total == null ? 0 : total;
    }
}
