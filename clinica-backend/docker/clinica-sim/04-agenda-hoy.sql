-- ============================================================================
--  Réplica LOCAL de la BD de la clínica · sesiones relativas a la fecha de hoy
--  (se ejecuta al crear el contenedor, después del esquema y de los datos de las pruebas,
--   que son los mismos archivos de las pruebas automáticas).
--
--  Datos SINTÉTICOS: ninguno es real. Contraseña de todas las cuentas: clinic2026
--     dhuerta (122 TO) · hcornejo (119 TL) · rtello (96 PS) · gvaldivia (116 TF) · fespinoza (122 TO)
--     klanda (esp. 100, no admitida) · sinesp (sin especialidad)  -> estas dos deben dar 401
--  Las sesiones de Psicología van en tbl_psicologia_serv_sesion, como en la BD real.
-- ============================================================================

-- Tratamiento extra para gvaldivia (Terapia Física) con el paciente 910005.
INSERT INTO sch_clinica.tbl_tratamiento
    (tratamiento_cod, tratamiento_paciente_cod, tratamiento_nrosesion, tratamiento_area_cod, tratamiento_area_estado,
     tratamiento_pacod, tratamiento_emcod, tratamiento_rmseguscod) VALUES
    (1006, 910005, 10, 1, 1, 900004, 116, NULL);

-- asistencia: 0 pendiente, 1 atendida, 2 cancelada.  Hora = hoy + hh:mm
INSERT INTO sch_clinica.tbl_tratamiento_sesion
    (tratamiento_sesion_cod, tratamiento_sesion_tcod, tratamiento_sesion_fprogramada, tratamiento_sesion_duracion,
     tratamiento_sesion_pacod, tratamiento_sesion_emcod, tratamiento_sesion_estado, tratamiento_sesion_asistencia) VALUES
    -- dhuerta · hoy (1001 = con receta/orden/SEGUS/negociación; 1002 = sin receta)
    (30001, 1001, CURRENT_DATE + TIME '08:00', 30, 900001, 122, 0, 1),
    (30002, 1002, CURRENT_DATE + TIME '08:30', 30, 900001, 122, 0, 1),
    (30003, 1001, CURRENT_DATE + TIME '09:30', 30, 900001, 122, 0, 0),
    (30004, 1002, CURRENT_DATE + TIME '10:15', 30, 900001, 122, 0, 0),
    (30005, 1001, CURRENT_DATE + TIME '11:00', 30, 900001, 122, 0, 2),
    (30006, 1002, CURRENT_DATE + TIME '15:00', 30, 900001, 122, 0, 0),
    -- dhuerta · mañana y pasado
    (30007, 1001, CURRENT_DATE + 1 + TIME '08:00', 30, 900001, 122, 0, 0),
    (30008, 1002, CURRENT_DATE + 1 + TIME '09:00', 30, 900001, 122, 0, 0),
    (30009, 1001, CURRENT_DATE + 2 + TIME '10:00', 30, 900001, 122, 0, 0),
    -- otros profesionales · hoy
    (30010, 1003, CURRENT_DATE + TIME '09:00', 30, 900002, 119, 0, 0),   -- hcornejo (Terapia de Lenguaje)
    (30012, 1006, CURRENT_DATE + TIME '08:00', 30, 900004, 116, 0, 0),   -- gvaldivia (Terapia Física)
    (30013, 1006, CURRENT_DATE + TIME '08:30', 30, 900004, 116, 0, 1);

-- fespinoza (TO) · hoy: sus pacientes aún NO están en las tablas del módulo (tea_paciente). Al ver esta agenda, la API los copia
-- desde la clínica (ver 03-datos.sql, tratamientos 1007-1008). 910006 no tiene fecha de nacimiento ni sexo reconocible;
-- 910007 tiene apoderado y cobertura. 910008 y 910009 no están en ninguna agenda: sirven para probar la ficha "fuera de agenda".
INSERT INTO sch_clinica.tbl_tratamiento_sesion
    (tratamiento_sesion_cod, tratamiento_sesion_tcod, tratamiento_sesion_fprogramada, tratamiento_sesion_duracion,
     tratamiento_sesion_pacod, tratamiento_sesion_emcod, tratamiento_sesion_estado, tratamiento_sesion_asistencia) VALUES
    (30014, 1007, CURRENT_DATE + TIME '09:00', 30, 900007, 122, 0, 0),
    (30015, 1008, CURRENT_DATE + TIME '10:00', 30, 900007, 122, 0, 0);

-- rtello (Psicología) · hoy
INSERT INTO sch_clinica.tbl_psicologia_serv_sesion
    (psicologia_serv_sesion_cod, psicologia_serv_sesion_pscod, psicologia_serv_sesion_fprogramada,
     psicologia_serv_sesion_duracion, psicologia_serv_sesion_pacod, psicologia_serv_sesion_emcod,
     psicologia_serv_sesion_asistencia) VALUES
    (30011, 1005, CURRENT_DATE + TIME '10:00', 30, 900003, 96, 0);
