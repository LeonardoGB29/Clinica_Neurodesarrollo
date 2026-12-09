-- ============================================================================
--  Réplica LOCAL · paso previo a cargar datos
--  Los scripts de inicio de Postgres se ejecutan por socket Unix, donde inet_client_addr() es NULL, y las columnas
--  *_ipcreacion (NOT NULL DEFAULT inet_client_addr()) rechazarían cada INSERT. Se cambia el default a 127.0.0.1
--  solo durante la carga; 05-restaurar-ip.sql lo deja otra vez igual que en la BD real.
-- ============================================================================
DO $$
DECLARE c record;
BEGIN
    FOR c IN SELECT table_name, column_name FROM information_schema.columns
             WHERE table_schema = 'sch_clinica' AND column_default LIKE '%inet_client_addr()%'
    LOOP
        EXECUTE format('ALTER TABLE sch_clinica.%I ALTER COLUMN %I SET DEFAULT %L',
                       c.table_name, c.column_name, '127.0.0.1');
    END LOOP;
END $$;
