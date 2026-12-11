-- Datos de DEMOSTRACION para el portafolio (solo se cargan con el perfil "demo").
-- Es una migracion repetible: se puede volver a ejecutar sin duplicar nada (ON CONFLICT DO NOTHING).
-- Todas las cuentas demo comparten la misma clave de demostracion, que es publica y esta en el README.
-- NO son datos reales: los correos terminan en .demo.

INSERT INTO usuarios (id, correo, clave_hash, nombre, telefono, rol, acepto_habeas_data_en) VALUES
    ('00000000-0000-4000-8000-000000000001', 'admin@barberspot.demo',   '$2b$10$bGII37wWHghpDyIqVMhR5Olae7odXd79GIgENfFU/PQDN2CxIAl2C', 'Administrador Demo', '3000000001', 'ADMINISTRADOR', NULL),
    ('00000000-0000-4000-8000-000000000002', 'carlos@barberspot.demo',  '$2b$10$bGII37wWHghpDyIqVMhR5Olae7odXd79GIgENfFU/PQDN2CxIAl2C', 'Carlos Ramírez',     '3000000002', 'BARBERO',       NULL),
    ('00000000-0000-4000-8000-000000000003', 'andres@barberspot.demo',  '$2b$10$bGII37wWHghpDyIqVMhR5Olae7odXd79GIgENfFU/PQDN2CxIAl2C', 'Andrés Gómez',       '3000000003', 'BARBERO',       NULL),
    ('00000000-0000-4000-8000-000000000004', 'cliente@barberspot.demo', '$2b$10$bGII37wWHghpDyIqVMhR5Olae7odXd79GIgENfFU/PQDN2CxIAl2C', 'Cliente Demo',       '3000000004', 'CLIENTE',       now()),
    ('00000000-0000-4000-8000-000000000005', 'laura@barberspot.demo',   '$2b$10$bGII37wWHghpDyIqVMhR5Olae7odXd79GIgENfFU/PQDN2CxIAl2C', 'Laura Martínez',     '3000000005', 'CLIENTE',       now())
ON CONFLICT DO NOTHING;

INSERT INTO barberos (usuario_id, descripcion) VALUES
    ('00000000-0000-4000-8000-000000000002', 'Especialista en cortes clásicos y fade. 8 años de experiencia.'),
    ('00000000-0000-4000-8000-000000000003', 'Barbas y perfilados. Atiende también cuidado facial.')
ON CONFLICT DO NOTHING;

INSERT INTO servicios (id, nombre, descripcion, duracion_min, precio_cop) VALUES
    ('10000000-0000-4000-8000-000000000001', 'Corte clásico',             'Corte con máquina y tijera, lavado incluido.', 30, 25000),
    ('10000000-0000-4000-8000-000000000002', 'Corte con barba',           'Corte más perfilado y arreglo de barba.',      45, 35000),
    ('10000000-0000-4000-8000-000000000003', 'Arreglo de barba',          'Perfilado y toalla caliente.',                 30, 15000),
    ('10000000-0000-4000-8000-000000000004', 'Corte con limpieza facial', 'Corte completo y limpieza facial profunda.',   60, 55000)
ON CONFLICT DO NOTHING;

-- Lunes a viernes 9:00-13:00 y 14:00-19:00; sábados 8:00-16:00. Ambos barberos.
INSERT INTO horarios_barbero (barbero_id, dia_semana, hora_inicio, hora_fin)
SELECT b.id::uuid, d.dia, h.inicio::time, h.fin::time
FROM (VALUES ('00000000-0000-4000-8000-000000000002'), ('00000000-0000-4000-8000-000000000003')) AS b(id)
CROSS JOIN generate_series(1, 5) AS d(dia)
CROSS JOIN (VALUES ('09:00', '13:00'), ('14:00', '19:00')) AS h(inicio, fin)
ON CONFLICT DO NOTHING;

INSERT INTO horarios_barbero (barbero_id, dia_semana, hora_inicio, hora_fin)
SELECT b.id::uuid, 6, '08:00'::time, '16:00'::time
FROM (VALUES ('00000000-0000-4000-8000-000000000002'), ('00000000-0000-4000-8000-000000000003')) AS b(id)
ON CONFLICT DO NOTHING;

-- Historial de citas de las últimas semanas para que los reportes tengan datos desde el primer día.
-- El precio y la duración se copian del servicio (foto del momento de la reserva).
INSERT INTO citas (id, cliente_id, barbero_id, servicio_id, inicio, fin, estado, precio_cop, duracion_min,
                   minutos_bloqueados, cancelada_en)
SELECT x.id, x.cliente, x.barbero, x.servicio, x.inicio,
       x.inicio + x.bloqueados * INTERVAL '1 minute',
       x.estado, x.precio, x.duracion, x.bloqueados,
       CASE WHEN x.estado = 'CANCELADA' THEN x.inicio - INTERVAL '1 day' END
FROM (
    SELECT v.id::uuid AS id, v.cliente::uuid AS cliente, v.barbero::uuid AS barbero, s.id AS servicio,
           (date_trunc('day', now() AT TIME ZONE 'America/Bogota') - v.dias_atras * INTERVAL '1 day' + v.hora::time)
               AT TIME ZONE 'America/Bogota' AS inicio,
           s.duracion_min AS duracion,
           -- Se bloquea la agenda en intervalos completos de 30 minutos: 45 min -> 60 min.
           ((s.duracion_min + 29) / 30) * 30 AS bloqueados,
           s.precio_cop AS precio, v.estado
    FROM (VALUES
        ('20000000-0000-4000-8000-000000000001', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000001', 21, '10:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000002', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000002', 21, '11:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000003', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000001', 14, '09:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000004', 14, '10:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000002',  7, '15:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000006', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000001',  7, '16:00', 'NO_ASISTIO'),
        ('20000000-0000-4000-8000-000000000007', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000001',  3, '10:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000008', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000002', '10000000-0000-4000-8000-000000000003',  2, '09:30', 'CANCELADA'),
        ('20000000-0000-4000-8000-000000000009', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000001', 20, '14:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000010', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000002', 13, '10:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000011', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000004', 13, '11:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000012', '00000000-0000-4000-8000-000000000005', '00000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000001',  6, '09:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000013', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000003',  5, '16:00', 'FINALIZADA'),
        ('20000000-0000-4000-8000-000000000014', '00000000-0000-4000-8000-000000000004', '00000000-0000-4000-8000-000000000003', '10000000-0000-4000-8000-000000000002',  1, '10:00', 'FINALIZADA')
    ) AS v(id, cliente, barbero, servicio, dias_atras, hora, estado)
    JOIN servicios s ON s.id = v.servicio::uuid
) AS x
ON CONFLICT DO NOTHING;
