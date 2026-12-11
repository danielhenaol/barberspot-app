package com.barberspot.infraestructura.persistencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.barberspot.pruebas.BaseConPostgres;

/**
 * La regla mas importante del negocio: un barbero nunca atiende dos citas al mismo tiempo.
 * Se prueba contra Postgres de verdad, porque la garantia vive en la base de datos.
 */
class CitasSinTraslapeTest extends BaseConPostgres {

    private static final String TRASLAPE = "23P01";
    private static final String CHEQUEO_VIOLADO = "23514";
    private static final ZoneOffset BOGOTA = ZoneOffset.ofHours(-5);
    private static final OffsetDateTime DIEZ = OffsetDateTime.of(2030, 1, 15, 10, 0, 0, 0, BOGOTA);

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void rechazaUnaCitaQueSeTraslapaConOtraDelMismoBarbero() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(30, 25000);
        insertarCita(barbero, cliente, servicio, DIEZ, 30, "AGENDADA");

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> insertarCita(barbero, cliente, servicio, DIEZ.plusMinutes(15), 30, "AGENDADA"));

        assertThat(codigoSql(error)).isEqualTo(TRASLAPE);
    }

    @Test
    void permiteUnaCitaJustoCuandoTerminaLaAnterior() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(30, 25000);
        insertarCita(barbero, cliente, servicio, DIEZ, 30, "AGENDADA");

        insertarCita(barbero, cliente, servicio, DIEZ.plusMinutes(30), 30, "AGENDADA");

        assertThat(contarCitas(barbero)).isEqualTo(2);
    }

    @Test
    void permiteLaMismaHoraConOtroBarbero() {
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(30, 25000);
        UUID barberoA = crearBarbero();
        UUID barberoB = crearBarbero();

        insertarCita(barberoA, cliente, servicio, DIEZ, 30, "AGENDADA");
        insertarCita(barberoB, cliente, servicio, DIEZ, 30, "AGENDADA");

        assertThat(contarCitas(barberoA)).isEqualTo(1);
        assertThat(contarCitas(barberoB)).isEqualTo(1);
    }

    @Test
    void unaCitaCanceladaLiberaElHorario() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(30, 25000);
        UUID cita = insertarCita(barbero, cliente, servicio, DIEZ, 30, "AGENDADA");

        jdbc.update("UPDATE citas SET estado = 'CANCELADA', cancelada_en = now() WHERE id = ?", cita);
        insertarCita(barbero, cliente, servicio, DIEZ, 30, "AGENDADA");

        assertThat(contarCitas(barbero)).isEqualTo(2);
    }

    @Test
    void lasCitasFinalizadasYLasDeQuienNoAsistioSiOcupanElHorario() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(30, 25000);
        insertarCita(barbero, cliente, servicio, DIEZ, 30, "FINALIZADA");
        insertarCita(barbero, cliente, servicio, DIEZ.plusHours(1), 30, "NO_ASISTIO");

        DataAccessException sobreFinalizada = assertThrows(DataAccessException.class,
                () -> insertarCita(barbero, cliente, servicio, DIEZ, 30, "AGENDADA"));
        DataAccessException sobreNoAsistio = assertThrows(DataAccessException.class,
                () -> insertarCita(barbero, cliente, servicio, DIEZ.plusHours(1), 30, "AGENDADA"));

        assertThat(codigoSql(sobreFinalizada)).isEqualTo(TRASLAPE);
        assertThat(codigoSql(sobreNoAsistio)).isEqualTo(TRASLAPE);
    }

    @Test
    void reprogramarUnaCitaSobreOtraOcupadaTambienSeRechaza() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(30, 25000);
        insertarCita(barbero, cliente, servicio, DIEZ, 30, "AGENDADA");
        UUID otra = insertarCita(barbero, cliente, servicio, DIEZ.plusHours(2), 30, "AGENDADA");

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> jdbc.update("UPDATE citas SET inicio = ?, fin = ? WHERE id = ?",
                        DIEZ.plusMinutes(10), DIEZ.plusMinutes(40), otra));

        assertThat(codigoSql(error)).isEqualTo(TRASLAPE);
    }

    @Test
    void conVariosIntentosSimultaneosSoloUnClienteLograElHorario() throws Exception {
        UUID barbero = crearBarbero();
        UUID servicio = crearServicio(30, 25000);
        int intentos = 8;
        List<UUID> clientes = new ArrayList<>();
        for (int i = 0; i < intentos; i++) {
            clientes.add(crearCliente());
        }

        ExecutorService hilos = Executors.newFixedThreadPool(intentos);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Boolean>> resultados = new ArrayList<>();
        for (UUID cliente : clientes) {
            resultados.add(hilos.submit(() -> {
                salida.await();
                try {
                    insertarCita(barbero, cliente, servicio, DIEZ, 30, "AGENDADA");
                    return true;
                } catch (DataAccessException rechazada) {
                    return false;
                }
            }));
        }
        salida.countDown();

        int exitosos = 0;
        for (Future<Boolean> resultado : resultados) {
            if (resultado.get(60, TimeUnit.SECONDS)) {
                exitosos++;
            }
        }
        hilos.shutdown();

        assertThat(exitosos).as("reservas exitosas del mismo horario").isEqualTo(1);
        assertThat(contarCitas(barbero)).isEqualTo(1);
    }

    @Test
    void rechazaUnaCitaCuyoFinNoCoincideConLaDuracion() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(30, 25000);

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> insertarCitaConFin(barbero, cliente, servicio, DIEZ, DIEZ.plusMinutes(45), 30, 30, "AGENDADA"));

        assertThat(codigoSql(error)).isEqualTo(CHEQUEO_VIOLADO);
    }

    @Test
    void unServicioDe45MinutosBloqueaLaAgendaHastaCompletarLaHora() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID corteConBarba = crearServicio(45, 35000);
        UUID corte = crearServicio(30, 25000);
        // Cita de 10:00: dura 45 minutos pero bloquea hasta las 11:00.
        insertarCitaConBloqueo(barbero, cliente, corteConBarba, DIEZ, 45, 60, "AGENDADA");

        DataAccessException aLasDiezYMedia = assertThrows(DataAccessException.class,
                () -> insertarCita(barbero, cliente, corte, DIEZ.plusMinutes(30), 30, "AGENDADA"));
        DataAccessException aLasDiezYCuarenta = assertThrows(DataAccessException.class,
                () -> insertarCita(barbero, cliente, corte, DIEZ.plusMinutes(45), 30, "AGENDADA"));
        insertarCita(barbero, cliente, corte, DIEZ.plusMinutes(60), 30, "AGENDADA");

        assertThat(codigoSql(aLasDiezYMedia)).isEqualTo(TRASLAPE);
        assertThat(codigoSql(aLasDiezYCuarenta)).isEqualTo(TRASLAPE);
        assertThat(contarCitas(barbero)).isEqualTo(2);
    }

    @Test
    void rechazaUnBloqueoMenorQueLaDuracionDelServicio() {
        UUID barbero = crearBarbero();
        UUID cliente = crearCliente();
        UUID servicio = crearServicio(45, 35000);

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> insertarCitaConBloqueo(barbero, cliente, servicio, DIEZ, 45, 30, "AGENDADA"));

        assertThat(codigoSql(error)).isEqualTo(CHEQUEO_VIOLADO);
    }

    @Test
    void rechazaUnClienteQueNoAceptoElTratamientoDeDatos() {
        DataAccessException error = assertThrows(DataAccessException.class,
                () -> jdbc.update("INSERT INTO usuarios (id, correo, clave_hash, nombre, rol) "
                        + "VALUES (?, ?, 'hash-de-prueba', 'Sin consentimiento', 'CLIENTE')",
                        UUID.randomUUID(), "sin-consentimiento-" + UUID.randomUUID() + "@prueba.test"));

        assertThat(codigoSql(error)).isEqualTo(CHEQUEO_VIOLADO);
    }

    // ---------- ayudas ----------

    private UUID crearBarbero() {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO usuarios (id, correo, clave_hash, nombre, rol) "
                + "VALUES (?, ?, 'hash-de-prueba', 'Barbero de prueba', 'BARBERO')",
                id, "barbero-" + id + "@prueba.test");
        jdbc.update("INSERT INTO barberos (usuario_id) VALUES (?)", id);
        return id;
    }

    private UUID crearCliente() {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO usuarios (id, correo, clave_hash, nombre, rol, acepto_habeas_data_en) "
                + "VALUES (?, ?, 'hash-de-prueba', 'Cliente de prueba', 'CLIENTE', now())",
                id, "cliente-" + id + "@prueba.test");
        return id;
    }

    private UUID crearServicio(int duracionMin, int precioCop) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO servicios (id, nombre, duracion_min, precio_cop) VALUES (?, ?, ?, ?)",
                id, "Servicio de prueba " + id, duracionMin, precioCop);
        return id;
    }

    /** Cita cuyo bloqueo en la agenda es igual a la duracion del servicio. */
    private UUID insertarCita(UUID barbero, UUID cliente, UUID servicio, OffsetDateTime inicio,
                              int duracionMin, String estado) {
        return insertarCitaConBloqueo(barbero, cliente, servicio, inicio, duracionMin, duracionMin, estado);
    }

    /** Cita que dura duracionMin pero bloquea bloqueadosMin en la agenda (por ejemplo 45 y 60). */
    private UUID insertarCitaConBloqueo(UUID barbero, UUID cliente, UUID servicio, OffsetDateTime inicio,
                                        int duracionMin, int bloqueadosMin, String estado) {
        return insertarCitaConFin(barbero, cliente, servicio, inicio, inicio.plusMinutes(bloqueadosMin),
                duracionMin, bloqueadosMin, estado);
    }

    private UUID insertarCitaConFin(UUID barbero, UUID cliente, UUID servicio, OffsetDateTime inicio,
                                    OffsetDateTime fin, int duracionMin, int bloqueadosMin, String estado) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO citas (id, cliente_id, barbero_id, servicio_id, inicio, fin, estado, "
                + "precio_cop, duracion_min, minutos_bloqueados, cancelada_en) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 25000, ?, ?, CASE WHEN ?::text = 'CANCELADA' THEN now() END)",
                id, cliente, barbero, servicio, inicio, fin, estado, duracionMin, bloqueadosMin, estado);
        return id;
    }

    private int contarCitas(UUID barbero) {
        Integer total = jdbc.queryForObject("SELECT count(*) FROM citas WHERE barbero_id = ?", Integer.class, barbero);
        return total == null ? 0 : total;
    }

    /** Codigo SQLSTATE de Postgres que hay detras de la excepcion de Spring. */
    private static String codigoSql(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql) {
                return sql.getSQLState();
            }
        }
        return null;
    }
}
