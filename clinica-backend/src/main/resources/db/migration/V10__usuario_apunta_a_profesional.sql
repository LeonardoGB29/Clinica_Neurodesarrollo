-- El vínculo usuario-profesional pasa a tea_usuario (profesional_id). Así tea_profesional ya no depende de
-- tea_usuario, que solo existe en el modo local: con la BD de la clínica no se crean tea_usuario ni tea_cita.

ALTER TABLE tea_usuario ADD COLUMN profesional_id VARCHAR(40) UNIQUE REFERENCES tea_profesional (id);

UPDATE tea_usuario u
SET profesional_id = p.id
FROM tea_profesional p
WHERE p.usuario_id = u.id;

ALTER TABLE tea_profesional DROP COLUMN usuario_id;
ALTER TABLE tea_profesional_aud DROP COLUMN usuario_id;
