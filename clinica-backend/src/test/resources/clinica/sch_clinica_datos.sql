-- Datos SINTETICOS (ninguno es real) para probar login y agenda contra el esquema sch_clinica.
-- Contrasena de todas las cuentas: clinic2026 (se guarda como MD5 hexadecimal, igual que la clinica).
--
-- Profesionales (persona_cod / cuenta / especialidad):
--   900001 dhuerta    HUERTA LLANOS, DANIELA      122 Terapia Ocupacional
--   900002 hcornejo   CORNEJO BALDEON, HUGO       119 Terapia de Lenguaje
--   900003 rtello     TELLO ARANA, ROXANA           96 Psicologia
--   900004 gvaldivia  VALDIVIA ORTIZ, GONZALO     116 Terapia Fisica (NO admitida)
--   900005 klanda     LANDA PORRAS, KEVIN         100 Medicina General (NO admitida)
--   900006 sinesp     SIN ESPECIALIDAD            (sin fila en profatencion_espmedica)
--   900007 fespinoza  ESPINOZA, FIORELLA          122 (apellido materno NULL)
--   900008 nrivas     RIVAS MOLINA, NATALIA        72 Neurologia pediatrica (superusuario)
--   900009 procesos   PROCESOS, AREA              (sin especialidad; ADMIN por APP_CLINICA_CUENTAS_ADMIN)
--   900010 pmorales   MORALES PAZ, PEDRO            96 Psicologia (sin Conductual/Aprendizaje asignada)

INSERT INTO sch_clinica.tbl_espprofatencion (espprofatencion_cod, espprofatencion_dsc) VALUES
    (96,  'PSICOLOGIA'),
    (100, 'MEDICINA GENERAL'),
    (116, 'TERAPIA FÍSICA EN AFECCIONES MUSCULOESQUELÉTICAS'),
    (119, 'TERAPIA DE LENGUAJE'),
    (122, 'TERAPIA OCUPACIONAL'),
    (72,  'NEUROLOGIA PEDIATRICA');

INSERT INTO sch_clinica.tbl_persona (persona_cod, persona_apep, persona_apem, persona_nmb1, persona_fecnac, persona_sexo, persona_cel, persona_tel) VALUES
    (900001, 'HUERTA', 'LLANOS', 'DANIELA', NULL, NULL, NULL, NULL),
    (900002, 'CORNEJO', 'BALDEON', 'HUGO', NULL, NULL, NULL, NULL),
    (900003, 'TELLO', 'ARANA', 'ROXANA', NULL, NULL, NULL, NULL),
    (900004, 'VALDIVIA', 'ORTIZ', 'GONZALO', NULL, NULL, NULL, NULL),
    (900005, 'LANDA', 'PORRAS', 'KEVIN', NULL, NULL, NULL, NULL),
    (900006, 'SIN', 'ESPECIALIDAD', 'USUARIO', NULL, NULL, NULL, NULL),
    (900007, 'ESPINOZA', NULL, 'FIORELLA', NULL, NULL, NULL, NULL),
    (900008, 'RIVAS', 'MOLINA', 'NATALIA', NULL, NULL, NULL, NULL),
    (900009, 'PROCESOS', NULL, 'AREA', NULL, NULL, NULL, NULL),
    (900010, 'MORALES', 'PAZ', 'PEDRO', NULL, NULL, NULL, NULL),
    -- pacientes (910006: sin fecha de nacimiento y con un código de sexo no reconocible, como puede pasar en la clínica)
    (910001, 'CHIRINOS', 'LUNA', 'VALENTINA', DATE '2019-05-14', 'F', NULL, NULL),
    (910002, 'BARRIOS', NULL, 'CAMILA', DATE '2018-11-02', 'F', NULL, NULL),
    (910003, 'ZAVALA', 'NINA', 'THIAGO', DATE '2020-02-21', 'M', NULL, NULL),
    (910004, 'ORELLANA', 'SUAREZ', 'SEBASTIAN', DATE '2017-08-30', 'M', NULL, NULL),
    (910005, 'LEON', 'PINEDO', 'LUCIANA', DATE '2019-12-09', 'F', NULL, NULL),
    (910006, 'BUSTAMANTE', 'QUIROZ', 'ABIGAIL', NULL, 'X', NULL, NULL),
    (910007, 'ROMERO', 'CASTRO', 'BENJAMIN', DATE '2021-03-18', 'M', NULL, NULL),
    (910008, 'MEDINA', 'ALVA', 'JOAQUIN', DATE '2020-07-07', 'M', NULL, NULL),
    (910009, 'PACHECO', 'SOLIS', 'MIA', DATE '2020-01-05', 'F', NULL, NULL),
    (910011, 'VILCA', 'RAMOS', 'EMILIA', DATE '2019-05-10', 'F', NULL, NULL),
    (910012, NULL, NULL, '', NULL, NULL, NULL, NULL),   -- sin nombre ni apellidos
    -- apoderados (los datos de contacto son inventados; 930001 solo celular, 930002 solo teléfono fijo, 930003 ninguno)
    (930001, 'CHIRINOS', 'VEGA', 'PATRICIA', NULL, 'F', '900 000 001', ''),
    (930002, 'BARRIOS', 'SOTO', 'MARCO', NULL, 'M', '',            '014 000 002'),
    (930003, 'QUIROZ', 'MEZA', 'CLAUDIA', NULL, 'F', '',            NULL),
    (930004, 'ROMERO', 'NAVARRO', 'LUCIA', NULL, 'F', '900 000 004', '014 000 004');

