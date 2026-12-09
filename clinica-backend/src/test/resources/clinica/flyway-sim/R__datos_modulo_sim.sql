-- ============================================================================
--  Datos SINTÉTICOS del módulo (tablas tea_*) para probar la ficha de evolución con los pacientes y
--  profesionales de la réplica de la clínica (sch_clinica_datos.sql). Ninguno es real.
--
--  Usa los MISMOS códigos que la clínica: profesional_id = persona_cod ('900001'), paciente_id = persona_cod ('910001'),
--  que es lo que el login (profesionalId) y la agenda (patient.id) devuelven en modo clínica.
--
--  Es una migración repetible de Flyway (R__): se carga SOLO cuando spring.flyway.locations incluye esta carpeta
--  (réplica local con `docker compose --profile sim` y ClinicaFuenteIntegrationTest). No está en db/migration ni viaja
--  en el jar. Es idempotente: los profesionales y pacientes se actualizan (cambiar un nombre aquí basta); el resto, ON CONFLICT DO NOTHING.
--
--  Resumen (fechas relativas a hoy):
--    900001 dhuerta (TO): 910001 ciclo con 3 sesiones · 910002 ciclo sin sesiones (para registrar la primera)
--    900002 hcornejo  (TL): 910001 ciclo con 2 sesiones · 910003 ciclo con 1 sesión
--    900003 rtello   (PS): 910005 ciclo con 1 sesión
--    900004 gvaldivia   (TF): 910005 ciclo con 1 sesión
--    900007 fespinoza   (TO): NO está sembrado; se guarda al crear la primera ficha (igual que 910006-910008)
-- ============================================================================

INSERT INTO tea_profesional (id, nombres, iniciales, especialidad_id, colegio, nro_colegiatura, correo, usuario_id) VALUES
    ('900001', 'Lic. Daniela Huerta Llanos',   'DH', 'TO', 'CTMP', 'SIM-90001', 'dhuerta@ejemplo.invalid', NULL),
    ('900002', 'Lic. Hugo Cornejo Baldeon',     'HC', 'TL', 'CTMP', 'SIM-90002', 'hcornejo@ejemplo.invalid',  NULL),
    ('900003', 'Ps. Roxana Tello Arana',        'RT', 'PS', 'CPsP', 'SIM-90003', 'rtello@ejemplo.invalid',   NULL),
    ('900004', 'Lic. Gonzalo Valdivia Ortiz',   'GV', 'TF', 'CTMP', 'SIM-90004', 'gvaldivia@ejemplo.invalid',   NULL)
ON CONFLICT (id) DO UPDATE SET nombres = EXCLUDED.nombres, iniciales = EXCLUDED.iniciales, correo = EXCLUDED.correo;
-- 900007 (fespinoza) y los pacientes 910006-910008 NO se siembran a propósito: se guardan en tea_profesional / tea_paciente
-- recién al crear la ficha (abrir el primer ciclo), que es lo que se prueba con ellos.

-- Mismo formato de nombre y número de historia que devuelve la agenda de la clínica.
INSERT INTO tea_paciente (id, nro_historia, nombres, iniciales, fecha_nac, sexo, diagnosticos,
                          apoderado_nombre, apoderado_relacion, apoderado_telefono, cobertura, colegio) VALUES
    ('910001', '5001', 'CHIRINOS LUNA, VALENTINA', 'VC', DATE '2019-05-14', 'F',
     ARRAY['TEA nivel 1 (CIE-11 6A02.0)'],                              'Patricia Chirinos Vega',     'Madre', '900 000 001', 'PARTICULAR', 'I.E. Ficticia 1 · 1.er grado'),
    ('910002', '5002', 'BARRIOS, CAMILA', 'CB', DATE '2018-11-02', 'F',
     ARRAY['TEA nivel 2 (CIE-11 6A02.1)', 'TDAH presentación combinada (CIE-11 6A05.2)'], 'Marco Barrios Soto',   'Padre', '900 000 002', 'PARTICULAR', 'I.E. Ficticia 2 · 2.º grado'),
    ('910003', '5003', 'ZAVALA NINA, THIAGO', 'TZ', DATE '2020-02-21', 'M',
     ARRAY['Trastorno del desarrollo del lenguaje (CIE-11 6A01.2)'],    'Sonia Nina Gamarra',     'Madre', '900 000 003', 'PARTICULAR', 'Jardín Ficticio · 5 años'),
    ('910005', '5005', 'LEON PINEDO, LUCIANA', 'LL', DATE '2019-12-09', 'F',
     ARRAY['TEA nivel 1 (CIE-11 6A02.0)', 'Trastorno del desarrollo de la coordinación (CIE-11 6A04)'], 'Mario Pinedo Cueva', 'Padre', '900 000 005', 'PARTICULAR', 'I.E. Ficticia 1 · 1.er grado')
ON CONFLICT (id) DO UPDATE SET nombres = EXCLUDED.nombres, iniciales = EXCLUDED.iniciales, fecha_nac = EXCLUDED.fecha_nac, sexo = EXCLUDED.sexo,
    apoderado_nombre = EXCLUDED.apoderado_nombre, apoderado_telefono = EXCLUDED.apoderado_telefono;

