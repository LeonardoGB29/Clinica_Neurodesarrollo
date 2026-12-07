-- ============================================================================
--  V5 – Subobjetivos (pasos) de cada objetivo
--
--   · banco_objetivo.pasos: pasos sugeridos al crear el objetivo; se copian al
--     activarlo en un ciclo, para que otros profesionales de la especialidad
--     reutilicen el objetivo con sus pasos.
--   · paso_objetivo: pasos del objetivo dentro de un ciclo. El texto del objetivo
--     principal no se edita; los pasos sí (agregar, editar, retirar).
--   · evaluacion_paso: aciertos / intentos de cada paso en una sesión. Guarda el
--     texto del paso en ese momento, para que el historial no cambie si luego se
--     edita el paso. Es inmutable, como la sesión.
-- ============================================================================

ALTER TABLE banco_objetivo ADD COLUMN pasos TEXT[] NOT NULL DEFAULT '{}';

CREATE TABLE paso_objetivo (
    id                VARCHAR(40)  PRIMARY KEY,
    objetivo_ciclo_id VARCHAR(40)  NOT NULL REFERENCES objetivo_ciclo (id),
    texto             VARCHAR(200) NOT NULL,
    orden             INTEGER      NOT NULL CHECK (orden >= 1),
    activo            BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_paso_objetivo_objetivo ON paso_objetivo (objetivo_ciclo_id);
CREATE SEQUENCE paso_objetivo_seq START WITH 101;

CREATE TABLE evaluacion_paso (
    id               BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sesion_id        BIGINT       NOT NULL REFERENCES sesion (id) ON DELETE CASCADE,
    paso_objetivo_id VARCHAR(40)  NOT NULL REFERENCES paso_objetivo (id),
    texto            VARCHAR(200) NOT NULL,
    aciertos         INTEGER      NOT NULL CHECK (aciertos >= 0),
    intentos         INTEGER      NOT NULL CHECK (intentos >= 1),
    CHECK (aciertos <= intentos),
    UNIQUE (sesion_id, paso_objetivo_id)
);
CREATE INDEX ix_evaluacion_paso ON evaluacion_paso (paso_objetivo_id);

CREATE TRIGGER trg_evaluacion_paso_inmutable
    BEFORE UPDATE OR DELETE ON evaluacion_paso
    FOR EACH ROW EXECUTE FUNCTION fn_registro_inmutable();
