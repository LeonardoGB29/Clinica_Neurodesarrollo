-- ============================================================================
--  Tablas propias del módulo · Sistema de Gestión Clínica Interdisciplinaria
--  Centro de Neurodesarrollo · Clínica San Juan de Dios
--
--  Contiene SOLO las tablas que el módulo crea y escribe (ciclos, objetivos,
--  sesiones, evaluaciones, resultados GAS, notas y banco de objetivos).
--
--  Los usuarios, profesionales, pacientes, especialidades y la agenda NO se crean
--  aquí: se leen (solo lectura) de la base de la clínica (esquema sch_clinica).
--  Por eso las referencias a ellos son columnas simples SIN clave foránea:
--     · paciente_id, profesional_id   -> código de persona de la clínica (persona_cod)
--     · especialidad_id               -> código de especialidad (espprofatencion_cod)
--  El módulo debe validar que existan consultando la base de la clínica.
--
--  PostgreSQL 16. Es un archivo independiente: NO está en db/migration, así que
--  Flyway no lo ejecuta.
-- ============================================================================

-- ---------------------------------------------------------------------------
-- Banco de objetivos por especialidad (reutilizable en futuros ciclos)
-- ---------------------------------------------------------------------------
CREATE TABLE tea_banco_objetivo (
    id              VARCHAR(40)  PRIMARY KEY,
    especialidad_id VARCHAR(4)   NOT NULL,                 -- código de especialidad de la clínica
    texto           VARCHAR(300) NOT NULL,
    pasos           TEXT[]       NOT NULL DEFAULT '{}',    -- subobjetivos sugeridos; se copian al activar el objetivo
    creado_por      VARCHAR(40),                           -- código de persona del profesional
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (especialidad_id, texto)
);
CREATE SEQUENCE tea_banco_objetivo_seq START WITH 101;

-- ---------------------------------------------------------------------------
-- Ciclo terapéutico: 12 sesiones (12 semanas) por paciente y especialidad
-- ---------------------------------------------------------------------------
CREATE TABLE tea_ciclo (
    id              VARCHAR(40) PRIMARY KEY,
    paciente_id     VARCHAR(40) NOT NULL,                  -- código de persona del paciente
    especialidad_id VARCHAR(4)  NOT NULL,                  -- código de especialidad de la clínica
    profesional_id  VARCHAR(40) NOT NULL,                  -- profesional a cargo (código de persona)
    fecha_inicio    DATE        NOT NULL,
    total_sesiones  INTEGER     NOT NULL DEFAULT 12 CHECK (total_sesiones BETWEEN 1 AND 52),
    sesion_actual   INTEGER     NOT NULL DEFAULT 1  CHECK (sesion_actual >= 1),   -- sesión en curso (registradas + 1)
    frecuencia      VARCHAR(60),
    max_objetivos   INTEGER     NOT NULL DEFAULT 3  CHECK (max_objetivos BETWEEN 1 AND 3),
    estado          VARCHAR(10) NOT NULL DEFAULT 'ABIERTO' CHECK (estado IN ('ABIERTO', 'CERRADO')),
    fecha_cierre    DATE,
    creado_en       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (sesion_actual <= total_sesiones + 1)
);
-- Un solo ciclo abierto por paciente y especialidad.
CREATE UNIQUE INDEX ux_tea_ciclo_abierto_por_especialidad ON tea_ciclo (paciente_id, especialidad_id) WHERE estado = 'ABIERTO';
CREATE INDEX ix_tea_ciclo_paciente ON tea_ciclo (paciente_id);

