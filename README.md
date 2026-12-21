# Sistema de Gestión Clínica Interdisciplinaria

**Centro de Neurodesarrollo (TEA/TDAH) · Clínica San Juan de Dios**

Ficha de evolución digital para las cuatro terapias del centro (Ocupacional, Lenguaje, Conductual y Aprendizaje).
Cada profesional trabaja un **ciclo de 12 sesiones** con **máximo 3 objetivos**, registra en cada sesión la tasa
de éxito de cada objetivo (aciertos / intentos → %), sigue el progreso acumulado en un dashboard, obtiene la
**escala GAS** (-2 … +2) al cierre del ciclo para decidir si sube, mantiene o baja la carga, y consulta en una
**vista 360°** lo que avanzan las demás especialidades con el mismo paciente.

## Estructura

| Carpeta | Qué contiene | Tecnología |
| --- | --- | --- |
| [`clinica-frontend/`](clinica-frontend/README.md) | Interfaz web: login, cabecera de sesión, gestión de objetivos, dashboard, historial en cascada, vista 360°, reporte PDF | React 19 · Vite 8 · Tailwind CSS 4 · Recharts |
| [`clinica-backend/`](clinica-backend/README.md) | API REST, reglas de negocio, seguridad JWT por rol, generación del PDF, migraciones y datos de demostración | Java 21 · Spring Boot 3.5 · PostgreSQL 16 · Flyway |
| [`STACK_TECNOLOGICO.md`](STACK_TECNOLOGICO.md) | Stack completo, modelo de datos y contrato de la API | — |

## Requisitos

- Docker Desktop (para PostgreSQL)
- JDK 21 o superior (Maven no hace falta: el proyecto incluye el wrapper `mvnw`)
- Node.js 22 LTS (mínimo 20.19) y npm

## Levantar el proyecto

Tres pasos, en este orden.

**1. Base de datos** — en `clinica-backend/` (PostgreSQL 16 en el puerto 5433):

```bash
docker compose up -d db
```

**2. API** — en `clinica-backend/`. Queda en <http://localhost:8080> (Swagger: <http://localhost:8080/swagger-ui.html>).
En desarrollo Flyway (activado con `SPRING_FLYWAY_ENABLED=true`, ver `clinica-backend/.env.example`) crea el esquema
`tea_clinica` y carga los datos de demostración la primera vez. En producción la API **no crea tablas**: el esquema se
migra a mano (ver `clinica-backend/README.md`). La API no arranca sin `APP_JWT_SECRET`: póngala en el `.env` con una clave
propia (`openssl rand -hex 32`).

```bash
.\mvnw.cmd spring-boot:run
```

En Linux/macOS: `./mvnw spring-boot:run`.

**3. Frontend** — en `clinica-frontend/`. Queda en <http://localhost:5173>:

```bash
npm install
```

```bash
npm run dev
```

Ingresar con **`mquispe` / `clinica2026`** (Terapia Ocupacional): se abre la ficha del paciente de demostración
en la sesión 4 de 12. Con la misma clave: `cmendoza` (Lenguaje), `jsalazar` (Conductual), `acastillo` (Aprendizaje),
`neuropediatra` y `sistemas` (ven todo en solo lectura).

## Qué probar?

1. Agregar un objetivo del banco o crear uno nuevo con **+**; al tercero, el selector se bloquea.
2. Registrar aciertos/intentos, actividad y logro de la sesión 4 y **Guardar sesión**: pasa a solo lectura y se abre la 5.
3. Revisar el dashboard (acumulado, última sesión, gráfico).
4. Abrir la **Vista 360°** (botón arriba a la derecha o entrada del menú lateral) para ver el avance de las demás especialidades y las notas compartidas; se cierra con Esc.
5. **Generar Reporte PDF**.

## Pruebas del backend

En `clinica-backend/`:

```bash
.\mvnw.cmd test
```

Las pruebas de integración levantan PostgreSQL con Testcontainers y se omiten si Docker no está disponible.

## Reiniciar los datos de demostración

Las sesiones guardadas son inmutables. Para volver al estado inicial, detener la API y, en `clinica-backend/`:

```bash
docker compose down -v
```

```bash
docker compose up -d db
```

Luego arrancar la API otra vez (Flyway vuelve a cargar la semilla).

## Auditoría

Las 7 tablas clínicas que crea o cambia un terapeuta (`tea_banco_objetivo`, `tea_ciclo`, `tea_objetivo_ciclo`,
`tea_paso_objetivo`, `tea_sesion`, `tea_resultado_gas`, `tea_nota_compartida`) guardan 6 columnas:

- `creado_en`, `creado_usuario`, `creado_ip`: fecha, usuario e IP de quien creó el registro.
- `modificado_en`, `modificado_usuario`, `modificado_ip`: lo mismo de quien lo modificó por última vez.

Los datos del paciente y del profesional vienen de la clínica y no se auditan aquí. En `tea_sesion` la fecha de
creación es `registrado_en` y nunca hay modificación (la sesión guardada no se puede cambiar).

## Roles

- **Terapeuta** (Ocupacional, Lenguaje, Conductual, Aprendizaje): llena la evolución de su especialidad.
- **Neuropediatra** y **Admin** (procesos y sistemas): ven toda la evolución del niño, sin editar. Admin además asigna
  a cada psicólogo su terapia (Conductual o Aprendizaje) en *Profesionales*.

En la base de la clínica estas tablas las crea, a mano y una sola vez, el script `clinica-backend/docs/tea_clinica_esquema.sql`
en el esquema `tea_clinica` (ver *Instalación en la BD de la clínica* en `clinica-backend/README.md`). La API no crea tablas.

## Limitación conocida

Al abrir un ciclo nuevo (`POST /pacientes/{id}/ciclos`) el backend numera el ciclo contando los existentes, y los
datos de demostración ya usan los sufijos 02 y 03: en Lenguaje y Psicología el primer ciclo nuevo puede chocar con
el ciclo cerrado y sobrescribirlo. Pendiente de corregir en `CicloService.crear` (usar el mayor sufijo + 1 y
comprobar que el id no exista antes de guardar).