INSERT INTO sch_clinica.tbl_usuario (usuario_cuenta, usuario_pass, usuario_persona_cod) VALUES
    ('dhuerta', md5('clinic2026'), 900001),
    ('hcornejo', md5('clinic2026'), 900002),
    ('rtello', md5('clinic2026'), 900003),
    ('gvaldivia', md5('clinic2026'), 900004),
    ('klanda', md5('clinic2026'), 900005),
    ('sinesp', md5('clinic2026'), 900006),
    ('fespinoza', md5('clinic2026'), 900007),
    ('nrivas', md5('clinic2026'), 900008),
    ('procesos', md5('clinic2026'), 900009),
    ('pmorales', md5('clinic2026'), 900010);

INSERT INTO sch_clinica.tbl_profatencion_espmedica (profatencion_espmedica_pacod, profatencion_espmedica_emcod) VALUES
    (900001, 122), (900002, 119), (900003, 96), (900004, 116), (900005, 100), (900007, 122), (900008, 72), (900010, 96);

INSERT INTO sch_clinica.tbl_paciente (paciente_cod, paciente_hstclinica_cod, paciente_apoderado) VALUES
    (910001, 5001, 930001), (910002, 5002, 930002), (910003, 5003, NULL), (910004, 5004, NULL), (910005, 5005, NULL),
    (910006, 5006, 930003), (910007, 5007, 930004), (910008, 5008, NULL), (910009, 5009, NULL), (910011, 5011, NULL),
    (910012, NULL, NULL), (910013, NULL, NULL);   -- datos malos: sin HC; 910013 no está en tbl_persona

-- Receta -> orden -> negociacion y procedimiento SEGUS (solo el paciente 910001 tiene la cadena completa).
INSERT INTO sch_clinica.tbl_negociacionprecio (negociacionprecio_cod, negociacionprecio_dsc, negociacionprecio_factor_cod, negociacionprecio_aseguradora_cod)
VALUES (5001, 'PARTICULAR', 1, 1);

INSERT INTO sch_clinica.tbl_segus_det (segus_det_cod, segus_det_tdcod, segus_det_tditem, segus_det_dsc, segus_det_identificador)
VALUES (6001, 1, 1, 'TRATAMIENTO SIMULTÁNEO CON TRES O MÁS AGENTES FÍSICOS', '340106');

INSERT INTO sch_clinica.tbl_ordatencion (ordatencion_cod, ordatencion_paciente_cod, ordatencion_tpaciente_cod, ordatencion_negprc_emp_aseg_ncod)
VALUES (9001, 910001, 1, 5001);

INSERT INTO sch_clinica.tbl_recetamed (recetamed_cod, recetamed_ordatenciondet_cod) VALUES (8001, 9001);

INSERT INTO sch_clinica.tbl_recetamedsegus (recetamedsegus_cod, recetamedsegus_segus_cod, recetamedsegus_segus_item, recetamedsegus_rmcod, recetamedsegus_segusdet_cod)
VALUES (7001, 1, 1, 8001, 6001);

-- Tratamientos (pacod = profesional, emcod = especialidad)
INSERT INTO sch_clinica.tbl_tratamiento
    (tratamiento_cod, tratamiento_paciente_cod, tratamiento_nrosesion, tratamiento_area_cod, tratamiento_area_estado,
     tratamiento_pacod, tratamiento_emcod, tratamiento_rmseguscod) VALUES
    (1001, 910001, 10, 1, 1, 900001, 122, 7001),   -- dhuerta, con receta/orden/SEGUS/negociacion
    (1002, 910002, 10, 1, 1, 900001, 122, NULL),   -- dhuerta, SIN receta (LEFT JOIN: la sesion no debe desaparecer)
    (1003, 910003, 10, 1, 1, 900002, 119, NULL),   -- hcornejo (otro profesional)
    (1004, 910004, 10, 1, 1, 900001, 100, NULL),   -- dhuerta pero especialidad 100 (fuera del modulo)
    (1005, 910005, 10, 1, 1, 900003, 96,  NULL),   -- rtello (Psicologia)
    -- Pacientes de fespinoza (TO) que aún NO están en el módulo (tea_paciente). 910006 y 910007 aparecen en su agenda del 2026-12-03
    -- (se copian al verla); 910008 y 910009 no están en ninguna agenda.
    (1007, 910006, 10, 1, 1, 900007, 122, NULL),   -- sin fecha de nacimiento ni sexo reconocible
    (1008, 910007, 10, 1, 1, 900007, 122, 7001),   -- con cadena de receta -> cobertura "PARTICULAR"
    (1009, 910008, 10, 1, 1, 900007, 122, NULL),   -- fuera de toda agenda: ficha rechazada no deja nada guardado
    (1010, 910009, 10, 1, 1, 900007, 122, NULL);   -- fuera de toda agenda: su ficha se crea al abrir el primer ciclo