-- ---------------------------------------------------------------------------
-- Objetivos activados en un ciclo (máximo 3 activos por ciclo)
--   linea_base / meta: % de éxito inicial y esperado al cierre (nivel 0 GAS)
-- ---------------------------------------------------------------------------
CREATE TABLE tea_objetivo_ciclo (
    id                VARCHAR(40) PRIMARY KEY,
    ciclo_id          VARCHAR(40) NOT NULL REFERENCES tea_ciclo (id),
    banco_objetivo_id VARCHAR(40) NOT NULL REFERENCES tea_banco_objetivo (id),
    linea_base        INTEGER     NOT NULL CHECK (linea_base BETWEEN 0 AND 100),
    meta              INTEGER     NOT NULL CHECK (meta BETWEEN 0 AND 100),
    sesion_inicio     INTEGER     NOT NULL CHECK (sesion_inicio >= 1),
    orden             INTEGER     NOT NULL CHECK (orden BETWEEN 1 AND 3),
    activo            BOOLEAN     NOT NULL DEFAULT TRUE,
    retirado_en       TIMESTAMPTZ,
    creado_en         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (meta > linea_base)
);
-- Con orden en {1,2,3} y único entre los activos, la base de datos garantiza el máximo de 3.
CREATE UNIQUE INDEX ux_tea_objetivo_ciclo_orden_activo ON tea_objetivo_ciclo (ciclo_id, orden) WHERE activo;
CREATE UNIQUE INDEX ux_tea_objetivo_ciclo_banco_activo ON tea_objetivo_ciclo (ciclo_id, banco_objetivo_id) WHERE activo;
CREATE INDEX ix_tea_objetivo_ciclo_ciclo ON tea_objetivo_ciclo (ciclo_id);
CREATE SEQUENCE tea_objetivo_ciclo_seq START WITH 101;

-- ---------------------------------------------------------------------------
-- Sesiones registradas (inmutables una vez guardadas)
-- ---------------------------------------------------------------------------
CREATE TABLE tea_sesion (
    id             BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ciclo_id       VARCHAR(40) NOT NULL REFERENCES tea_ciclo (id),
    numero         INTEGER     NOT NULL CHECK (numero >= 1),
    fecha          DATE        NOT NULL,
    profesional_id VARCHAR(40) NOT NULL,                   -- código de persona del profesional
    actividad      TEXT        NOT NULL,
    logro          TEXT        NOT NULL,
    observaciones  TEXT,
    registrado_en  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (ciclo_id, numero)
);

-- ---------------------------------------------------------------------------
-- Evaluación de cada objetivo en una sesión: % = aciertos / intentos
-- ---------------------------------------------------------------------------
CREATE TABLE tea_evaluacion_objetivo (
    id                BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sesion_id         BIGINT      NOT NULL REFERENCES tea_sesion (id) ON DELETE CASCADE,
    objetivo_ciclo_id VARCHAR(40) NOT NULL REFERENCES tea_objetivo_ciclo (id),
    aciertos          INTEGER     NOT NULL CHECK (aciertos >= 0),
    intentos          INTEGER     NOT NULL CHECK (intentos >= 1),
    CHECK (aciertos <= intentos),
    UNIQUE (sesion_id, objetivo_ciclo_id)
);
CREATE INDEX ix_tea_evaluacion_objetivo ON tea_evaluacion_objetivo (objetivo_ciclo_id);

