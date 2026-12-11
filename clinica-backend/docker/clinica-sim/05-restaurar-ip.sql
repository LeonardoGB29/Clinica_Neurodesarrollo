-- Réplica LOCAL · deja los defaults *_ip* como en el DDL real (DEFAULT inet_client_addr()).
DO $$
DECLARE c record;
BEGIN
    FOR c IN SELECT table_name, column_name FROM information_schema.columns
             WHERE table_schema = 'sch_clinica' AND column_name LIKE '%\_ip%'
               AND column_default LIKE '%127.0.0.1%'
    LOOP
        EXECUTE format('ALTER TABLE sch_clinica.%I ALTER COLUMN %I SET DEFAULT inet_client_addr()',
                       c.table_name, c.column_name);
    END LOOP;
END $$;
