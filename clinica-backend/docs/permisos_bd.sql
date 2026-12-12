-- ============================================================================
--  Cuenta y permisos de la API del módulo TEA en la BD de la clínica (PostgreSQL 9.1)
--
--  Lo ejecuta el DBA UNA sola vez, ANTES de crear las tablas (docs/tea_clinica_esquema.sql), conectado a la BD de la
--  clínica con un superusuario:
--      psql -h HOST -p PUERTO -U usuario_admin -d nombre_de_la_bd -f permisos_bd.sql
--  Antes de ejecutarlo, reemplazar nombre_de_la_bd por el de la BD y CAMBIAR_ESTA_CLAVE por la clave de la cuenta
--  (la misma que irá en DB_PASSWORD del .env). Si la cuenta ya existe, omitir el CREATE ROLE.
--
--  Resultado, para la cuenta tea_app (DB_USER del .env):
--    sch_clinica  (tablas tbl_* de la clínica)  -> SOLO LECTURA (SELECT). No puede insertar, modificar ni borrar.
--    tea_clinica  (tablas tea_* del módulo)     -> LECTURA Y ESCRITURA. Es su dueña, así que también puede ejecutar
--                                                  docs/tea_clinica_esquema.sql, que crea las tablas.
--  Todo con UNA conexión: la API se conecta a la BD con esta cuenta y el esquema por defecto es tea_clinica.
-- ============================================================================

CREATE ROLE tea_app LOGIN PASSWORD 'CAMBIAR_ESTA_CLAVE';
GRANT CONNECT ON DATABASE nombre_de_la_bd TO tea_app;

-- Esquema del módulo: lo crea el DBA y queda a nombre de tea_app (tea_clinica_esquema.sql lo llena de tablas tea_*).
CREATE SCHEMA tea_clinica AUTHORIZATION tea_app;

-- La clínica: solo lectura. (Las consultas de la API usan estas tablas: tbl_usuario, tbl_persona, tbl_paciente,
-- tbl_tratamiento, tbl_tratamiento_sesion, etc.)
GRANT USAGE ON SCHEMA sch_clinica TO tea_app;
GRANT SELECT ON ALL TABLES IN SCHEMA sch_clinica TO tea_app;

-- ----------------------------------------------------------------------------
--  Solo si las tablas las va a crear OTRA cuenta (no tea_app): después de crearlas, correr además
--      GRANT USAGE ON SCHEMA tea_clinica TO tea_app;
--      GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA tea_clinica TO tea_app;
--      GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA tea_clinica TO tea_app;
--  (y crear el esquema sin AUTHORIZATION tea_app).
-- ----------------------------------------------------------------------------
