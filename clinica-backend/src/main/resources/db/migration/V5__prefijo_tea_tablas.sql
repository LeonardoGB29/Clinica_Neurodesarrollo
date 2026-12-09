-- ============================================================================
--  V5 – Todas las tablas propias del módulo llevan el prefijo tea_
--  (las de la clínica, esquema sch_clinica, usan tbl_ y solo se leen).
--  Se renombra en lugar de editar V1–V4 para no romper bases ya migradas.
--  Los datos y las claves foráneas se conservan: RENAME no toca el contenido.
-- ============================================================================

-- Tablas
ALTER TABLE especialidad         RENAME TO tea_especialidad;
ALTER TABLE usuario              RENAME TO tea_usuario;
ALTER TABLE profesional          RENAME TO tea_profesional;
ALTER TABLE paciente             RENAME TO tea_paciente;
ALTER TABLE cita                 RENAME TO tea_cita;
ALTER TABLE ciclo                RENAME TO tea_ciclo;
ALTER TABLE banco_objetivo       RENAME TO tea_banco_objetivo;
ALTER TABLE objetivo_ciclo       RENAME TO tea_objetivo_ciclo;
ALTER TABLE sesion               RENAME TO tea_sesion;
ALTER TABLE evaluacion_objetivo  RENAME TO tea_evaluacion_objetivo;
ALTER TABLE resultado_gas        RENAME TO tea_resultado_gas;
ALTER TABLE nota_compartida      RENAME TO tea_nota_compartida;

-- Secuencias que el código consulta por nombre (nextval)
ALTER SEQUENCE banco_objetivo_seq   RENAME TO tea_banco_objetivo_seq;
ALTER SEQUENCE objetivo_ciclo_seq   RENAME TO tea_objetivo_ciclo_seq;
ALTER SEQUENCE nota_compartida_seq  RENAME TO tea_nota_compartida_seq;

-- Índices con nombre propio
ALTER INDEX ux_ciclo_abierto_por_especialidad RENAME TO ux_tea_ciclo_abierto_por_especialidad;
ALTER INDEX ix_ciclo_paciente                 RENAME TO ix_tea_ciclo_paciente;
ALTER INDEX ux_objetivo_ciclo_orden_activo    RENAME TO ux_tea_objetivo_ciclo_orden_activo;
ALTER INDEX ux_objetivo_ciclo_banco_activo    RENAME TO ux_tea_objetivo_ciclo_banco_activo;
ALTER INDEX ix_objetivo_ciclo_ciclo           RENAME TO ix_tea_objetivo_ciclo_ciclo;
ALTER INDEX ix_evaluacion_objetivo            RENAME TO ix_tea_evaluacion_objetivo;
ALTER INDEX ix_nota_paciente                  RENAME TO ix_tea_nota_paciente;
ALTER INDEX ix_cita_fecha                     RENAME TO ix_tea_cita_fecha;
ALTER INDEX ix_cita_profesional_fecha         RENAME TO ix_tea_cita_profesional_fecha;
ALTER INDEX ix_cita_paciente                  RENAME TO ix_tea_cita_paciente;

-- Disparadores de inmutabilidad (siguen asociados a la tabla renombrada)
ALTER TRIGGER trg_sesion_inmutable     ON tea_sesion               RENAME TO trg_tea_sesion_inmutable;
ALTER TRIGGER trg_evaluacion_inmutable ON tea_evaluacion_objetivo  RENAME TO trg_tea_evaluacion_inmutable;
