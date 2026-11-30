# ms-agenda

Microservicio de **Agenda** de EventoITCH. Guarda **dónde y cuándo** se realiza cada evento y evita que dos reservas ocupen el mismo espacio a la misma hora.

Un evento puede tener varias programaciones (distintos espacios o fechas). Cada una es un registro de agenda.

| Dato | Valor |
|---|---|
| Puerto | `8084` |
| `spring.application.name` | `ms-agenda` |
| Ruta base | `/api/agenda` |
| Base de datos | `agendaITCH` (MySQL, MariaDB o TiDB) |
| Stack | Java 17, Spring Boot 4.1.1, Spring Cloud 2025.1.3, JPA, OpenFeign, Eureka |

## Cómo se relaciona con los otros servicios

- **Consume Espacios** (`GET /api/espacios/{id}`) al reservar o cambiar de espacio. El espacio debe existir, estar activo y permitir reservas (`permiteReservas`). Si Espacios no envía ese campo, se exige que `estado` sea `DISPONIBLE` cuando viene. Si Espacios falla, responde `503`. Guarda la respuesta en caché 30 segundos.
- **Lo consume [ms-eventos](https://github.com/eventoitch/eventoitch-ms-eventos)** para reservar, consultar, reprogramar y liberar.
- Reenvía el header `Authorization` en las llamadas salientes, con 3 segundos de tiempo límite.
- No consulta a Eventos: **no verifica que `eventoId` exista**. Guarda una copia del título y del nombre del espacio para poder buscar por texto.

Normalmente, las reservas se crean y cambian **a través de ms-eventos**. Si llamas a Agenda directamente, el estado del evento no se actualiza ni se notifica a nadie.

## Autenticación

Todos los endpoints de `/api/agenda` requieren un **access token** de ms-autenticacion:

```
Authorization: Bearer <access_token>
```

- Firma HS256 con `JWT_SECRET`, **igual en todos los servicios** y de al menos 32 bytes.
- El claim `tipo` debe ser `ACCESS`. Los tokens `REFRESH` y `SERVICIO` se rechazan.
- El claim `rol` se carga como `ROLE_<rol>`, pero **hoy ningún endpoint restringe por rol**.

## Modelo

| Campo | Tipo | Notas |
|---|---|---|
| `idAgenda` | Long | Lo genera la BD |
| `eventoId` | Long | ID del evento |
| `tituloEvento` | String | Copia del título |
| `espacioId` | Long | ID del espacio |
| `nombreEspacio` | String | Copia del nombre. No se actualiza si el espacio cambia de nombre |
| `fechaInicio`, `fechaFin` | Date | Primer y último día |
| `horaInicio`, `horaFin` | Time | Horario que se repite **cada día** del rango |
| `estadoDisponibilidad` | Enum | `OCUPADO`, o `DISPONIBLE` si se liberó |
| `estatus` | Integer | `1` activa, `0` liberada (borrado lógico) |

### Regla de traslape

Dos reservas activas chocan si son del **mismo espacio**, sus **fechas se cruzan** y sus **horas también**. El resultado es `409`.

Esto también se cumple con peticiones simultáneas: antes de revisar el traslape se bloquea la fila del espacio en la tabla `bloqueo_espacio`, dentro de una transacción `READ_COMMITTED`. En TiDB requiere el modo de transacción pesimista (el predeterminado).

Si se pide de nuevo una reserva dada de baja con el mismo evento, espacio, fechas y horas, se **reactiva** y conserva su `idAgenda`.

Los horarios consecutivos no chocan: una reserva de 09:00 a 11:00 permite otra de 11:00 a 13:00.

## Endpoints

| Método | Ruta | Qué hace | Éxito |
|---|---|---|---|
| POST | `/api/agenda/reservar` | Reserva un espacio | `201` |
| GET | `/api/agenda/{idAgenda}` | Consulta una reserva activa | `200` |
| GET | `/api/agenda/evento/{eventoId}` | Reservas activas de un evento | `200` |
| GET | `/api/agenda/buscar` | Lista las reservas activas, con filtros | `200` |
| GET | `/api/agenda/espacio/{espacioId}/ocupacion` | Horarios ocupados por día | `200` |
| GET | `/api/agenda/disponibilidad` | Indica si un horario está libre | `200` |
| PUT | `/api/agenda/{idAgenda}` | Cambia el espacio, las fechas o las horas | `200` |
| PUT | `/api/agenda/evento/{eventoId}/titulo` | Actualiza la copia del título | `204` |
| DELETE | `/api/agenda/{idAgenda}` | Libera una reserva | `204` |
| DELETE | `/api/agenda/evento/{eventoId}` | Libera todas las reservas de un evento | `204` |

Las fechas usan el formato `AAAA-MM-DD`, y las horas `HH:mm` o `HH:mm:ss`.

### POST `/api/agenda/reservar`

```json
{
  "eventoId": 5,
  "tituloEvento": "Congreso de Sistemas",
  "espacioId": 1,
  "fechaInicio": "2026-12-10",
  "fechaFin": "2026-12-12",
  "horaInicio": "09:00",
  "horaFin": "13:00"
}
```

Son opcionales `tituloEvento` y `fechaFin` (sin ella, dura un día). `fechaFin` no puede ser anterior a `fechaInicio`, y `horaFin` debe ser posterior a `horaInicio`. **Agenda no rechaza fechas pasadas.**

Respuesta `201` (la misma forma se usa en las consultas y actualizaciones):

```json
{
  "idAgenda": 8,
  "eventoId": 5,
  "tituloEvento": "Congreso de Sistemas",
  "espacioId": 1,
  "nombreEspacio": "Auditorio",
  "fechaInicio": "2026-12-10",
  "fechaFin": "2026-12-12",
  "horaInicio": "09:00:00",
  "horaFin": "13:00:00",
  "estadoDisponibilidad": "OCUPADO",
  "estatus": 1
}
```

### GET `/api/agenda/{idAgenda}`

Responde `404` si la reserva no existe o ya fue liberada.

### GET `/api/agenda/evento/{eventoId}`

Devuelve una lista ordenada por fecha y hora de inicio. Si el evento no tiene reservas activas, devuelve `[]`.

### GET `/api/agenda/buscar`

Todos los filtros son opcionales y se combinan con AND. El resultado se ordena por fecha y hora de inicio.

| Parámetro | Filtro |
|---|---|
| `eventoId` | ID del evento |
| `evento` | Parte del título |
| `espacioId` | ID del espacio |
| `espacio` | Parte del nombre del espacio |
| `fecha` | Reservas cuyo rango incluye ese día |
| `fechaDesde`, `fechaHasta` | Reservas que se cruzan con el rango (extremos incluidos) |
| `hora` | Reservas en curso a esa hora del día (`horaInicio <= hora < horaFin`) |
| `horaDesde`, `horaHasta` | Reservas que se cruzan con el rango de horas |

```
GET /api/agenda/buscar?espacio=auditorio&fecha=2026-12-10
```

Responde `400` si `fechaHasta` es anterior a `fechaDesde`, o si `horaHasta` no es posterior a `horaDesde`.

### GET `/api/agenda/espacio/{espacioId}/ocupacion`

Sirve para mostrar un calendario de horarios ocupados.

| Parámetro | Valor por defecto | Notas |
|---|---|---|
| `desde` | Hoy, según la zona del servidor | |
| `hasta` | `desde` + 30 días | El rango máximo es de 92 días |
| `excluirAgendaId` | ninguno | Ignora una reserva, útil al reprogramarla |

```
GET /api/agenda/espacio/1/ocupacion?desde=2026-12-01&hasta=2026-12-31
```

Solo aparecen los días con reservas; **los demás están libres**. Respuesta de ejemplo:

```json
{
  "espacioId": 1,
  "nombreEspacio": "Auditorio",
  "desde": "2026-12-01",
  "hasta": "2026-12-31",
  "dias": [
    {
      "fecha": "2026-12-10",
      "franjas": [
        {
          "idAgenda": 8,
          "eventoId": 5,
          "tituloEvento": "Congreso de Sistemas",
          "horaInicio": "09:00:00",
          "horaFin": "13:00:00"
        }
      ]
    }
  ]
}
```

Si no hay reservas, `dias` es `[]` y `nombreEspacio` es `null`. Este endpoint no valida que el espacio exista.

### GET `/api/agenda/disponibilidad`

Son obligatorios `espacioId`, `fechaInicio`, `horaInicio` y `horaFin`. `fechaFin` es opcional.

```
GET /api/agenda/disponibilidad?espacioId=1&fechaInicio=2026-12-10&horaInicio=10:00&horaFin=12:00
```

```json
{ "disponible": false, "conflictos": [ { "idAgenda": 8, "...": "datos completos de la reserva" } ] }
```

Solo revisa el traslape. No consulta si el espacio existe o está en servicio.

### PUT `/api/agenda/{idAgenda}`

Envía solo lo que cambia (`espacioId`, `fechaInicio`, `fechaFin`, `horaInicio`, `horaFin`):

```json
{ "fechaInicio": "2026-12-20", "horaInicio": "10:00", "horaFin": "14:00" }
```

Si no mandas `fechaFin`, **se conserva la duración en días**. Valida rangos y traslape (sin contar la propia reserva), y valida el espacio si cambia.

### PUT `/api/agenda/evento/{eventoId}/titulo`

```json
{ "titulo": "Nuevo título" }
```

Actualiza todas las reservas activas del evento. Responde `204` aunque no haya ninguna.

### DELETE `/api/agenda/{idAgenda}` y `/api/agenda/evento/{eventoId}`

Marcan las reservas como `DISPONIBLE` con `estatus = 0`; no las borran de la BD. Responden `404` si no hay nada activo que liberar.

## Errores

| Código | Causa habitual |
|---|---|
| `400` | Faltan datos o los rangos de fecha u hora son inválidos |
| `401` | Falta el token, es inválido, expiró o no es `ACCESS` |
| `404` | Reserva o espacio inexistente o inactivo, o evento sin reservas al liberar |
| `409` | Traslape de horario o espacio no disponible |
| `503` | Espacios no responde |

Todos los errores usan el formato común: `timestamp`, `status`, `error`, `mensaje`, `ruta` y `detalles`. En los errores de validación del cuerpo, `detalles` lista `campo` y `mensaje`.

`GET /actuator/health` y `GET /actuator/info` no piden token.

## Cómo ejecutarlo

### Requisitos

- JDK 17.
- Un servidor MySQL, MariaDB o TiDB. La base `agendaITCH` se crea sola si el usuario tiene permiso.
- Espacios activo para poder reservar.

### Variables de entorno

| Variable | Valor por defecto | Para qué |
|---|---|---|
| `JWT_SECRET` | **obligatoria** | Secreto compartido (32 bytes o más). Pídelo al equipo |
| `DB_HOST` / `DB_PORT` | `localhost` / `3306` | Base de datos |
| `DB_USER` / `DB_PASSWORD` | `root` / vacío | Credenciales |
| `DB_SSL_MODE` | `PREFERRED` | En TiDB Cloud, `VERIFY_IDENTITY` |
| `ESPACIOS_URL` | `http://localhost:8086` | URL de Espacios. Si está vacía, busca `ms-espacios` en Eureka |
| `EUREKA_ENABLED` | `false` | `true` para registrarse en Eureka |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | Servidor Eureka |
| `MI_IP` | `127.0.0.1` | IP con la que se registra (por ejemplo, la de Tailscale) |

`.env.example` solo es una referencia: Spring Boot **no carga `.env` automáticamente**. Exporta las variables en tu terminal o configúralas en tu IDE. No subas secretos al repositorio.

> **Eureka:** este servicio se registra como `ms-agenda`, el nombre que buscan ms-eventos y ms-qr.

### Arranque

```bash
export JWT_SECRET='<secreto-del-equipo>'
export DB_PASSWORD='<tu-password>'
./mvnw spring-boot:run
```

En Windows se usa `mvnw.cmd`. Este repositorio todavía no tiene `Dockerfile`.

### Pruebas

```bash
./mvnw test
```

### Probar un endpoint

```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:8084/api/agenda/buscar
```

## Despliegue

Ver [DESPLIEGUE.md](DESPLIEGUE.md). Funciona con MySQL, MariaDB o TiDB (por defecto) y con PostgreSQL (`SPRING_PROFILES_ACTIVE=postgres`). Variables de hosting: [.env.produccion.example](.env.produccion.example). El puerto se toma de `PORT`; el SQL se imprime solo con `SHOW_SQL=true`.

## Estructura del código

Dentro de `src/main/java/com/eventoitch/agenda/`:

| Paquete | Contenido |
|---|---|
| `controller` | Endpoints REST |
| `service` | Reglas de negocio (`AgendaServiceImpl`) |
| `repository`, `entity` | Persistencia, filtros y consulta de traslapes |
| `dto`, `mapper` | Datos de entrada y salida |
| `client` | Cliente Feign de Espacios |
| `security` | Validación del JWT |
| `config`, `exception`, `util` | Configuración, errores de seguridad y caché |

## Notas

- `DDL_AUTO` es `update` por defecto y modifica el esquema al arrancar; en producción usa `validate`.
