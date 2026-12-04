-- ============================================================================
--  V3 – Agenda de citas
--  Citas programadas por profesional: alimentan la pantalla inicial (agenda)
--  del front, que muestra los pacientes por atender del día.
-- ============================================================================

CREATE TABLE cita (
    id              BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    paciente_id     VARCHAR(40) NOT NULL REFERENCES paciente (id),
    profesional_id  VARCHAR(40) NOT NULL REFERENCES profesional (id),
    especialidad_id VARCHAR(4)  NOT NULL REFERENCES especialidad (id),
    fecha           DATE        NOT NULL,
    hora            TIME        NOT NULL,
    duracion_min    INTEGER     NOT NULL DEFAULT 45 CHECK (duracion_min BETWEEN 5 AND 240),
    estado          VARCHAR(12) NOT NULL DEFAULT 'PROGRAMADA'
                    CHECK (estado IN ('PROGRAMADA', 'EN_ATENCION', 'ATENDIDA', 'AUSENTE', 'CANCELADA')),
    creado_en       TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- Un profesional no puede tener dos citas a la misma hora.
    UNIQUE (profesional_id, fecha, hora)
);
CREATE INDEX ix_cita_fecha ON cita (fecha);
CREATE INDEX ix_cita_profesional_fecha ON cita (profesional_id, fecha);
CREATE INDEX ix_cita_paciente ON cita (paciente_id);

-- ---------------------------------------------------------------------------
-- Datos de demostración
--  · Cuatro pacientes adicionales (sin ciclo abierto todavía).
--  · Citas de lunes a viernes, desde 14 días atrás hasta 45 días adelante respecto
--    a la fecha de la migración en hora de Lima, con 4 horarios por profesional (los días pasados
--    figuran como atendidos).
-- ---------------------------------------------------------------------------
INSERT INTO paciente (id, nro_historia, nombres, iniciales, fecha_nac, sexo, diagnosticos,
                      apoderado_nombre, apoderado_relacion, apoderado_telefono, cobertura, colegio) VALUES
    ('pac-0232', 'HC-2024-0232', 'Valentina Sofía Rojas Campos', 'VR', DATE '2018-07-04', 'F',
     ARRAY['TEA nivel 2 (CIE-11 6A02.1)'],
     'Luis Rojas Medina', 'Padre', '986 111 222', 'Particular', 'I.E. Los Olivos · 2.º grado'),
    ('pac-0233', 'HC-2024-0233', 'Sebastián Andrés Paredes Núñez', 'SP', DATE '2020-01-22', 'M',
     ARRAY['TDAH presentación hiperactiva (CIE-11 6A05.1)'],
     'Carmen Núñez Díaz', 'Madre', '985 333 444', 'Salud Card · Convenio corporativo', 'Nido Pequeños Genios'),
    ('pac-0234', 'HC-2024-0234', 'Camila Renata Flores Vega', 'CF', DATE '2017-11-30', 'F',
     ARRAY['TEA nivel 1 (CIE-11 6A02.0)', 'Trastorno del desarrollo del lenguaje (CIE-11 6A01.2)'],
     'Jorge Flores Ramos', 'Padre', '984 555 666', 'Particular', 'I.E. San Martín · 3.er grado'),
    ('pac-0235', 'HC-2025-0007', 'Thiago Gabriel Medina Lozano', 'TM', DATE '2019-09-15', 'M',
     ARRAY['TDAH presentación combinada (CIE-11 6A05.2)'],
     'Patricia Lozano Cruz', 'Madre', '983 777 888', 'Salud Card · Convenio corporativo', 'I.E. Santa Rosa · 1.er grado');

INSERT INTO cita (paciente_id, profesional_id, especialidad_id, fecha, hora, estado)
SELECT p.id,
       pr.id,
       pr.especialidad_id,
       d.dia::date,
       s.hora,
       CASE WHEN d.dia::date < hoy.dia THEN 'ATENDIDA' ELSE 'PROGRAMADA' END
FROM (SELECT (now() AT TIME ZONE 'America/Lima')::date AS dia) AS hoy,
     generate_series(hoy.dia - 14, hoy.dia + 45, INTERVAL '1 day') AS d (dia)
CROSS JOIN (VALUES (0, TIME '09:00'), (1, TIME '10:00'), (2, TIME '11:00'), (3, TIME '15:00')) AS s (idx, hora)
CROSS JOIN (VALUES (0, 'prof-017'), (1, 'prof-021'), (2, 'prof-019'), (3, 'prof-033')) AS pi (pidx, prof_id)
JOIN profesional pr ON pr.id = pi.prof_id
JOIN (SELECT id, row_number() OVER (ORDER BY id) - 1 AS n FROM paciente) p
  ON p.n = (s.idx + pi.pidx + EXTRACT(DOY FROM d.dia)::int) % 5
WHERE EXTRACT(ISODOW FROM d.dia) < 6;
