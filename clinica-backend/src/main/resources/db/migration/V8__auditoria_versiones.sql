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

CREATE TABLE tea_paciente_aud (
    id                 VARCHAR(40),
    nro_historia       VARCHAR(30),
    nombres            VARCHAR(120),
    iniciales          VARCHAR(4),
    fecha_nac          DATE,
    sexo               VARCHAR(1),
    diagnosticos       TEXT[],
    apoderado_nombre   VARCHAR(120),
    apoderado_relacion VARCHAR(40),
    apoderado_telefono VARCHAR(30),
    cobertura          VARCHAR(120),
    colegio            VARCHAR(120),
    creado_en          TIMESTAMPTZ,
    rev                BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype            SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_paciente_aud_rev ON tea_paciente_aud (rev);

CREATE TABLE tea_profesional_aud (
    id              VARCHAR(40),
    nombres         VARCHAR(120),
    iniciales       VARCHAR(4),
    especialidad_id VARCHAR(4),
    colegio         VARCHAR(20),
    nro_colegiatura VARCHAR(20),
    correo          VARCHAR(120),
    usuario_id      VARCHAR(40),
    rev             BIGINT   NOT NULL REFERENCES tea_revision (id),
    revtype         SMALLINT NOT NULL CHECK (revtype IN (0, 1, 2)),
    PRIMARY KEY (id, rev)
);
CREATE INDEX ix_tea_profesional_aud_rev ON tea_profesional_aud (rev);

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

CREATE TRIGGER trg_tea_paciente_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_paciente_aud
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_inmutable();

CREATE TRIGGER trg_tea_profesional_aud_inmutable
    BEFORE UPDATE OR DELETE ON tea_profesional_aud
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
