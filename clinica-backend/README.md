# clinica-backend

API REST del **Sistema de Gestión Clínica Interdisciplinaria** del Centro de Neurodesarrollo (TEA/TDAH) de la
Clínica San Juan de Dios. Implementa el contrato y el modelo de datos definidos en
[`../STACK_TECNOLOGICO.md`](../STACK_TECNOLOGICO.md) (secciones 4 y 6) y expone exactamente la misma forma de
datos que `clinica-frontend/src/data/mockData.js`, de modo que el front se conecta reemplazando el hook
`useClinicalRecord` por llamadas HTTP, sin tocar sus componentes.

## Stack

| Componente | Versión | Uso |
| --- | --- | --- |
| Java | 21 (LTS) | Lenguaje de la API. Se compila con `--release 21`; funciona también con un JDK más nuevo (probado con JDK 25). |
| Spring Boot | 3.5.16 | Web MVC, Data JPA (Hibernate 6.6), Validation, Security, Actuator. |
| Spring Security + jjwt | 6.5 / 0.13 | Autenticación sin estado con JWT firmado con HMAC (HS256/HS512 según la longitud de la clave) y autorización por rol. |
| PostgreSQL | 16 | Base de datos (contenedor `postgres:16-alpine`). |
| Flyway | 11 | `V1`–`V4` (esquema, semilla, agenda), `V5__prefijo_tea_tablas.sql` (prefijo `tea_` en todas las tablas propias), `V6__datos_clinica_opcionales.sql` (fecha de nacimiento, sexo y colegiatura opcionales), `V7__subobjetivos.sql` (pasos de cada objetivo). |
| MapStruct + Lombok | 1.6.3 / 1.18.48 | Mapeo entidad → DTO y reducción de código repetitivo. |
| springdoc-openapi | 2.8.17 | Swagger UI en `/swagger-ui.html`. |
| OpenPDF | 3.0.5 | Reporte PDF de la ficha de evolución. |
| JUnit 5, Mockito, Testcontainers | — | Pruebas unitarias y de integración contra PostgreSQL real. |
| Maven | 3.9 | Construcción (incluye *Maven Wrapper*: no hace falta instalar Maven). |

## Requisitos

- **JDK 21 o superior** (`java -version`).
- **Docker Desktop** (para PostgreSQL con Docker Compose y para las pruebas de integración).
- Maven es opcional: el proyecto incluye `mvnw` / `mvnw.cmd`, que descargan Maven 3.9.16 la primera vez.

## Puesta en marcha

1. **Levantar PostgreSQL 16** (crea la base `clinica`, usuario `clinica`, clave `clinica`, publicada en el
   puerto **5433** del host para no chocar con otras instancias de PostgreSQL que usen 5432):

   ```bash
   docker compose up -d db
   ```

   Para usar otro puerto: `LOCAL_DB_PORT=5444 docker compose up -d db` y `DB_PORT=5444`.

2. **Arrancar la API** en `http://localhost:8080`. En **desarrollo** Flyway crea el esquema `tea_clinica` y carga la semilla
   al iniciar, porque se activa con `SPRING_FLYWAY_ENABLED=true` (ya lo hace `docker-compose.yml`; con Maven, defínalo en
   el `.env`; en producción Flyway está apagado). La API **no arranca sin `APP_JWT_SECRET`**: con Maven, ponga en el `.env`
   una clave propia de 64 caracteres (`openssl rand -hex 32`):

   ```bash
   .\mvnw.cmd spring-boot:run
   ```

   En Linux/macOS: `./mvnw spring-boot:run`. Si tienes Maven instalado, `mvn spring-boot:run` también funciona.

3. **Abrir Swagger UI**: <http://localhost:8080/swagger-ui.html>
   (especificación OpenAPI en `/v3/api-docs`, salud en `/actuator/health`).

4. **Autenticarse**: obtener un token y usarlo con el botón **Authorize** de Swagger o en la cabecera
   `Authorization: Bearer <token>`.

   ```bash
   curl -s -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d "{\"usuario\":\"mquispe\",\"clave\":\"clinica2026\"}"
   ```

   ```bash
   curl -s http://localhost:8080/api/v1/pacientes/pac-0231/ciclos?especialidad=TO -H "Authorization: Bearer <token>"
   ```

### Usuarios de prueba (clave para todos: `clinica2026`)

