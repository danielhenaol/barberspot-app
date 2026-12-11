-- V2: catalogo de servicios, horario semanal, bloqueos y parametros del negocio.

CREATE TABLE servicios (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    nombre       text        NOT NULL,
    descripcion  text,
    duracion_min integer     NOT NULL,
    precio_cop   integer     NOT NULL,
    activo       boolean     NOT NULL DEFAULT true,
    creado_en    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT servicios_nombre_unico UNIQUE (nombre),
    CONSTRAINT servicios_duracion_valida CHECK (duracion_min BETWEEN 5 AND 480),
    CONSTRAINT servicios_precio_valido CHECK (precio_cop >= 0)
);

-- Horario semanal de trabajo de cada barbero. dia_semana: 1 = lunes ... 7 = domingo.
-- Un mismo dia puede tener varios bloques (por ejemplo, manana y tarde con descanso al almuerzo).
CREATE TABLE horarios_barbero (
    id          uuid     PRIMARY KEY DEFAULT gen_random_uuid(),
    barbero_id  uuid     NOT NULL REFERENCES barberos (usuario_id),
    dia_semana  smallint NOT NULL,
    hora_inicio time     NOT NULL,
    hora_fin    time     NOT NULL,
    CONSTRAINT horarios_dia_valido CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT horarios_rango_valido CHECK (hora_fin > hora_inicio),
    -- Dos bloques del mismo barbero y dia no pueden traslaparse.
    CONSTRAINT horarios_sin_traslape EXCLUDE USING gist (
        barbero_id WITH =,
        dia_semana WITH =,
        tsrange(DATE '2000-01-01' + hora_inicio, DATE '2000-01-01' + hora_fin, '[)') WITH &&
    )
);

-- Horas en las que un barbero NO atiende (vacaciones, cita medica, etc.).
CREATE TABLE bloqueos_barbero (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    barbero_id uuid        NOT NULL REFERENCES barberos (usuario_id),
    inicio     timestamptz NOT NULL,
    fin        timestamptz NOT NULL,
    motivo     text,
    creado_en  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT bloqueos_rango_valido CHECK (fin > inicio)
);
CREATE INDEX bloqueos_barbero_por_barbero ON bloqueos_barbero (barbero_id, inicio);

-- Valores que el administrador del negocio puede ajustar sin tocar el codigo.
CREATE TABLE parametros (
    clave          text        PRIMARY KEY,
    valor          text        NOT NULL,
    descripcion    text        NOT NULL,
    actualizado_en timestamptz NOT NULL DEFAULT now()
);

INSERT INTO parametros (clave, valor, descripcion) VALUES
    ('horas_limite_cancelacion', '2',  'Horas minimas de anticipacion para cancelar o reprogramar una cita'),
    ('dias_maximos_reserva',     '30', 'Dias hacia adelante en los que un cliente puede reservar');
