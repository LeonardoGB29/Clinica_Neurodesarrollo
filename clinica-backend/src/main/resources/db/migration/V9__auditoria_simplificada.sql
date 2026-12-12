-- La auditoría de versiones conserva solo usuario, IP y fecha de cada cambio (la fecha de la primera versión de un
-- registro es la de creación y la de la última, la de modificación). Se eliminan rol, profesional, navegador,
-- método, ruta, el id de usuario y las entidades tocadas por cada revisión.

-- Sus disparadores de inmutabilidad se eliminan junto con la tabla.
DROP TABLE tea_revision_entidad;

DROP INDEX ix_tea_revision_usuario;

ALTER TABLE tea_revision
    DROP COLUMN usuario_id,
    DROP COLUMN rol,
    DROP COLUMN profesional_id,
    DROP COLUMN user_agent,
    DROP COLUMN metodo,
    DROP COLUMN ruta;