-- ---------------------------------------------------------------------------
-- Subobjetivos (pasos) de cada objetivo del ciclo: el texto del paso se edita,
-- el del objetivo principal no. Al retirarlo se marca inactivo.
-- ---------------------------------------------------------------------------
CREATE TABLE tea_paso_objetivo (
    id                VARCHAR(40)  PRIMARY KEY,
    objetivo_ciclo_id VARCHAR(40)  NOT NULL REFERENCES tea_objetivo_ciclo (id),
    texto             VARCHAR(200) NOT NULL,
    orden             INTEGER      NOT NULL CHECK (orden >= 1),
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_tea_paso_objetivo_objetivo ON tea_paso_objetivo (objetivo_ciclo_id);
CREATE SEQUENCE tea_paso_objetivo_seq START WITH 101;

-- ---------------------------------------------------------------------------
-- Evaluación de cada paso en una sesión (guarda el texto del paso en ese momento)
-- ---------------------------------------------------------------------------
CREATE TABLE tea_evaluacion_paso (
    id               BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sesion_id        BIGINT       NOT NULL REFERENCES tea_sesion (id) ON DELETE CASCADE,
    paso_objetivo_id VARCHAR(40)  NOT NULL REFERENCES tea_paso_objetivo (id),
    texto            VARCHAR(200) NOT NULL,
    aciertos         INTEGER      NOT NULL CHECK (aciertos >= 0),
    intentos         INTEGER      NOT NULL CHECK (intentos >= 1),
    CHECK (aciertos <= intentos),
    UNIQUE (sesion_id, paso_objetivo_id)
);
CREATE INDEX ix_tea_evaluacion_paso ON tea_evaluacion_paso (paso_objetivo_id);

-- ---------------------------------------------------------------------------
-- Resultado GAS (Goal Attainment Scaling) por objetivo, generado al cerrar el ciclo
-- ---------------------------------------------------------------------------
CREATE TABLE tea_resultado_gas (
    id                BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    objetivo_ciclo_id VARCHAR(40) NOT NULL UNIQUE REFERENCES tea_objetivo_ciclo (id),
    nivel             INTEGER     NOT NULL CHECK (nivel BETWEEN -2 AND 2),
    puntaje           INTEGER     NOT NULL CHECK (puntaje BETWEEN 0 AND 100),   -- % con el que se calculó el nivel
    decision          VARCHAR(60) NOT NULL,
    fecha             DATE        NOT NULL,
    creado_en         TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------------
-- Notas interdisciplinarias compartidas sobre un paciente
-- ---------------------------------------------------------------------------
CREATE TABLE tea_nota_compartida (
    id              VARCHAR(40) PRIMARY KEY,
    paciente_id     VARCHAR(40) NOT NULL,                  -- código de persona del paciente
    especialidad_id VARCHAR(4)  NOT NULL,                  -- código de especialidad de la clínica
    profesional_id  VARCHAR(40) NOT NULL,                  -- código de persona del autor
    fecha           DATE        NOT NULL,
    texto           TEXT        NOT NULL,
    creado_en       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_tea_nota_paciente ON tea_nota_compartida (paciente_id, fecha DESC);
CREATE SEQUENCE tea_nota_compartida_seq START WITH 101;

-- ---------------------------------------------------------------------------
-- Inmutabilidad: una sesión guardada (y sus evaluaciones) no se modifica ni se borra.
-- ---------------------------------------------------------------------------
CREATE FUNCTION fn_registro_inmutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Registro de % inmutable: las sesiones guardadas no se modifican ni se eliminan', TG_TABLE_NAME
        USING ERRCODE = 'restrict_violation';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_tea_sesion_inmutable
    BEFORE UPDATE OR DELETE ON tea_sesion
    FOR EACH ROW EXECUTE FUNCTION fn_registro_inmutable();

CREATE TRIGGER trg_tea_evaluacion_inmutable
    BEFORE UPDATE OR DELETE ON tea_evaluacion_objetivo
    FOR EACH ROW EXECUTE FUNCTION fn_registro_inmutable();

CREATE TRIGGER trg_tea_evaluacion_paso_inmutable
    BEFORE UPDATE OR DELETE ON tea_evaluacion_paso
    FOR EACH ROW EXECUTE FUNCTION fn_registro_inmutable();

CREATE TABLE tea_revision (
    id             BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha          TIMESTAMPTZ  NOT NULL,
    usuario_id     VARCHAR(40),
    usuario        VARCHAR(60),
    rol            VARCHAR(20),
    profesional_id VARCHAR(40),
    ip             VARCHAR(45),
    user_agent     VARCHAR(300),
    metodo         VARCHAR(10),
    ruta           VARCHAR(300)
);
CREATE INDEX ix_tea_revision_fecha   ON tea_revision (fecha DESC);
CREATE INDEX ix_tea_revision_usuario ON tea_revision (usuario_id, fecha DESC);

CREATE TABLE tea_revision_entidad (
    revision_id BIGINT       NOT NULL REFERENCES tea_revision (id),
    entidad     VARCHAR(255) NOT NULL,
    PRIMARY KEY (revision_id, entidad)
);

CREATE TABLE tea_banco_objetivo_aud (
    id              VARCHAR(40),
    especialidad_id VARCHAR(4),
    texto           VARCHAR(300),
    creado_por      VARCHAR(40),
    activo          BOOLEAN,
    creado_en       TIMESTAMPTZ,
    pasos           TEXT[],
    rev             BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype         SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_banco_objetivo_aud_rev ON tea_banco_objetivo_aud (rev);

CREATE TABLE tea_ciclo_aud (
    id              VARCHAR(40),
    paciente_id     VARCHAR(40),
    especialidad_id VARCHAR(4),
    profesional_id  VARCHAR(40),
    fecha_inicio    DATE,
    total_sesiones  INTEGER,
    sesion_actual   INTEGER,
    frecuencia      VARCHAR(60),
    max_objetivos   INTEGER,
    estado          VARCHAR(10),
    fecha_cierre    DATE,
    creado_en       TIMESTAMPTZ,
    rev             BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype         SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_ciclo_aud_rev ON tea_ciclo_aud (rev);

CREATE TABLE tea_objetivo_ciclo_aud (
    id                VARCHAR(40),
    ciclo_id          VARCHAR(40),
    banco_objetivo_id VARCHAR(40),
    linea_base        INTEGER,
    meta              INTEGER,
    sesion_inicio     INTEGER,
    orden             INTEGER,
    activo            BOOLEAN,
    retirado_en       TIMESTAMPTZ,
    creado_en         TIMESTAMPTZ,
    rev               BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype           SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_objetivo_ciclo_aud_rev ON tea_objetivo_ciclo_aud (rev);

CREATE TABLE tea_paso_objetivo_aud (
    id                VARCHAR(40),
    objetivo_ciclo_id VARCHAR(40),
    texto             VARCHAR(200),
    orden             INTEGER,
    activo            BOOLEAN,
    creado_en         TIMESTAMPTZ,
    rev               BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype           SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_paso_objetivo_aud_rev ON tea_paso_objetivo_aud (rev);

CREATE TABLE tea_sesion_aud (
    id             BIGINT,
    ciclo_id       VARCHAR(40),
    numero         INTEGER,
    fecha          DATE,
    profesional_id VARCHAR(40),
    actividad      TEXT,
    logro          TEXT,
    observaciones  TEXT,
    registrado_en  TIMESTAMPTZ,
    rev            BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype        SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_sesion_aud_rev ON tea_sesion_aud (rev);

CREATE TABLE tea_evaluacion_objetivo_aud (
    id                BIGINT,
    sesion_id         BIGINT,
    objetivo_ciclo_id VARCHAR(40),
    aciertos          INTEGER,
    intentos          INTEGER,
    rev               BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype           SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_evaluacion_objetivo_aud_rev ON tea_evaluacion_objetivo_aud (rev);

CREATE TABLE tea_evaluacion_paso_aud (
    id               BIGINT,
    sesion_id        BIGINT,
    paso_objetivo_id VARCHAR(40),
    texto            VARCHAR(200),
    aciertos         INTEGER,
    intentos         INTEGER,
    rev              BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype          SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_evaluacion_paso_aud_rev ON tea_evaluacion_paso_aud (rev);

CREATE TABLE tea_resultado_gas_aud (
    id                BIGINT,
    objetivo_ciclo_id VARCHAR(40),
    nivel             INTEGER,
    puntaje           INTEGER,
    decision          VARCHAR(60),
    fecha             DATE,
    creado_en         TIMESTAMPTZ,
    rev               BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype           SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_resultado_gas_aud_rev ON tea_resultado_gas_aud (rev);

CREATE TABLE tea_nota_compartida_aud (
    id              VARCHAR(40),
    paciente_id     VARCHAR(40),
    especialidad_id VARCHAR(4),
    profesional_id  VARCHAR(40),
    fecha           DATE,
    texto           TEXT,
    creado_en       TIMESTAMPTZ,
    rev             BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype         SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_nota_compartida_aud_rev ON tea_nota_compartida_aud (rev);

CREATE FUNCTION fn_auditoria_inmutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Registro de auditoría % inmutable: no se modifica ni se elimina', TG_TABLE_NAME
        USING ERRCODE = 'restrict_violation';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_tea_revision_inmutable
    BEFORE UPDATE OR DELETE ON tea_revision
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_revision_entidad_inmutable
    BEFORE UPDATE OR DELETE ON tea_revision_entidad
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_banco_objetivo_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_banco_objetivo_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_ciclo_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_ciclo_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_objetivo_ciclo_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_objetivo_ciclo_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_paso_objetivo_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_paso_objetivo_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_sesion_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_sesion_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_evaluacion_objetivo_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_evaluacion_objetivo_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_evaluacion_paso_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_evaluacion_paso_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_resultado_gas_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_resultado_gas_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_nota_compartida_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_nota_compartida_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();
