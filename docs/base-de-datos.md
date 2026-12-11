# Base de datos

Postgres en [Neon](https://neon.com) (plan gratuito). El esquema se crea y evoluciona **solo con migraciones de Flyway**
(`backend/src/main/resources/db/migration`). Nadie toca la base a mano.

## Diagrama

```mermaid
erDiagram
    USUARIOS ||--o| BARBEROS : "es"
    USUARIOS ||--o{ CITAS : "reserva (cliente)"
    BARBEROS ||--o{ CITAS : "atiende"
    BARBEROS ||--o{ HORARIOS_BARBERO : "trabaja en"
    BARBEROS ||--o{ BLOQUEOS_BARBERO : "no atiende en"
    SERVICIOS ||--o{ CITAS : "se presta en"

    USUARIOS {
        uuid id PK
        text correo UK
        text clave_hash
        text rol "CLIENTE, BARBERO o ADMINISTRADOR"
        timestamptz acepto_habeas_data_en
    }
    BARBEROS {
        uuid usuario_id PK
        text descripcion
        boolean activo
    }
    SERVICIOS {
        uuid id PK
        text nombre UK
        int duracion_min
        int precio_cop
    }
    HORARIOS_BARBERO {
        uuid id PK
        smallint dia_semana "1 lunes ... 7 domingo"
        time hora_inicio
        time hora_fin
    }
    BLOQUEOS_BARBERO {
        uuid id PK
        timestamptz inicio
        timestamptz fin
    }
    CITAS {
        uuid id PK
        timestamptz inicio
        timestamptz fin
        text estado "AGENDADA, FINALIZADA, CANCELADA o NO_ASISTIO"
        int precio_cop "foto del precio al reservar"
        int duracion_min "lo que dura el servicio (foto al reservar)"
        int minutos_bloqueados "lo que ocupa en la agenda"
    }
    PARAMETROS {
        text clave PK
        text valor
    }
```

## Reglas que garantiza la propia base de datos

| Regla | Cómo |
|---|---|
| Un barbero nunca tiene dos citas a la vez | `EXCLUDE USING gist` sobre `(barbero_id, tstzrange(inicio, fin))`, ignorando las canceladas. Funciona aunque dos personas reserven en el mismo milisegundo. |
| Una cita que termina a las 10:30 no choca con otra que empieza a las 10:30 | El rango es `[inicio, fin)` (el fin no cuenta). |
| Un servicio ocupa la agenda en bloques completos: corte con barba (45 min) a las 10:00 bloquea hasta las 11:00 | `duracion_min` (real) y `minutos_bloqueados` (60); `fin` marca el fin del tiempo bloqueado. El intervalo es el parámetro `minutos_intervalo_agenda` (30). |
| El precio cobrado no cambia si luego se cambia el precio del servicio | `citas.precio_cop` es una foto del precio al reservar. |
| Un cliente no existe sin aceptar el tratamiento de datos (Ley 1581) | `CHECK` en `usuarios`. |
| Dos bloques del horario de un barbero no se traslapan | `EXCLUDE USING gist` en `horarios_barbero`. |
| Todas las fechas son instantes exactos | `timestamptz`; la zona `America/Bogota` solo se aplica al mostrar. |

## Seguridad

- La aplicación **no** entra como dueña de la base: usa el rol `barberspot_app`, que solo puede leer y escribir datos
  (sin cambiar estructura y sin borrar citas).
- **Seguridad por filas (RLS)** activada en todas las tablas: solo ese rol tiene política de acceso.
- La clave del rol vive únicamente en las variables de entorno del despliegue, nunca en el repositorio.
- Dos conexiones distintas a Neon: la **agrupada (`-pooler`)** para la aplicación y la **directa** para las migraciones.

## Reglas para escribir migraciones

1. Una migración ya aplicada **nunca se edita**: el cambio va en una nueva (`V5__...`, `V6__...`).
2. No escribir el signo de dólar seguido de llave en ningún SQL (ni en comentarios): Flyway lo toma como *placeholder*.
3. Toda tabla nueva lleva sus `GRANT` para `barberspot_app` y su política RLS. Hay una prueba que falla si se olvida.

## Datos de demostración

Con el perfil de Spring `demo` (`SPRING_PROFILES_ACTIVE=demo`) se carga además `db/demo/R__datos_demo.sql`:
administrador, 2 barberos, 2 clientes, 4 servicios, horarios e historial de citas. La clave de todas las cuentas demo
es pública y aparecerá en el README. Una instalación real no activa ese perfil.
