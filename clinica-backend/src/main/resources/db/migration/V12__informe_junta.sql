CREATE TABLE tea_informe_junta (
    id                 VARCHAR(40)  PRIMARY KEY,
    paciente_id        VARCHAR(40)  NOT NULL REFERENCES tea_paciente (id),
    fecha              DATE         NOT NULL,
    informe            TEXT         NOT NULL,
    indicaciones       TEXT,
    autor_nombre       VARCHAR(120) NOT NULL,
    creado_en          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    creado_usuario     VARCHAR(60),
    creado_ip          VARCHAR(45),
    modificado_en      TIMESTAMPTZ,
    modificado_usuario VARCHAR(60),
    modificado_ip      VARCHAR(45)
);
CREATE INDEX ix_tea_informe_junta_paciente ON tea_informe_junta (paciente_id, fecha DESC);
CREATE SEQUENCE tea_informe_junta_seq START WITH 101;
