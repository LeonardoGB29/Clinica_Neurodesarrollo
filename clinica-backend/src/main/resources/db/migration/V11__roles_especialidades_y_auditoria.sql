INSERT INTO tea_especialidad (id, nombre, nombre_corto, colegio_profesional, color, orden) VALUES
    ('CO', 'Terapia Conductual',     'T. Conductual',  'CPsP', '#C2185B', 3),
    ('AP', 'Terapia de Aprendizaje', 'T. Aprendizaje', 'CPsP', '#7F9A1C', 4);

UPDATE tea_profesional     SET especialidad_id = 'AP' WHERE especialidad_id = 'PS';
UPDATE tea_profesional     SET especialidad_id = 'CO' WHERE especialidad_id = 'TF';
UPDATE tea_profesional     SET colegio = 'CPsP'       WHERE especialidad_id IN ('CO', 'AP');
UPDATE tea_banco_objetivo  SET especialidad_id = 'AP' WHERE especialidad_id = 'PS';
UPDATE tea_banco_objetivo  SET especialidad_id = 'CO' WHERE especialidad_id = 'TF';
UPDATE tea_ciclo           SET especialidad_id = 'AP' WHERE especialidad_id = 'PS';
UPDATE tea_ciclo           SET especialidad_id = 'CO' WHERE especialidad_id = 'TF';
UPDATE tea_nota_compartida SET especialidad_id = 'AP' WHERE especialidad_id = 'PS';
UPDATE tea_nota_compartida SET especialidad_id = 'CO' WHERE especialidad_id = 'TF';
UPDATE tea_cita            SET especialidad_id = 'AP' WHERE especialidad_id = 'PS';
UPDATE tea_cita            SET especialidad_id = 'CO' WHERE especialidad_id = 'TF';
DELETE FROM tea_especialidad WHERE id IN ('PS', 'TF');

ALTER TABLE tea_usuario DROP CONSTRAINT usuario_rol_check;
UPDATE tea_usuario SET rol = 'TERAPEUTA' WHERE rol = 'PSICOLOGO';
UPDATE tea_usuario SET rol = 'NEUROPEDIATRA', nombre_usuario = 'neuropediatra' WHERE rol = 'COORDINADOR';
UPDATE tea_usuario SET rol = 'ADMIN' WHERE rol = 'SISTEMAS';
ALTER TABLE tea_usuario ADD CONSTRAINT tea_usuario_rol_check CHECK (rol IN ('TERAPEUTA', 'NEUROPEDIATRA', 'ADMIN'));

DROP TABLE tea_paciente_aud, tea_profesional_aud, tea_banco_objetivo_aud, tea_ciclo_aud, tea_objetivo_ciclo_aud,
    tea_paso_objetivo_aud, tea_sesion_aud, tea_evaluacion_objetivo_aud, tea_evaluacion_paso_aud, tea_resultado_gas_aud,
    tea_nota_compartida_aud;
DROP TABLE tea_revision;
DROP FUNCTION fn_auditoria_inmutable();

ALTER TABLE tea_banco_objetivo
    ADD COLUMN creado_usuario VARCHAR(60), ADD COLUMN creado_ip VARCHAR(45),
    ADD COLUMN modificado_en TIMESTAMPTZ, ADD COLUMN modificado_usuario VARCHAR(60), ADD COLUMN modificado_ip VARCHAR(45);
ALTER TABLE tea_ciclo
    ADD COLUMN creado_usuario VARCHAR(60), ADD COLUMN creado_ip VARCHAR(45),
    ADD COLUMN modificado_en TIMESTAMPTZ, ADD COLUMN modificado_usuario VARCHAR(60), ADD COLUMN modificado_ip VARCHAR(45);
ALTER TABLE tea_objetivo_ciclo
    ADD COLUMN creado_usuario VARCHAR(60), ADD COLUMN creado_ip VARCHAR(45),
    ADD COLUMN modificado_en TIMESTAMPTZ, ADD COLUMN modificado_usuario VARCHAR(60), ADD COLUMN modificado_ip VARCHAR(45);
ALTER TABLE tea_paso_objetivo
    ADD COLUMN creado_usuario VARCHAR(60), ADD COLUMN creado_ip VARCHAR(45),
    ADD COLUMN modificado_en TIMESTAMPTZ, ADD COLUMN modificado_usuario VARCHAR(60), ADD COLUMN modificado_ip VARCHAR(45);
ALTER TABLE tea_sesion
    ADD COLUMN creado_usuario VARCHAR(60), ADD COLUMN creado_ip VARCHAR(45),
    ADD COLUMN modificado_en TIMESTAMPTZ, ADD COLUMN modificado_usuario VARCHAR(60), ADD COLUMN modificado_ip VARCHAR(45);
ALTER TABLE tea_resultado_gas
    ADD COLUMN creado_usuario VARCHAR(60), ADD COLUMN creado_ip VARCHAR(45),
    ADD COLUMN modificado_en TIMESTAMPTZ, ADD COLUMN modificado_usuario VARCHAR(60), ADD COLUMN modificado_ip VARCHAR(45);
ALTER TABLE tea_nota_compartida
    ADD COLUMN creado_usuario VARCHAR(60), ADD COLUMN creado_ip VARCHAR(45),
    ADD COLUMN modificado_en TIMESTAMPTZ, ADD COLUMN modificado_usuario VARCHAR(60), ADD COLUMN modificado_ip VARCHAR(45);