| Usuario | Rol | Profesional | Especialidad |
| --- | --- | --- | --- |
| `mquispe` | TERAPEUTA | Lic. María Fernanda Quispe Rojas (`prof-017`) | TO – Terapia Ocupacional |
| `cmendoza` | TERAPEUTA | Lic. Carla Mendoza Paredes (`prof-021`) | TL – Terapia de Lenguaje |
| `jsalazar` | TERAPEUTA | Lic. Jorge Luis Salazar Peña (`prof-019`) | CO – Terapia Conductual |
| `acastillo` | TERAPEUTA | Ps. Andrea Castillo Ruiz (`prof-033`) | AP – Terapia de Aprendizaje |
| `neuropediatra` | NEUROPEDIATRA | — | Ve todo, solo lectura |
| `sistemas` | ADMIN | — | Ve todo, solo lectura; asigna la terapia de los psicólogos |

Son usuarios de desarrollo (tabla `tea_usuario`, solo modo local). Con la BD de la clínica los usuarios y claves salen de `sch_clinica.tbl_usuario`.

### Todo en contenedores (opcional)

```bash
docker compose --profile full up -d --build
```

Construye la imagen de la API (`Dockerfile` multi-stage con JDK 21) y la levanta junto a la base de datos.

## Pruebas

```bash
.\mvnw.cmd test
```

- `ProgresoServiceTest`: porte 1:1 de `clinica-frontend/src/utils/progress.js` (tasa de éxito, acumulado,
  variación, bandas GAS, cierre de ciclo), con los mismos datos del prototipo.
- `CicloServiceTest`: reglas de negocio con repositorios simulados (máx. 3 objetivos → 409, ciclo cerrado,
  especialidad distinta → 403, aciertos ≤ intentos, cierre automático en la sesión 12 con GAS).
- `ClinicaApiIntegrationTest`: extremo a extremo contra **PostgreSQL 16 real** (Testcontainers): migraciones,
  JWT y todo el contrato con los datos semilla. **Se omite automáticamente si Docker no está disponible.**

## Contrato API (`/api/v1`)

Todas las rutas, salvo `POST /auth/login`, Swagger y `/actuator/health`, requieren `Authorization: Bearer <token>`.

| Método | Ruta | Descripción | Respuesta (forma de mockData.js) |
| --- | --- | --- | --- |
| POST | `/auth/login` | Inicia sesión `{usuario, clave}` | `{token, tipo, expiraEnSegundos, usuario}` |
| GET | `/profesionales/me` | Profesional logueado | `currentProfessional` |
| GET | `/pacientes/{id}` | Datos básicos del paciente | `patient` |
| GET | `/pacientes/{id}/ciclos?especialidad=TO` | Ciclo activo de la especialidad | `cycle` + `objectives` (= `activeObjectives`) |
| GET | `/banco-objetivos?especialidad=TO` | Banco de objetivos | `objectiveBank[TO]` |
| POST | `/banco-objetivos` | Crear objetivo en el banco `{text, specialtyId?, steps?}` | 201 (o 200 si ya existía) |
| POST | `/ciclos/{id}/objetivos` | Activar objetivo `{bankId, baseline?, target?}` | 201 · **409 si ya hay 3** |
| PATCH | `/ciclos/{id}/objetivos/{objetivoId}` | Ajustar `{baseline?, target?}` | objetivo actualizado |
| DELETE | `/ciclos/{id}/objetivos/{objetivoId}` | Retirar objetivo del ciclo | 204 |
| POST | `/ciclos/{id}/objetivos/{objetivoId}/pasos` | Agregar subobjetivo (paso) `{text}` | 201 · 409 si ya existe un paso con ese texto |
| PATCH | `/ciclos/{id}/objetivos/{objetivoId}/pasos/{pasoId}` | Editar el texto de un paso `{text}` | paso actualizado |
| DELETE | `/ciclos/{id}/objetivos/{objetivoId}/pasos/{pasoId}` | Retirar un paso (se conserva en el historial) | 204 |
| GET | `/ciclos/{id}/sesiones` | Historial de sesiones (solo lectura) | `sessionHistory` |
| POST | `/ciclos/{id}/sesiones` | Guardar la sesión en curso | 201 · la sesión queda **inmutable** |
| GET | `/ciclos/{id}/progreso` | % acumulado, última sesión, variación y GAS por objetivo | ver abajo |
| GET | `/pacientes/{id}/vista-360` | Progreso en las demás especialidades | `otherSpecialtiesProgress` |
| GET | `/ciclos/{id}/reporte.pdf` | Reporte PDF de la ficha de evolución | `application/pdf` |

Endpoints adicionales (no estaban en el contrato inicial, pero el prototipo o el modelo los necesitan):

