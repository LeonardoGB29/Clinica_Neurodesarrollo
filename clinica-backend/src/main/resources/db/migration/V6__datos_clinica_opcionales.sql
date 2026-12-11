-- ============================================================================
--  V6 – Datos que la clínica puede no tener
--  Al crear la ficha de un paciente (primer ciclo) el módulo copia sus datos desde la base de la clínica, donde la fecha
--  de nacimiento y el sexo pueden faltar o venir con códigos no reconocibles; y los profesionales de la clínica no
--  tienen número de colegiatura. Antes se exigían y eso impedía crear la ficha.
--  UNIQUE (colegio, nro_colegiatura) sigue valiendo: PostgreSQL no considera iguales a los NULL.
-- ============================================================================
ALTER TABLE tea_paciente    ALTER COLUMN fecha_nac       DROP NOT NULL;
ALTER TABLE tea_paciente    ALTER COLUMN sexo            DROP NOT NULL;   -- CHECK (sexo IN ('M','F')) admite NULL
ALTER TABLE tea_profesional ALTER COLUMN nro_colegiatura DROP NOT NULL;