-- 910004 solo tiene el tratamiento 1004 (especialidad 100, fuera del programa): no se puede abrir su ficha.

-- Sesiones. asistencia: 0 pendiente, 1 asistio, 2 cancelada/reprogramada.
INSERT INTO sch_clinica.tbl_tratamiento_sesion
    (tratamiento_sesion_cod, tratamiento_sesion_tcod, tratamiento_sesion_fprogramada, tratamiento_sesion_duracion,
     tratamiento_sesion_pacod, tratamiento_sesion_emcod, tratamiento_sesion_estado, tratamiento_sesion_asistencia) VALUES
    (20001, 1001, TIMESTAMP '2026-12-01 08:00:00', 30, 900001, 122, 0, 0),
    (20002, 1002, TIMESTAMP '2026-12-01 08:30:00', 30, 900001, 122, 0, 2),
    (20003, 1001, TIMESTAMP '2026-12-01 09:30:00', 30, 900001, 122, 0, 1),
    (20004, 1002, TIMESTAMP '2026-12-01 23:30:00', 30, 900001, 122, 0, 0),   -- borde: fin del dia
    (20005, 1001, TIMESTAMP '2026-12-02 00:00:00', 30, 900001, 122, 0, 0),   -- borde: dia siguiente (no es del 01)
    (20006, 1001, TIMESTAMP '2026-11-30 23:30:00', 30, 900001, 122, 0, 1),   -- borde: dia anterior
    (20007, 1001, TIMESTAMP '2026-12-15 10:00:00', 30, 900001, 122, 0, 0),
    (20008, 1002, TIMESTAMP '2026-12-15 11:00:00', 30, 900001, 122, 0, 0),
    (20009, 1003, TIMESTAMP '2026-12-01 08:00:00', 30, 900002, 119, 0, 0),   -- de hcornejo
    (20010, 1004, TIMESTAMP '2026-12-01 10:00:00', 30, 900001, 100, 0, 0),   -- dhuerta, especialidad 100: no se muestra
    -- fespinoza: agenda del 2026-12-03 con pacientes que todavía no están en el módulo (910006 dos veces: se copia una sola)
    (20012, 1007, TIMESTAMP '2026-12-03 09:00:00', 30, 900007, 122, 0, 0),
    (20013, 1008, TIMESTAMP '2026-12-03 10:00:00', 30, 900007, 122, 0, 0),
    (20014, 1007, TIMESTAMP '2026-12-03 11:00:00', 30, 900007, 122, 0, 1);

-- Psicología (rtello): sus sesiones van en tablas propias. oacod 0 = sin orden de atención.
INSERT INTO sch_clinica.tbl_psicologia_serv
    (psicologia_serv_cod, psicologia_serv_paciente_cod, psicologia_serv_oacod, psicologia_serv_tarifariocod,
     psicologia_serv_tarifarioitem)
    SELECT 1005, tratamiento_paciente_cod, 0, 0, 0 FROM sch_clinica.tbl_tratamiento WHERE tratamiento_cod = 1005;

-- 910011 solo tiene servicio de Psicología (ningún tratamiento), con orden de atención y procedimiento SEGUS.
INSERT INTO sch_clinica.tbl_psicologia_serv
    (psicologia_serv_cod, psicologia_serv_paciente_cod, psicologia_serv_oacod, psicologia_serv_tarifariocod,
     psicologia_serv_tarifarioitem) VALUES
    (1011, 910011, 9001, 1, 1), (1012, 910012, 0, 0, 0), (1013, 910013, 0, 0, 0);

INSERT INTO sch_clinica.tbl_psicologia_serv_sesion
    (psicologia_serv_sesion_cod, psicologia_serv_sesion_pscod, psicologia_serv_sesion_fprogramada,
     psicologia_serv_sesion_duracion, psicologia_serv_sesion_pacod, psicologia_serv_sesion_emcod,
     psicologia_serv_sesion_asistencia) VALUES
    (20011, 1005, TIMESTAMP '2026-12-01 11:00:00', 30, 900003, 96, 0),
    (20015, 1011, TIMESTAMP '2026-12-08 11:00:00', 30, 900003, 96, 0),
    (20016, 1012, TIMESTAMP '2026-12-15 09:00:00', 30, 900003, 96, 0),
    (20017, 1013, TIMESTAMP '2026-12-15 10:00:00', 30, 900003, 96, 0),
    (20018, 1011, TIMESTAMP '2026-12-15 11:00:00', 30, 900003, 96, 0);