| Método | Ruta | Descripción |
| --- | --- | --- |
| GET | `/especialidades` | Catálogo `SPECIALTIES` (`id, name, short, college, color`). |
| GET | `/ciclos/{id}` · `/ciclos/{id}/sesiones/{numero}` | Consultas puntuales. |
| POST | `/pacientes/{id}/ciclos` | Abrir un nuevo ciclo (409 si ya hay uno abierto en esa especialidad). |
| POST | `/ciclos/{id}/cierre` | Cerrar el ciclo y persistir el resultado GAS (`tea_resultado_gas`). |
| GET / POST | `/pacientes/{id}/notas` | Notas interdisciplinarias (`sharedNotes`). |
| GET / POST | `/pacientes/{id}/informes-junta` | Informes de junta `{date, report, indications}`: los redacta neuropediatría (403 para los demás) y los lee todo el equipo. |
| GET | `/pacientes/{id}/informes-junta/evaluacion?fecha=` | Evaluación del paciente en todas sus terapias a esa fecha (hoy si se omite): último ciclo de cada una, objetivos y sesiones. |
| PUT | `/pacientes/{id}/informes-junta/{informeId}` | Corregir un informe: solo su autor. |

### Cuerpo de `POST /ciclos/{id}/sesiones`

```json
{
  "number": 4,
  "date": "2026-10-15",
  "evaluations": { "obj-1": { "hits": 6, "total": 10 }, "obj-2": { "hits": 4, "total": 6 } },
  "activity": "Trazos con lápiz adaptado…",
  "achievement": "Pinza trípode en 6 de 10 intentos.",
  "observations": "Continuar con el adaptador en casa."
}
```

`number` es opcional (debe coincidir con la sesión en curso), `date` por defecto es hoy y las claves de
`evaluations` deben ser objetivos activos del ciclo. Al guardar la sesión 12 el ciclo se cierra solo.

`stepEvaluations` es opcional: `{ "paso-101": { "hits": 8, "total": 10 } }`, con claves de pasos vigentes
de los objetivos activos. En `GET /ciclos/{id}/sesiones` vuelve como `stepEvaluations[pasoId] =
{ objectiveId, text, hits, total }`, con el texto que tenía el paso al guardar la sesión.

### Subobjetivos (pasos)

Cada objetivo se divide en pasos medibles (ej. "Escribir su nombre" → permanecer sentado, agarrar el lápiz,
escribir). Los pasos que se indican al crear el objetivo se guardan en el banco de la especialidad
(`tea_banco_objetivo.pasos`), visibles para todos sus profesionales, y se copian al activarlo en un ciclo. En el ciclo
el texto del objetivo principal no se edita; los pasos sí (sin límite de cantidad). Migración: `V7__subobjetivos.sql` (tablas `tea_paso_objetivo` y `tea_evaluacion_paso`).

### Respuesta de `GET /ciclos/{id}/progreso`

```json
{
  "cycleId": "cic-2026-TO-0231-03", "specialtyId": "TO", "currentSession": 4, "totalSessions": 12,
  "status": "open", "closing": false,
  "objectives": [{
    "id": "obj-1", "bankId": "to-001", "text": "Agarrar el lápiz con pinza trípode",
    "baseline": 10, "target": 80, "accumulated": 33, "lastScore": 50, "lastDelta": 20, "recordedCount": 3,
    "series": [{ "session": 1, "date": "2026-09-24", "value": 20 }, { "session": 2, "date": "2026-10-01", "value": 30 }, { "session": 3, "date": "2026-10-08", "value": 50 }],
    "gas": { "level": -1, "label": "Menor a lo esperado", "decision": "Mantener con ajustes", "tone": "warning" },
    "gasFinal": null
  }]
}
```

Los nombres siguen a las funciones de `progress.js`: `accumulatedProgress`, `lastScore`, `lastDelta`,
`recordedCount`, `scoreSeries`, `computeGas`. `gasFinal` se llena al cerrar el ciclo.

### Errores

Formato *Problem Details* (RFC 9457) con `title` y `detail` en español:
400 solicitud inválida (con `errores` por campo), 401 no autenticado, 403 acceso denegado,
404 recurso no encontrado, 405 método no permitido (p. ej. modificar una sesión), 409 regla de negocio.

## Reglas de dominio

Viven en `domain/progreso/ProgresoService` (porte de `progress.js`) y en `service/CicloService`:

- **% de sesión** = aciertos / intentos, acotado a 100 y redondeado (3 de 10 = 30 %).
- **% acumulado** del objetivo = promedio de las sesiones en que fue evaluado.
- **Escala GAS** con línea base y meta: `≥ meta+15 → +2`, `≥ meta+5 → +1`, `≥ meta−10 → 0`,
  `> línea base → −1`, resto `−2`. El GAS en vivo usa el último % registrado; el definitivo se persiste al cerrar.
- **Máximo 3 objetivos activos por ciclo**: 409 al exceder. Reforzado en la base de datos con un índice único
  parcial sobre `(ciclo_id, orden)` y `orden ∈ {1,2,3}`.
