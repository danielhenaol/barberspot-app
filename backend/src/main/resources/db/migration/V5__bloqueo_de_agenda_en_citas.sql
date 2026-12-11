-- V5: una cita ocupa la agenda en bloques completos.
--
-- Regla del negocio: la agenda avanza de a "intervalo" (30 minutos). Un servicio de 45 minutos
-- (corte con barba) se bloquea hasta completar el siguiente intervalo: si empieza a las 10:00,
-- ocupa hasta las 11:00 y la siguiente cita posible es a las 11:00. Los 15 minutos sobrantes no se venden.
--
-- Por eso cada cita guarda dos cosas distintas:
--   duracion_min       = lo que dura el servicio de verdad (foto al reservar), por ejemplo 45
--   minutos_bloqueados = lo que ocupa en la agenda, por ejemplo 60
-- A partir de esta migracion, "fin" es el fin del tiempo BLOQUEADO (no del servicio) y es el que usa
-- la restriccion anti-traslape de V3.

ALTER TABLE citas ADD COLUMN minutos_bloqueados integer;

-- Citas que ya existieran: se conserva exactamente lo que ocupaban (no cambia su comportamiento).
-- La columna acaba de crearse, asi que todas sus filas estan vacias: el WHERE las cubre a todas.
UPDATE citas SET minutos_bloqueados = duracion_min WHERE minutos_bloqueados IS NULL;

ALTER TABLE citas ALTER COLUMN minutos_bloqueados SET NOT NULL;

ALTER TABLE citas DROP CONSTRAINT citas_fin_coincide_con_duracion;
ALTER TABLE citas ADD CONSTRAINT citas_bloqueo_cubre_duracion CHECK (minutos_bloqueados >= duracion_min);
ALTER TABLE citas ADD CONSTRAINT citas_fin_coincide_con_bloqueo
    CHECK (fin = inicio + minutos_bloqueados * INTERVAL '1 minute');

INSERT INTO parametros (clave, valor, descripcion) VALUES
    ('minutos_intervalo_agenda', '30',
     'Cada cuantos minutos puede empezar una cita; un servicio ocupa intervalos completos de agenda');
