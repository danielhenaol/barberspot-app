-- V1: extension necesaria, usuarios y barberos.
--
-- Reglas de Flyway para este proyecto:
--   * Una migracion ya aplicada NUNCA se edita: los cambios van en una migracion nueva (V6, V7...).
--   * No se escribe el signo de dolar seguido de llave en ningun SQL: Flyway lo toma como un
--     "placeholder" y la migracion falla (aunque este dentro de un comentario).
--   * Todos los instantes se guardan como timestamptz (UTC en el servidor); la zona America/Bogota
--     solo se usa al mostrar fechas o al calcular "el dia" del negocio.

-- Permite combinar igualdad (barbero) con rangos de tiempo en una restriccion de exclusion (V3).
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE usuarios (
    id                    uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    correo                text        NOT NULL,
    clave_hash            text        NOT NULL,
    nombre                text        NOT NULL,
    telefono              text,
    rol                   text        NOT NULL,
    activo                boolean     NOT NULL DEFAULT true,
    intentos_fallidos     integer     NOT NULL DEFAULT 0,
    bloqueado_hasta       timestamptz,
    acepto_habeas_data_en timestamptz,
    creado_en             timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT usuarios_correo_unico UNIQUE (correo),
    CONSTRAINT usuarios_correo_normalizado CHECK (correo <> '' AND correo = lower(btrim(correo))),
    CONSTRAINT usuarios_rol_valido CHECK (rol IN ('CLIENTE', 'BARBERO', 'ADMINISTRADOR')),
    CONSTRAINT usuarios_intentos_no_negativos CHECK (intentos_fallidos >= 0),
    -- Ley 1581 (habeas data): un cliente no puede existir sin haber aceptado el tratamiento de datos.
    CONSTRAINT usuarios_cliente_acepto_habeas_data CHECK (rol <> 'CLIENTE' OR acepto_habeas_data_en IS NOT NULL)
);

CREATE TABLE barberos (
    usuario_id  uuid    PRIMARY KEY REFERENCES usuarios (id),
    descripcion text,
    activo      boolean NOT NULL DEFAULT true
);