- **Ciclo de 12 sesiones**: `sesion_actual` = sesiones registradas + 1; la sesión 12 cierra el ciclo.
  Un solo ciclo abierto por paciente y especialidad (índice único parcial).
- **Sesiones inmutables**: no existen PUT/PATCH/DELETE (405); la entidad es `@Immutable` y un trigger de
  PostgreSQL rechaza `UPDATE`/`DELETE` sobre `tea_sesion` y `tea_evaluacion_objetivo`.
- **Permisos**: terapeutas y psicólogos leen todo y modifican solo su especialidad; coordinación modifica
  todo; sistemas solo lee.

## Modelo de datos

Todas las tablas propias del módulo llevan el prefijo `tea_` (las de la clínica, `sch_clinica.tbl_*`, solo se leen):
`tea_especialidad`, `tea_profesional`, `tea_paciente` (diagnósticos en `text[]`), `tea_ciclo`, `tea_banco_objetivo`,
`tea_objetivo_ciclo`, `tea_paso_objetivo`, `tea_sesion`, `tea_evaluacion_objetivo`, `tea_evaluacion_paso`, `tea_resultado_gas`,
`tea_nota_compartida`. Solo en el modo local de desarrollo existen además
`tea_usuario` (login) y `tea_cita` (agenda); con la clínica eso se lee de `tbl_usuario` y `tbl_tratamiento_sesion`.
Los identificadores de negocio son legibles y coinciden con los del prototipo (`pac-0231`,
`cic-2026-TO-0231-03`, `obj-1`, `to-001`); los nuevos se generan con secuencias (`obj-101`, `to-101`, `note-101`).

## Configuración

