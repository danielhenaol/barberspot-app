-- V3: citas. Aqui vive la regla mas importante del sistema: un barbero nunca atiende dos citas a la vez.
--
-- precio_cop y duracion_min son una FOTO del servicio al momento de reservar: si el administrador
-- cambia el precio mas adelante, los ingresos de las citas ya hechas no se alteran.

CREATE TABLE citas (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    cliente_id    uuid        NOT NULL REFERENCES usuarios (id),
    barbero_id    uuid        NOT NULL REFERENCES barberos (usuario_id),
    servicio_id   uuid        NOT NULL REFERENCES servicios (id),
    inicio        timestamptz NOT NULL,
    fin           timestamptz NOT NULL,
    estado        text        NOT NULL DEFAULT 'AGENDADA',
    precio_cop    integer     NOT NULL,
    duracion_min  integer     NOT NULL,
    cancelada_en  timestamptz,
    creado_en     timestamptz NOT NULL DEFAULT now(),
    actualizado_en timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT citas_estado_valido CHECK (estado IN ('AGENDADA', 'FINALIZADA', 'CANCELADA', 'NO_ASISTIO')),
    CONSTRAINT citas_rango_valido CHECK (fin > inicio),
    CONSTRAINT citas_duracion_valida CHECK (duracion_min > 0),
    CONSTRAINT citas_fin_coincide_con_duracion CHECK (fin = inicio + duracion_min * INTERVAL '1 minute'),
    CONSTRAINT citas_precio_valido CHECK (precio_cop >= 0),
    CONSTRAINT citas_cancelada_con_fecha CHECK (estado <> 'CANCELADA' OR cancelada_en IS NOT NULL),

    -- NO SE PUEDE DOBLE-AGENDAR: la propia base de datos rechaza dos citas del mismo barbero cuyos
    -- rangos se traslapen. Solo las canceladas liberan el horario. El rango es [inicio, fin): una
    -- cita que termina a las 10:30 NO choca con otra que empieza a las 10:30.
    -- Se hace aqui (y no solo en el codigo) para que dos clientes reservando al mismo tiempo
    -- no puedan colarse: Postgres serializa el choque.
    CONSTRAINT citas_sin_traslape EXCLUDE USING gist (
        barbero_id WITH =,
        tstzrange(inicio, fin, '[)') WITH &&
    ) WHERE (estado <> 'CANCELADA')
);

CREATE INDEX citas_por_cliente ON citas (cliente_id, inicio);
-- Reportes: ingresos y servicio mas pedido solo miran las finalizadas.
CREATE INDEX citas_finalizadas_por_fecha ON citas (inicio) WHERE estado = 'FINALIZADA';
