-- V4: la aplicacion NO se conecta como dueno de la base de datos, sino con un rol de minimos privilegios.
-- Si alguien robara la clave de la aplicacion, no podria borrar tablas ni cambiar la estructura.
--
-- Sobre la clave del rol: aqui NUNCA se escribe. En una base nueva (Neon) este script crea el rol sin
-- permiso de entrar; la persona dueña del proyecto le pone la clave desde el editor SQL de Neon
-- (ALTER ROLE barberspot_app WITH LOGIN PASSWORD '...') y esa clave solo vive en las variables de
-- entorno del despliegue. En las pruebas el rol ya existe con una clave de pruebas.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'barberspot_app') THEN
        CREATE ROLE barberspot_app NOLOGIN;
    END IF;
END
$$;

GRANT USAGE ON SCHEMA public TO barberspot_app;

GRANT SELECT, INSERT, UPDATE, DELETE ON usuarios, barberos, servicios, horarios_barbero, bloqueos_barbero TO barberspot_app;
-- Las citas nunca se borran (solo cambian de estado): el rol de la aplicacion no tiene DELETE.
GRANT SELECT, INSERT, UPDATE ON citas TO barberspot_app;
GRANT SELECT, INSERT, UPDATE ON parametros TO barberspot_app;

-- Seguridad por filas (RLS): activada en todas las tablas. Solo el rol de la aplicacion tiene una
-- politica; cualquier otro rol (por ejemplo una conexion a la base por otra via) no ve ni una fila.
-- El dueno de las tablas (el usuario de las migraciones) no se ve afectado.
-- IMPORTANTE: toda tabla nueva debe terminar con sus GRANT y su politica, como estas.
ALTER TABLE usuarios         ENABLE ROW LEVEL SECURITY;
ALTER TABLE barberos         ENABLE ROW LEVEL SECURITY;
ALTER TABLE servicios        ENABLE ROW LEVEL SECURITY;
ALTER TABLE horarios_barbero ENABLE ROW LEVEL SECURITY;
ALTER TABLE bloqueos_barbero ENABLE ROW LEVEL SECURITY;
ALTER TABLE parametros       ENABLE ROW LEVEL SECURITY;
ALTER TABLE citas            ENABLE ROW LEVEL SECURITY;

CREATE POLICY acceso_aplicacion ON usuarios         FOR ALL TO barberspot_app USING (true) WITH CHECK (true);
CREATE POLICY acceso_aplicacion ON barberos         FOR ALL TO barberspot_app USING (true) WITH CHECK (true);
CREATE POLICY acceso_aplicacion ON servicios        FOR ALL TO barberspot_app USING (true) WITH CHECK (true);
CREATE POLICY acceso_aplicacion ON horarios_barbero FOR ALL TO barberspot_app USING (true) WITH CHECK (true);
CREATE POLICY acceso_aplicacion ON bloqueos_barbero FOR ALL TO barberspot_app USING (true) WITH CHECK (true);
CREATE POLICY acceso_aplicacion ON parametros       FOR ALL TO barberspot_app USING (true) WITH CHECK (true);
CREATE POLICY acceso_aplicacion ON citas            FOR ALL TO barberspot_app USING (true) WITH CHECK (true);