| Variable | Por defecto | Descripción |
| --- | --- | --- |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `5433` / `clinica` | La **única** conexión de la API: servidor, puerto y base. En producción, la BD existente de la clínica (5433 = puerto que publica `docker-compose.yml` en desarrollo). |
| `DB_USER` / `DB_PASSWORD` | `clinica` / `clinica` | Cuenta de la API: solo lectura en `sch_clinica` y lectura/escritura en `tea_clinica` (ver `docs/permisos_bd.sql`). Van solo en `.env` (ignorado por git y por Docker). |
| `DB_SCHEMA` | `tea_clinica` | Esquema de las tablas `tea_*` (y esquema por defecto de la conexión). Las tablas de la clínica se leen como `sch_clinica.tbl_*`. |
| `LOCAL_DB_PORT` | `5433` | Puerto del host que publica el contenedor `db` (variable de Docker Compose). |
| `SERVER_PORT` | `8080` | Puerto HTTP. |
| `APP_JWT_SECRET` | — (**obligatoria**) | Clave de firma de los tokens, de al menos 32 bytes. Sin ella, o con una de las claves escritas en el repositorio, la API no arranca. Ver [`docs/CONFIGURAR_JWT.md`](docs/CONFIGURAR_JWT.md). |
| `APP_JWT_PERMITIR_SECRETO_DE_DESARROLLO` | `false` | Solo desarrollo: `true` acepta las claves públicas del repositorio (lo usan los perfiles `full` y `sim` de `docker-compose.yml`). **Nunca en producción.** |
| `APP_JWT_EXPIRATION_MINUTES` | `480` | Vigencia del token en minutos. |
| `APP_LOGIN_MAX_INTENTOS_USUARIO` / `APP_LOGIN_MAX_INTENTOS_IP` / `APP_LOGIN_VENTANA_MINUTOS` | `5` / `20` / `15` | Logins fallidos permitidos por usuario + IP y por IP dentro de la ventana. Al superarlos el login responde `429` con `Retry-After` hasta que pase la ventana. |
| `APP_CLINICA_CUENTAS_ADMIN` | vacío | Cuentas de `tbl_usuario` con rol ADMIN (procesos y sistemas), separadas por coma. |
| `APP_PROXY_IPS` | `127[.]0[.]0[.]1\|0:0:0:0:0:0:0:1\|::1` | Expresión regular con las IP de los proxies de confianza (Nginx). Solo de ellos se acepta `X-Forwarded-For` para saber la IP real del cliente (auditoría y límite de login). Si Nginx corre en otra máquina o contenedor, poner su IP, por ejemplo `10[.]0[.]0[.]5`. |
| `APP_CORS_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Orígenes permitidos (front en Vite). |
| `APP_CLINICA_ENABLED` | `true` | `true`: login y agenda salen de la BD de la clínica (solo lectura). `false`: modo local con las tablas `tea_*` y los usuarios semilla. |
| `SPRING_FLYWAY_ENABLED` | `false` | Solo desarrollo y pruebas: `true` hace que la API cree el esquema `tea_clinica` al iniciar con `db/migration` (usuarios y pacientes ficticios). **Nunca con la BD de la clínica.** |
| `APP_CLINICA_EXIGIR_ACTIVO` | `false` | `true`: además exige `usuario_estado = 1` y `profatencion_espmedica_habilitado = 1`. |

## Instalación en la BD de la clínica (PostgreSQL 9.1)

La API usa **una sola conexión a una sola BD**: la de la clínica, que ya tiene el esquema `sch_clinica` (tablas `tbl_*`).
Todas las tablas que usa la aplicación son de dos grupos y nada más:

| Esquema | Tablas | Qué hace la API |
| --- | --- | --- |
| `sch_clinica` | `tbl_*` de la clínica, que **ya existen** (`docs/sch_clinica_esquema.sql` es su DDL, solo de referencia) | Solo **lee** (login y agenda). Cada consulta va en una transacción de solo lectura y la cuenta solo tiene `SELECT`. |
| `tea_clinica` | `tea_*` (12 tablas) que crea `docs/tea_clinica_esquema.sql` | **Lee y escribe**. |

**La API no crea tablas.** Si se arranca sobre una BD sin las tablas `tea_*`, se detiene con `Schema-validation: missing table [...]`
y no deja nada creado. Los datos de prueba (`db/migration`: usuarios y pacientes ficticios) **nunca** llegan a la BD de la
clínica: el script de producción solo carga las 4 especialidades y las tablas quedan vacías.

### Paso 1 · una sola vez, el DBA (dos archivos `.sql`)

Con `psql`, `pgAdmin` o `DBeaver`, conectado a la BD de la clínica:

1. **`docs/permisos_bd.sql`** (como superusuario; antes, cambiar `nombre_de_la_bd` y la clave `CAMBIAR_ESTA_CLAVE`).
   Crea la cuenta `tea_app` (solo `SELECT` sobre `sch_clinica`) y el esquema vacío `tea_clinica` a su nombre.
2. **`docs/tea_clinica_esquema.sql`** (como `tea_app`). Crea las 24 tablas `tea_*`, sus índices, funciones y triggers, y el
   catálogo de las 4 especialidades, todo en una transacción (si algo falla no queda nada a medias).

```bash
psql -h HOST -p PUERTO -U usuario_admin -d nombre_de_la_bd -f docs/permisos_bd.sql
psql -h HOST -p PUERTO -U tea_app       -d nombre_de_la_bd -v ON_ERROR_STOP=1 -f docs/tea_clinica_esquema.sql
```

Si las tablas ya existen, el segundo script falla sin cambiar nada. Más adelante, los cambios de estructura se entregan como
un nuevo `.sql` en `docs/` (y se reflejan también en `db/migration`; ver abajo).

### Paso 2 · producción con Docker: solo se configura el `.env`

En el **servidor donde correrá la API** (el `.env` de una PC de desarrollo apunta a otra BD y no se copia):

1. Copiar `.env.example` como `clinica-backend/.env` y completar los datos de ESA BD: `DB_HOST`, `DB_PORT`, `DB_NAME`,
   `DB_USER=tea_app`, `DB_PASSWORD`, una `APP_JWT_SECRET` propia ([`docs/CONFIGURAR_JWT.md`](docs/CONFIGURAR_JWT.md)) y
   `APP_CORS_ORIGINS` con la dirección del frontend.
2. Levantar solo la API (no crea ninguna BD ni carga datos de prueba):

   ```bash
   docker compose --profile prod up -d --build      # API en http://SERVIDOR:8080
   docker compose --profile prod logs -f api-prod   # para ver el arranque
   ```

3. El frontend se levanta aparte (`clinica-frontend/`) y apunta a esa API.

**Red.** El servidor donde corre Docker debe poder llegar a `DB_HOST:DB_PORT`: ruta o VPN entre las dos redes, firewall abierto
en ese puerto y, en la BD, `listen_addresses` y una línea en `pg_hba.conf` que acepte la IP del servidor, por ejemplo
`host  nombre_de_la_bd  tea_app  IP_DEL_SERVIDOR/32  md5`. Comprobación rápida desde el servidor:
`docker run --rm postgres:16-alpine pg_isready -h DB_HOST -p DB_PORT`. Si la BD solo es accesible por una VPN que está
configurada en el equipo y no en el servidor, los contenedores tampoco la verán.

El servicio `api-prod` fija `SPRING_FLYWAY_ENABLED=false` y `APP_CLINICA_ENABLED=true` aunque el `.env` tenga otros valores.

### Notas

El script es SQL plano compatible con PostgreSQL 9.1 (`BIGSERIAL`, `EXECUTE PROCEDURE`). La API pagina con
`LIMIT ? OFFSET ?` (`PostgreSQLLimitOffsetDialect`) porque el 9.1 no admite `FETCH FIRST ? ROWS ONLY`.

**Comprobado** con un PostgreSQL 9.1 real (Testcontainers): `InstalacionEnBdDeLaClinicaTest` repite estos pasos (permisos,
script con `psql`, API con la cuenta `tea_app`) sobre el DDL real de `sch_clinica` y verifica que las `tbl_*` quedan intactas,
que la cuenta no puede escribir en la clínica, y que login, agenda y copia de pacientes funcionan;
`ArranqueSinMigrarTest` verifica que sin las tablas la API no arranca ni crea nada; `TablasDeLaAplicacionTest` fija la
regla de que solo se usan `sch_clinica.tbl_*` y `tea_*`; `EsquemaDeDesarrolloCoincideConElDeProduccionTest` compara el
script con las migraciones de desarrollo. `ClinicaApiIntegrationTest` acepta `TEST_PG_IMAGE` para probar otra versión de
PostgreSQL (las migraciones de `db/migration` usan sintaxis de la 10 en adelante).

**Desarrollo.** `db/migration` (V1–V9, Flyway) solo se usa en desarrollo y pruebas: crea el mismo esquema `tea_clinica` y
además carga usuarios y pacientes ficticios; las sesiones de prueba no se pueden borrar (trigger de inmutabilidad). Se activa con
`SPRING_FLYWAY_ENABLED=true` (lo hacen `docker-compose.yml` en `api`/`api-sim` y las pruebas). Si cambia la estructura, hay que
actualizar `db/migration` **y** `docs/tea_clinica_esquema.sql`: la prueba de comparación falla si no coinciden.

## Zona horaria

La aplicación trabaja siempre en la hora de **Lima** (`America/Lima`, UTC-5, sin horario de verano), sin importar la zona del
servidor o del contenedor: al arrancar fija la zona por defecto de la JVM (`ClinicaBackendApplication`), "hoy" sale del
`Clock` de `ClockConfig` (fecha por defecto de ciclos, sesiones y notas, agenda, edad en el reporte PDF) y las fechas de la
auditoría salen con el desfase `-05:00`.

## Modo clínica (login y agenda desde la BD real)

Con `APP_CLINICA_ENABLED=true` (valor por defecto) el backend lee de PostgreSQL 9.1 de la clínica, **solo lectura**:

- **Login**: consulta de usuario sobre `tbl_usuario ⨝ tbl_persona ⨝ tbl_profatencion_espmedica ⨝ tbl_espprofatencion`.
  El rol sale de la especialidad: 122 (TO) y 119 (TL) son terapeutas; 96 (Psicología) también, con la terapia que admin
  le asigna en el módulo (CO Conductual o AP Aprendizaje); Neuropediatría (72, NEUROLOGIA PEDIATRICA) es superusuario; las cuentas de
  `APP_CLINICA_CUENTAS_ADMIN` son ADMIN. Mensajes: cuenta inexistente → 401 "El usuario no existe."; clave errada → 401
  "Contraseña incorrecta."; otra especialidad → 403 "Usuario no autorizado…". Los superusuarios solo ven. La clave está guardada como MD5 hexadecimal:
  se verifica en la API con comparación de tiempo constante y el hash nunca sale en una respuesta.
- **Agenda** (`/agenda/semana`, `/agenda`, `/agenda/resumen`): sesiones del profesional en `tbl_tratamiento_sesion` y, para Psicología,
  en `tbl_psicologia_serv_sesion` (con orden, procedimiento SEGUS y negociación). La pantalla hace una sola consulta por semana (`/agenda/semana`) y
  con ella arma el día, las marcas del calendario y la búsqueda por paciente. El resumen y la búsqueda por paciente
  abarcan solo la semana (lunes a domingo) de la `fecha` enviada. `asistencia` 0 = programada, 1 = atendida, 2 = cancelada.
  Un dato nulo o faltante (nombre, orden, HC, procedimiento…) nunca oculta la sesión ni hace fallar la consulta: sin
  nombre se muestra "Paciente <código> (sin nombre)".
- **Solo lectura reforzada**: la API tiene una única conexión (la misma de las tablas `tea_*`), así que la solo lectura de
  `sch_clinica` se fuerza en dos capas: cada consulta a la clínica corre en una transacción de solo lectura
  (`BEGIN READ ONLY`: PostgreSQL rechaza INSERT, UPDATE y DELETE) y la cuenta `tea_app` solo tiene `SELECT` sobre `sch_clinica`
  (`docs/permisos_bd.sql`). Si se usa una cuenta con más privilegios, la primera capa sigue protegiendo.
- **Credenciales**: `clinica-backend/.env` con `DB_HOST/PORT/NAME/USER/PASSWORD`.
  El archivo está en `.gitignore` y `.dockerignore`; la clave no se escribe en comandos ni en el compose.
- **Tablas propias**: todo lo que crea el módulo (ciclos, objetivos, sesiones de evolución, GAS, notas…) usa el prefijo
  `tea_`; su esquema está en `docs/tea_clinica_esquema.sql` (ver *Instalación en la BD
  existente de la clínica*).
- **Pacientes nuevos → tablas `tea_*`**: el flujo es *inicio sesión → veo mi agenda → lo que falta se copia*. Al consultar
  `/agenda`, el profesional que entra y los pacientes de esa agenda que aún no están en `tea_profesional` / `tea_paciente`
  se copian desde la clínica (mismo código: `id` = `persona_cod`). Cada copia va en su propia transacción y es de "mejor
  esfuerzo": si falla se registra en el log (solo el tipo de error, nunca datos del paciente) y la agenda carga igual; se
  reintenta en la siguiente consulta. Ciclos, objetivos, sesiones de evolución, GAS y notas viven solo en `tea_*`.
  - **Se copia**: nombre completo, iniciales, N.º de historia clínica (`S/HC-<código>` si no tiene), fecha de nacimiento,
    sexo (M/F; cualquier otro código queda vacío), nombre y teléfono del apoderado (celular, o el fijo si no hay) y la
    cobertura (negociación de la receta del último tratamiento). Fecha de nacimiento, sexo y N.º de colegiatura pueden
    quedar vacíos (`V6`): la API y la pantalla los omiten en lugar de fallar. El profesional se crea con los datos de su
    login (nombre, iniciales, especialidad y colegio de la especialidad).
  - **No se copia** (minimización de datos): DNI, dirección, correo, estado civil, ocupación y antecedentes. Tampoco
    parentesco ni colegio (sin catálogo confirmado) ni diagnósticos (la clínica no los expone en estas tablas).
  - **Respaldo**: un paciente que no está en ninguna agenda (p. ej. `GET /pacientes/{id}`) se lee de la clínica **sin
    guardar nada**; se guarda recién al abrir su primer ciclo (`POST /pacientes/{id}/ciclos`), y solo si esa operación
    prospera. Solo se pueden leer o guardar pacientes con tratamiento o servicio de Psicología en las especialidades del programa (404 si no).
    Antes de tener ficha: ciclos → 404, notas y vista 360 → lista vacía, publicar una nota → 409.
  - La búsqueda de pacientes (`/pacientes?q=`) solo encuentra pacientes que ya están copiados.
- **Límites**: coordinador y sistemas no existen en la BD de la clínica, así que en este modo solo inician sesión
  terapeutas y psicólogos.
- **Pruebas**: `ClinicaFuenteIntegrationTest` carga `src/test/resources/clinica/sch_clinica_esquema.sql` (DDL real, sin
  datos) con `sch_clinica_datos.sql` (datos **ficticios**) en un PostgreSQL de prueba. La prueba de humo contra la BD
  real (`ClinicaRealSmokeTest`) se activa con `CLINICA_REAL_SMOKE=1` y `CLINICA_SMOKE_CUENTA=<cuenta>`.
- **Consultas por endpoint**: `ConsultasPorEndpointTest` cuenta las sentencias SQL de cada lectura con las estadísticas de
  Hibernate y falla si alguna supera su tope (señal de un N+1 nuevo). Hoy van de 2 a 5 por petición; dos de ellas son la
  carga del usuario del modo local. En modo clínica ese usuario se reutiliza `app.clinica.cache-usuario-segundos`
  (30 s por defecto) para no consultar la BD real en cada petición.

### Modo híbrido (clínica real en solo lectura, tablas `tea_*` en local)

Usuarios, pacientes y agenda se leen de la BD de la clínica (`DB_*` del `.env`, requiere su red o VPN); objetivos, sesiones
y notas se guardan en una BD local. En la BD de la clínica no se crea ni se escribe nada.

```bash
docker compose --profile hibrido up -d --build
```

- La BD local (`clinica-tea-db`, puerto 5435) se crea sola con `docs/tea_clinica_esquema.sql`, vacía y sin datos de prueba.
- Se activa con la variable `TEA_DB_HOST`: si existe, las `tea_*` van a `TEA_DB_*`; si no, van a la misma BD que `DB_*`.
- Usa el puerto 8080: no puede correr a la vez que los perfiles `full`, `sim` o `prod`.
- Sin conexión a la clínica la API arranca, pero el login responde 503.

### Réplica local de la BD de la clínica (para probar sin la red de la clínica)

```bash
docker compose --profile sim up -d --build     # API en :8080 (+ réplica de la clínica en :5434, que es su única BD)
cd ../clinica-frontend && docker compose up -d --build   # pantalla en http://localhost:5173
```

- `clinica-sim` es un PostgreSQL 16 en zona `America/Lima` que carga, solo al crear su volumen, el DDL de las pruebas, los
  datos ficticios y sesiones **relativas a la fecha de hoy** (`docker/clinica-sim/`). Usuario `clinica_sim`, con privilegios de superusuario,
  para que se pruebe que la solo lectura la fuerza la API.
- `api-sim` lleva sus valores fijos y no lee el `.env`: aunque este apunte a la BD real, la réplica nunca llega a ella.
- Cuentas (clave `clinic2026`, guardada con `md5()` como en la clínica): `dhuerta` (TO, la que tiene más citas hoy),
  `hcornejo` (TL), `rtello` (psicóloga con AP asignada), `fespinoza` (TO), `nrivas` (Neuropediatría) y `procesos` (ADMIN).
  `pmorales` (psicólogo sin terapia asignada), `gvaldivia` (Terapia Física), `klanda` (especialidad 100) y `sinesp`
  (sin especialidad) reciben 403.
- **Ficha de evolución**: `src/test/resources/clinica/flyway-sim/R__datos_modulo_sim.sql` (migración repetible de Flyway,
  datos ficticios) crea en `tea_profesional`, `tea_paciente`, `tea_ciclo`, `tea_objetivo_ciclo`, `tea_sesion` y
  `tea_evaluacion_objetivo` los profesionales y pacientes de la réplica con sus mismos códigos. Se carga solo si
  `spring.flyway.locations` incluye esa carpeta (lo hacen `api-sim` y `ClinicaFuenteIntegrationTest`); no viaja en el jar.
  Con ello `dhuerta` abre la ficha de `910001` (ciclo TO en la sesión 4, 2 objetivos) y registra la sesión 1 del ciclo
  vacío de `910002`; `hcornejo` puede leer pero no modificar un ciclo de TO (403).
  `fespinoza` (TO) **no** está sembrado a propósito: al ver su agenda de hoy (pacientes `910006` y `910007`) la API copia a
  `tea_profesional` y `tea_paciente` lo que falta, que es la forma de comprobar el flujo de pacientes nuevos. `910006`
  llega sin fecha de nacimiento ni sexo reconocible. `910008` y `910009` no están en ninguna agenda (respaldo de la ficha).
- Las sesiones de "hoy" se fijan al crear el volumen. Otro día, recargar solo la réplica (**no** usar `down -v`, que
  también borra la BD local del módulo): `docker compose --profile sim rm -sf clinica-sim api-sim && docker volume rm clinica-backend_clinica-sim-pgdata`.
- Los DDL de las pruebas cambian `HH:MI:SS` por `HH24:MI:SS` en los defaults `*_fcreacion`: el 9.1 de la clínica tolera el
  reloj de 12 horas, PostgreSQL 16 no (falla pasado el mediodía). Los scripts `02`/`05` fijan y restauran
  `inet_client_addr()` porque los scripts de inicio se ejecutan por socket Unix.

## Estructura

```
src/main/java/pe/sanjuandedios/clinica
├── config/          SecurityConfig (JWT, CORS, Problem Details), OpenApiConfig, propiedades
├── security/        JwtService, JwtAuthenticationFilter, UsuarioDetailsService, UsuarioAutenticado
├── domain/          Entidades JPA · domain/progreso: ProgresoService, NivelGas (reglas puras)
├── repository/      Spring Data JPA
├── dto/             Records con la forma de mockData.js + Requests
├── mapper/          MapStruct (entidad → DTO)
├── service/         CicloService, BancoObjetivoService, Vista360Service, NotaService, ReportePdfService…
└── web/             Controladores REST · web/error: ApiExceptionHandler y excepciones
src/main/resources/db/migration/   V1__esquema_inicial · V2__datos_semilla · V3__agenda_citas · V4__frecuencia_sin_duracion · V5__prefijo_tea_tablas · V6__datos_clinica_opcionales · V7__subobjetivos
src/test/java/...                  ProgresoServiceTest · CicloServiceTest · ClinicaApiIntegrationTest
```

## Integración con el front

- Reemplazar `useClinicalRecord` por llamadas a los endpoints de la tabla; las respuestas ya tienen los
  nombres de campo que usan los componentes (`fullName`, `historyNumber`, `evaluations[objId].hits`, `history`…).
- `GET /pacientes/{id}/ciclos?especialidad=TO` devuelve el ciclo con `objectives`:
  `const { objectives, ...cycle } = data`.
- En la vista 360°, `currentSession` es el número de la última sesión registrada (como en el prototipo), mientras
  que en el ciclo propio es la sesión en curso.
- CORS permite `http://localhost:5173` por defecto.