-- ---------------------------------------------------------------------------
-- Ciclos abiertos (sesion_actual = sesiones registradas + 1)
-- ---------------------------------------------------------------------------
INSERT INTO tea_ciclo (id, paciente_id, especialidad_id, profesional_id, fecha_inicio, total_sesiones, sesion_actual, frecuencia, max_objetivos, estado) VALUES
    ('sim-cic-TO-910001', '910001', 'TO', '900001', CURRENT_DATE - 21, 12, 4, '1 sesión / semana', 3, 'ABIERTO'),
    ('sim-cic-TO-910002', '910002', 'TO', '900001', CURRENT_DATE,      12, 1, '1 sesión / semana', 3, 'ABIERTO'),
    ('sim-cic-TL-910001', '910001', 'TL', '900002', CURRENT_DATE - 14, 12, 3, '1 sesión / semana', 3, 'ABIERTO'),
    ('sim-cic-TL-910003', '910003', 'TL', '900002', CURRENT_DATE - 7,  12, 2, '1 sesión / semana', 3, 'ABIERTO'),
    ('sim-cic-PS-910005', '910005', 'PS', '900003', CURRENT_DATE - 7,  12, 2, '1 sesión / semana', 3, 'ABIERTO'),
    ('sim-cic-TF-910005', '910005', 'TF', '900004', CURRENT_DATE - 7,  12, 2, '1 sesión / semana', 3, 'ABIERTO')
ON CONFLICT DO NOTHING;

INSERT INTO tea_objetivo_ciclo (id, ciclo_id, banco_objetivo_id, linea_base, meta, sesion_inicio, orden) VALUES
    ('sim-obj-1', 'sim-cic-TO-910001', 'to-001', 10, 80, 1, 1),
    ('sim-obj-2', 'sim-cic-TO-910001', 'to-002', 20, 70, 1, 2),
    ('sim-obj-3', 'sim-cic-TO-910002', 'to-003', 15, 75, 1, 1),
    ('sim-obj-4', 'sim-cic-TL-910001', 'tl-001', 20, 75, 1, 1),
    ('sim-obj-5', 'sim-cic-TL-910003', 'tl-002', 10, 60, 1, 1),
    ('sim-obj-6', 'sim-cic-PS-910005', 'ps-001', 25, 80, 1, 1),
    ('sim-obj-7', 'sim-cic-TF-910005', 'tf-001', 20, 70, 1, 1)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- Sesiones ya registradas (inmutables) y sus evaluaciones
-- ---------------------------------------------------------------------------
INSERT INTO tea_sesion (ciclo_id, numero, fecha, profesional_id, actividad, logro, observaciones) VALUES
    ('sim-cic-TO-910001', 1, CURRENT_DATE - 21, '900001', 'Evaluación de línea base de la prensión con pinzas de ropa y plastilina.',
     'Logra pinza digital inferior; la pinza trípode aparece solo con guía física.', 'Baja tolerancia a la frustración al corregir el agarre.'),
    ('sim-cic-TO-910001', 2, CURRENT_DATE - 14, '900001', 'Uso de adaptador triangular en el lápiz y trazos verticales en pizarra.',
     'Pinza trípode con guía parcial en 4 de 10 intentos.', 'Continuar con el adaptador en casa.'),
    ('sim-cic-TO-910001', 3, CURRENT_DATE - 7,  '900001', 'Trazos con lápiz adaptado y abotonado en tablero.',
     'Pinza trípode independiente en 5 de 10 intentos.', NULL),
    ('sim-cic-TL-910001', 1, CURRENT_DATE - 14, '900002', 'Muestra de lenguaje espontáneo en juego simbólico.',
     'Enunciados de 2 palabras en promedio.', 'Introducir pictogramas para las preguntas.'),
    ('sim-cic-TL-910001', 2, CURRENT_DATE - 7,  '900002', 'Preguntas con láminas y juego de cocina.',
     'Responde ¿qué? con apoyo gestual en 5 de 10 intentos.', NULL),
    ('sim-cic-TL-910003', 1, CURRENT_DATE - 7,  '900002', 'Denominación de objetos cotidianos con láminas.',
     'Nombra 6 de 10 objetos con apoyo fonético.', NULL),
    ('sim-cic-PS-910005', 1, CURRENT_DATE - 7,  '900003', 'Identificación de emociones con tarjetas y juego de roles.',
     'Reconoce alegría y tristeza en 6 de 10 ocasiones.', 'Coordinar estrategias de regulación con Terapia Ocupacional.'),
    ('sim-cic-TF-910005', 1, CURRENT_DATE - 7,  '900004', 'Circuito de equilibrio y saltos bipodales.',
     'Mantiene equilibrio unipodal 3 segundos.', NULL)
ON CONFLICT DO NOTHING;

INSERT INTO tea_evaluacion_objetivo (sesion_id, objetivo_ciclo_id, aciertos, intentos)
SELECT s.id, v.objetivo, v.aciertos, v.intentos
FROM (VALUES
    ('sim-cic-TO-910001', 1, 'sim-obj-1', 2, 10), ('sim-cic-TO-910001', 1, 'sim-obj-2', 3, 10),
    ('sim-cic-TO-910001', 2, 'sim-obj-1', 4, 10), ('sim-cic-TO-910001', 2, 'sim-obj-2', 4, 10),
    ('sim-cic-TO-910001', 3, 'sim-obj-1', 5, 10), ('sim-cic-TO-910001', 3, 'sim-obj-2', 5, 10),
    ('sim-cic-TL-910001', 1, 'sim-obj-4', 2, 10), ('sim-cic-TL-910001', 2, 'sim-obj-4', 5, 10),
    ('sim-cic-TL-910003', 1, 'sim-obj-5', 6, 10),
    ('sim-cic-PS-910005', 1, 'sim-obj-6', 6, 10),
    ('sim-cic-TF-910005', 1, 'sim-obj-7', 3, 10)
) AS v(ciclo, numero, objetivo, aciertos, intentos)
JOIN tea_sesion s ON s.ciclo_id = v.ciclo AND s.numero = v.numero
ON CONFLICT DO NOTHING;
