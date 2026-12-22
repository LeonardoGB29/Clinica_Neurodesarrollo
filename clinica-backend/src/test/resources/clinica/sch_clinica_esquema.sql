-- COPIA PARA PRUEBAS de docs/sch_clinica_esquema.sql (DDL real). Unica diferencia: los defaults *_fcreacion usan HH24 en vez de HH
-- (reloj de 12 horas). El PostgreSQL 9.1 de la clinica lo tolera, pero PostgreSQL 16 lanza
-- "hour 22 is invalid for the 12-hour clock" pasado el mediodia y las pruebas fallarian segun la hora en que se corran.
-- ============================================================================
--  Esquema sch_clinica (SOLO estructura, sin datos) de las 12 tablas que usan las
--  consultas de usuario y agenda. Extraido de la BD de desarrollo de la clinica (PostgreSQL 9.1.3).
--  Sirve para simulaciones y pruebas en un Postgres local; NO se ejecuta contra la BD de la clinica.
-- ============================================================================

CREATE SCHEMA sch_clinica;

-- Secuencias referenciadas por los DEFAULT
CREATE SEQUENCE sch_clinica.seq_tbl_espmedica_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_negociacionprecio_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_ordatencion_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_persona_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_recetamed_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_recetamedsegus_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_segus_det_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_tratamiento_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_tratamiento_sesion_cod;
CREATE SEQUENCE sch_clinica.seq_tbl_usuario_cod;

-- Tablas
CREATE TABLE sch_clinica.tbl_espprofatencion (
    espprofatencion_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_espmedica_cod'::regclass),
    espprofatencion_dsc character varying(200),
    espprofatencion_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    espprofatencion_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    espprofatencion_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    espprofatencion_duracion smallint DEFAULT 15,
    espprofatencion_tarifariodet_cod integer,
    espprofatencion_tarifariodet_item integer,
    espprofatencion_tpprofatencion_cod character varying(2),
    espprofatencion_permiteconsulta integer NOT NULL DEFAULT 1,
    espprofatencion_centrocostocod integer,
    espprofatencion_agenda_tipo integer DEFAULT 0,
    espprofatencion_fmodificacion timestamp without time zone DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    espprofatencion_usrmodificacion character varying(20) DEFAULT "current_user"(),
    espprofatencion_ipmodificacion character varying(20) DEFAULT inet_client_addr(),
    espprofatencion_upss character varying,
    espprofatencion_horacle character varying(25),
    espprofatencion_upss2 character varying,
    espprofatencion_tipo_emergencia_curia integer,
    espprofatencion_tipo_atencion integer,
    espprofatencion_idsiteds10 character varying(3),
    espprofatencion_visor_modulos integer DEFAULT 0,
    espprofatencion_triaje integer,
    espprofatencion_tipo integer,
    espprofatencion_idigital character varying(3),
    espprofatencion_dsc_corta character varying(200),
    espprofatencion_orden integer,
    espprofatencion_visible_whatsapp integer DEFAULT 0,
    espprofatencion_obs_whatsapp text
);

CREATE TABLE sch_clinica.tbl_negociacionprecio (
    negociacionprecio_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_negociacionprecio_cod'::regclass),
    negociacionprecio_dsc character varying(150) NOT NULL,
    negociacionprecio_interes double precision NOT NULL DEFAULT 0,
    negociacionprecio_factor_cod integer NOT NULL,
    negociacionprecio_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    negociacionprecio_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    negociacionprecio_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    negociacionprecio_tpaciente_cod integer,
    negociacionprecio_viginicio date DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    negociacionprecio_vigfin date DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    negociacionprecio_perpago integer DEFAULT 0,
    negociacionprecio_descuento double precision DEFAULT 0,
    negociacionprecio_aseguradora_cod integer NOT NULL,
    negociacionprecio_tipo integer NOT NULL DEFAULT 0,
    negociacionprecio_estado integer DEFAULT 1,
    negociacionprecio_ffacturacion integer DEFAULT 0,
    negociacionprecio_mpcod integer,
    negociacionprecio_tpffac integer,
    negociacionprecio_fact_automatica integer,
    negociacionprecio_horacle character varying(25),
    negociacionprecio_poliza_plan_codigo integer,
    negociacionprecio_fact_titulo_gratuito integer,
    negociacionprecio_pago_med_diario integer,
    negociacionprecio_comision_tarj_consulta integer DEFAULT 0,
    negociacionprecio_tpdetalle integer,
    negociacionprecio_ise integer,
    negociacionprecio_fee_covid19_quirofano integer DEFAULT 0,
    negociacionprecio_fee_covid19_hospitalizacion integer DEFAULT 0,
    negociacionprecio_tpfinanciador integer,
    negociacionprecio_oblig_firma integer,
    negociacionprecio_restplantilla integer,
    negociacionprecio_codplantilla integer,
    negociacionprecio_codplantilla_no_coberturados integer,
    negociacionprecio_visible_whatsapp integer,
    negociacionprecio_imp_alta integer,
    negociacionprecio_tpaseguradora integer,
    negociacionprecio_medgenerico integer
);

CREATE TABLE sch_clinica.tbl_ordatencion (
    ordatencion_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_ordatencion_cod'::regclass),
    ordatencion_paciente_cod integer NOT NULL,
    ordatencion_tpaciente_cod integer NOT NULL,
    ordatencion_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    ordatencion_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    ordatencion_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    ordatencion_fregistro timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    ordatencion_fcierre timestamp(0) without time zone,
    ordatencion_negprc_emp_aseg_ecod integer,
    ordatencion_negprc_emp_aseg_acod integer,
    ordatencion_negprc_emp_aseg_ncod integer,
    ordatencion_tpatencion_cod integer,
    ordatencion_estado integer DEFAULT 0,
    ordatencion_obs text,
    ordatencion_aseg_vntcod character varying(20),
    ordatencion_autorizacion_act integer NOT NULL DEFAULT 0,
    ordatencion_usregistro character varying(20),
    ordatencion_mpcod integer,
    ordatencion_tporigen integer,
    ordatencion_clasifprestacion integer DEFAULT 0,
    ordatencion_cierre_obs character varying,
    ordatencion_mtso integer,
    ordatencion_control_atencion integer,
    ordatencion_ffin timestamp(0) without time zone,
    ordatencion_eventual integer DEFAULT 0,
    ordatencion_factualizacion timestamp(0) without time zone,
    ordatencion_fdigital date,
    ordatencion_hcdigital character varying
);

CREATE TABLE sch_clinica.tbl_paciente (
    paciente_cod integer NOT NULL,
    paciente_hstclinica_cod integer,
    paciente_apoderado integer,
    paciente_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    paciente_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    paciente_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    paciente_parentesco_cod integer,
    paciente_fum date,
    paciente_antpatologicoobs text,
    paciente_fregistro timestamp(0) without time zone DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    paciente_usrregistro character varying(20) DEFAULT "current_user"(),
    paciente_ipregistro character varying(20) DEFAULT inet_client_addr(),
    paciente_firma character varying(50),
    paciente_hcessalud character varying(20)
);

CREATE TABLE sch_clinica.tbl_persona (
    persona_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_persona_cod'::regclass),
    persona_nmb1 character varying(30) NOT NULL DEFAULT ''::character varying,
    persona_nmb2 character varying(30) DEFAULT ''::character varying,
    persona_apep character varying(40) DEFAULT ''::character varying,
    persona_apem character varying(40) DEFAULT ''::character varying,
    persona_fecnac date,
    persona_tpidentidad integer DEFAULT 1,
    persona_nrodoc character varying(20) DEFAULT ''::character varying,
    persona_sexo character varying(1),
    persona_dir character varying(255) DEFAULT ''::character varying,
    persona_tel character varying(40) DEFAULT ''::character varying,
    persona_cel character varying(40) DEFAULT ''::character varying,
    persona_mail character varying(80) DEFAULT ''::character varying,
    persona_pais integer,
    persona_ciudad integer,
    persona_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    persona_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    persona_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    persona_tpsangre integer,
    persona_ubigeo character varying(20) DEFAULT '040101'::character varying,
    persona_urlfoto character varying(100),
    persona_estcivil integer DEFAULT 0,
    persona_nacionalidad integer,
    persona_ocupacion character varying(100),
    persona_ingreso double precision DEFAULT 0,
    persona_ciudadnac_cod integer,
    persona_ubigeonac_cod character varying(20) DEFAULT '040101'::character varying,
    persona_ruc character varying(15),
    persona_grado_instr_cod integer,
    persona_religion_cod integer,
    persona_ocupacion_cod integer,
    persona_ordenhospitalaria integer,
    persona_observaciontesoreria text,
    persona_observacionatencionalcliente text,
    persona_fregistro timestamp(0) without time zone DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    persona_ipregistro character varying(20) DEFAULT inet_client_addr(),
    persona_usrregistro character varying(20) DEFAULT "current_user"(),
    persona_centro_trabajo text,
    persona_idioma_cod integer,
    persona_referencia text DEFAULT ''::character varying,
    persona_seguro integer,
    persona_firma character varying(100),
    persona_estado integer NOT NULL DEFAULT 1,
    persona_telefonos_adicionales character varying(200)
);

CREATE TABLE sch_clinica.tbl_profatencion_espmedica (
    profatencion_espmedica_pacod integer NOT NULL,
    profatencion_espmedica_emcod integer NOT NULL,
    profatencion_espmedica_rne character varying(20),
    profatencion_espmedica_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    profatencion_espmedica_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    profatencion_espmedica_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    profatencion_espmedica_padicional double precision,
    profatencion_espmedica_tiempo_consulta integer,
    profatencion_espmedica_habilitado integer
);

CREATE TABLE sch_clinica.tbl_recetamed (
    recetamed_ordatenciondet_cod integer,
    recetamed_ordatenciondet_item integer,
    recetamed_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_recetamed_cod'::regclass),
    recetamed_fregistro timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    recetamed_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    recetamed_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    recetamed_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    recetamed_hcc_cod integer,
    recetamed_tprecetamed integer NOT NULL DEFAULT 0,
    recetamed_area_cod integer,
    recetamed_tporigen integer DEFAULT 1,
    recetamed_consulta_oacod integer,
    recetamed_consulta_oaitem integer,
    recetamed_oaitem_creador integer,
    recetamed_observaciones character varying,
    recetamed_tiempo_tratam integer,
    recetamed_atendida integer,
    recetamed_pagado integer,
    recetamed_envio_correo integer,
    recetamed_obs_farmacia character varying,
    recetamed_alta integer,
    recetamed_validado integer
);

CREATE TABLE sch_clinica.tbl_recetamedsegus (
    recetamedsegus_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_recetamedsegus_cod'::regclass),
    recetamedsegus_segus_cod integer NOT NULL,
    recetamedsegus_segus_item integer NOT NULL,
    recetamedsegus_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    recetamedsegus_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    recetamedsegus_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    recetamedsegus_indicacion text,
    recetamedsegus_rmcod integer NOT NULL,
    recetamedsegus_nurgencia integer DEFAULT 0,
    recetamedsegus_cantidad double precision NOT NULL DEFAULT 1,
    recetamedsegus_predocvnt_cod character varying(20),
    recetamedsegus_segusdet_cod integer,
    recetamedsegus_cantpendiente double precision NOT NULL DEFAULT 0,
    recetamedsegus_montocoberturado double precision,
    recetamedsegus_tpprog integer NOT NULL DEFAULT 0,
    recetamedsegus_tpdet integer DEFAULT 1,
    recetamedsegus_rmsref_cod integer,
    recetamedsegus_estadistica_estado integer,
    recetamedsegus_estadistica_fingreso timestamp(0) without time zone,
    recetamedsegus_coberturado integer DEFAULT 0,
    recetamedsegus_pu_sin_igv double precision,
    recetamedsegus_tpexamen integer,
    recetamedsegus_codestudio integer,
    recetamedsegus_hcc_cod integer,
    recetamedsegus_uso_cc integer DEFAULT 0,
    recetamedsegus_motivo character varying(255)
);

CREATE TABLE sch_clinica.tbl_segus_det (
    segus_det_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_segus_det_cod'::regclass),
    segus_det_tdcod integer NOT NULL,
    segus_det_tditem integer NOT NULL,
    segus_det_dsc text NOT NULL,
    segus_det_identificador character varying(20),
    segus_det_fcreacion timestamp without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    segus_det_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    segus_det_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    segus_det_cpt character varying,
    segus_det_estado integer,
    segus_det_coracle17 character varying(8),
    segus_det_upss character varying(15),
    segus_det_cpt_grupo integer
);

CREATE TABLE sch_clinica.tbl_tratamiento (
    tratamiento_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_tratamiento_cod'::regclass),
    tratamiento_rmcod integer,
    tratamiento_paciente_cod integer NOT NULL,
    tratamiento_fapertura timestamp(0) without time zone,
    tratamiento_nrosesion integer NOT NULL,
    tratamiento_estado smallint NOT NULL DEFAULT 0,
    tratamiento_tarifariocod integer,
    tratamiento_tarifarioitem integer,
    tratamiento_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    tratamiento_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    tratamiento_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    tratamiento_area_cod integer NOT NULL,
    tratamiento_area_estado integer NOT NULL,
    tratamiento_oicod integer,
    tratamiento_pacod integer,
    tratamiento_emcod integer,
    tratamiento_tppaciente_cod integer,
    tratamiento_segusdet_cod integer,
    tratamiento_negociacion_cod integer,
    tratamiento_sesion_pagofijo integer,
    tratamiento_tipopago integer,
    tratamiento_monto_pago double precision,
    tratamiento_cantidad_pendiente integer,
    tratamiento_coaseguro double precision,
    tratamiento_tpatencion integer,
    tratamiento_nrosesion_consulta integer,
    tratamiento_empresacod integer,
    tratamiento_aseguradoracod integer,
    tratamiento_evolucion text,
    tratamiento_falta date,
    tratamiento_fregistro date,
    tratamiento_puneg double precision,
    tratamiento_pacod_alta integer,
    tratamiento_emcod_alta integer,
    tratamiento_precio_neg_fijo double precision,
    tratamiento_usrregistro character varying(20) DEFAULT "current_user"(),
    tratamiento_clasificacion character varying(2),
    tratamiento_modalidad integer,
    tratamiento_rmseguscod integer,
    tratamiento_oa_origen integer,
    tratamiento_evaluacion_fcreacion timestamp(0) without time zone,
    tratamiento_evaluacion_ip character varying(20),
    tratamiento_evaluacion_user character varying(20),
    tratamiento_evaluacion_descripcion text,
    tratamiento_evaluacion_objetivo text
);

CREATE TABLE sch_clinica.tbl_tratamiento_sesion (
    tratamiento_sesion_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_tratamiento_sesion_cod'::regclass),
    tratamiento_sesion_tcod integer NOT NULL,
    tratamiento_sesion_fprogramada timestamp without time zone,
    tratamiento_sesion_duracion integer NOT NULL,
    tratamiento_sesion_pacod integer NOT NULL,
    tratamiento_sesion_emcod integer NOT NULL,
    tratamiento_sesion_estado integer NOT NULL,
    tratamiento_sesion_observacion text,
    tratamiento_sesion_fcreacion timestamp without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    tratamiento_sesion_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    tratamiento_sesion_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    tratamiento_sesion_asistencia integer NOT NULL DEFAULT 0,
    tratamiento_sesion_segusdet_cod integer,
    tratamiento_sesion_tratamiento_venta_cod integer,
    tratamiento_sesion_origen integer DEFAULT 0,
    tratamiento_sesion_ejecucion_auditoria integer,
    tratamiento_sesion_reprogramado integer,
    tratamiento_sesion_predocvnt character varying(20),
    tratamiento_sesion_llenado integer,
    tratamiento_sesion_usrregistro character varying(20) DEFAULT "current_user"(),
    tratamiento_sesion_ipregistro character varying(20) DEFAULT inet_client_addr(),
    tratamiento_sesion_fregistro timestamp without time zone DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    tratamiento_sesion_modalidad integer,
    tratamiento_sesion_primera_session integer DEFAULT 0,
    tratamiento_sesion_ar text,
    tratamiento_sesion_logro text,
    tratamiento_sesion_fevolucion date,
    tratamiento_sesion_usrevolucion character varying(20)
);

CREATE TABLE sch_clinica.tbl_usuario (
    usuario_cod integer NOT NULL DEFAULT nextval('sch_clinica.seq_tbl_usuario_cod'::regclass),
    usuario_cuenta character varying(20) NOT NULL,
    usuario_pass character varying(200) NOT NULL,
    usuario_persona_cod integer NOT NULL,
    usuario_fcreacion timestamp(0) without time zone NOT NULL DEFAULT to_timestamp((now())::text, 'YYYY-MM-DD HH24:MI:SS'::text),
    usuario_usrcreacion character varying(20) NOT NULL DEFAULT "current_user"(),
    usuario_ipcreacion character varying(20) NOT NULL DEFAULT inet_client_addr(),
    usuario_urlinicio character varying DEFAULT '/faces/jsp/welcome.jsp'::character varying,
    usuario_centrocosto_cod integer,
    usuario_tipousuario integer,
    usuario_area_cod integer,
    usuario_estado integer DEFAULT 1,
    usuario_cuenta_anterior character varying(20)
);

-- Claves primarias, unicidad y CHECK
ALTER TABLE sch_clinica.tbl_espprofatencion ADD CONSTRAINT tbl_espmedica_pkey PRIMARY KEY (espprofatencion_cod);
ALTER TABLE sch_clinica.tbl_negociacionprecio ADD CONSTRAINT tbl_negociacionprecio_pkey PRIMARY KEY (negociacionprecio_cod);
ALTER TABLE sch_clinica.tbl_ordatencion ADD CONSTRAINT tbl_ordatencion_pkey PRIMARY KEY (ordatencion_cod);
ALTER TABLE sch_clinica.tbl_paciente ADD CONSTRAINT tbl_paciente_pkey PRIMARY KEY (paciente_cod);
ALTER TABLE sch_clinica.tbl_persona ADD CONSTRAINT tbl_persona_pkey PRIMARY KEY (persona_cod);
ALTER TABLE sch_clinica.tbl_profatencion_espmedica ADD CONSTRAINT tbl_profatencion_espmedica_pkey PRIMARY KEY (profatencion_espmedica_pacod, profatencion_espmedica_emcod);
ALTER TABLE sch_clinica.tbl_recetamed ADD CONSTRAINT tbl_recetamed_pkey PRIMARY KEY (recetamed_cod);
ALTER TABLE sch_clinica.tbl_recetamedsegus ADD CONSTRAINT tbl_recetamedsegus_pkey PRIMARY KEY (recetamedsegus_cod);
ALTER TABLE sch_clinica.tbl_segus_det ADD CONSTRAINT tbl_segus_det_pkey PRIMARY KEY (segus_det_cod);
ALTER TABLE sch_clinica.tbl_tratamiento ADD CONSTRAINT tbl_tratamiento_pkey PRIMARY KEY (tratamiento_cod);
ALTER TABLE sch_clinica.tbl_tratamiento_sesion ADD CONSTRAINT tbl_tratamiento_sesion_pkey PRIMARY KEY (tratamiento_sesion_cod);
ALTER TABLE sch_clinica.tbl_usuario ADD CONSTRAINT tbl_usuario_pkey PRIMARY KEY (usuario_cod);
ALTER TABLE sch_clinica.tbl_usuario ADD CONSTRAINT tbl_usuario_usuario_cuenta_key UNIQUE (usuario_cuenta);
ALTER TABLE sch_clinica.tbl_usuario ADD CONSTRAINT tbl_usuario_usuario_persona_cod_key UNIQUE (usuario_persona_cod);

-- Indices (los que no respaldan una restriccion)
CREATE INDEX tbl_espmedica_dsc ON sch_clinica.tbl_espprofatencion USING btree (espprofatencion_dsc);
CREATE UNIQUE INDEX tbl_paciente_paciente_hstclinica_cod_key ON sch_clinica.tbl_paciente USING btree (paciente_hstclinica_cod);
CREATE INDEX tbl_persona_apep_apem_nmb1_nmb2_idx ON sch_clinica.tbl_persona USING btree (persona_apep, persona_apem, persona_nmb1, persona_nmb2);
CREATE INDEX tbl_recetamed_ordatenciondet_cod_idx ON sch_clinica.tbl_recetamed USING btree (recetamed_ordatenciondet_cod);
CREATE INDEX tbl_recetamedsegus_idx ON sch_clinica.tbl_recetamedsegus USING btree (recetamedsegus_rmcod);
CREATE INDEX tbl_tratamiento_sesion_tcod_sesion_asistencia_idx ON sch_clinica.tbl_tratamiento_sesion USING btree (tratamiento_sesion_tcod, tratamiento_sesion_asistencia);

-- Claves foraneas ENTRE estas tablas (comentar este bloque si la simulacion carga datos parciales)
ALTER TABLE sch_clinica.tbl_ordatencion ADD CONSTRAINT tbl_ordatencion_fk FOREIGN KEY (ordatencion_paciente_cod) REFERENCES sch_clinica.tbl_paciente(paciente_cod);
ALTER TABLE sch_clinica.tbl_ordatencion ADD CONSTRAINT tbl_ordatencion_fk5 FOREIGN KEY (ordatencion_negprc_emp_aseg_ncod) REFERENCES sch_clinica.tbl_negociacionprecio(negociacionprecio_cod);
ALTER TABLE sch_clinica.tbl_profatencion_espmedica ADD CONSTRAINT tbl_profatencion_espmedica_fk FOREIGN KEY (profatencion_espmedica_emcod) REFERENCES sch_clinica.tbl_espprofatencion(espprofatencion_cod);
ALTER TABLE sch_clinica.tbl_recetamedsegus ADD CONSTRAINT tbl_recetamedsegus_fk FOREIGN KEY (recetamedsegus_rmcod) REFERENCES sch_clinica.tbl_recetamed(recetamed_cod);
ALTER TABLE sch_clinica.tbl_tratamiento ADD CONSTRAINT tbl_tratamiento_fk FOREIGN KEY (tratamiento_paciente_cod) REFERENCES sch_clinica.tbl_paciente(paciente_cod);
ALTER TABLE sch_clinica.tbl_tratamiento_sesion ADD CONSTRAINT tbl_tratamiento_sesion_fk FOREIGN KEY (tratamiento_sesion_tcod) REFERENCES sch_clinica.tbl_tratamiento(tratamiento_cod);
ALTER TABLE sch_clinica.tbl_tratamiento_sesion ADD CONSTRAINT tbl_tratamiento_sesion_fk2 FOREIGN KEY (tratamiento_sesion_segusdet_cod) REFERENCES sch_clinica.tbl_segus_det(segus_det_cod);
ALTER TABLE sch_clinica.tbl_usuario ADD CONSTRAINT tbl_usuario_fk FOREIGN KEY (usuario_persona_cod) REFERENCES sch_clinica.tbl_persona(persona_cod);

-- Claves foraneas hacia tablas FUERA del conjunto (omitidas): solo informativas
-- tbl_espprofatencion: FOREIGN KEY (espprofatencion_tarifariodet_cod, espprofatencion_tarifariodet_item) REFERENCES sch_clinica.tbl_tarifariodet(tarifariodet_cod, tarifariodet_item)
-- tbl_espprofatencion: FOREIGN KEY (espprofatencion_tpprofatencion_cod) REFERENCES sch_clinica.tbl_tpprofatencion(tpprofatencion_cod)
-- tbl_negociacionprecio: FOREIGN KEY (negociacionprecio_aseguradora_cod) REFERENCES sch_clinica.tbl_aseguradora(aseguradora_cod)
-- tbl_negociacionprecio: FOREIGN KEY (negociacionprecio_tpaciente_cod) REFERENCES sch_clinica.tbl_tppaciente(tppaciente_cod) ON UPDATE CASCADE ON DELETE CASCADE
-- tbl_negociacionprecio: FOREIGN KEY (negociacionprecio_factor_cod) REFERENCES sch_clinica.tbl_factor(factor_cod)
-- tbl_negociacionprecio: FOREIGN KEY (negociacionprecio_poliza_plan_codigo) REFERENCES sch_clinica.tbl_polizaplan(polizaplan_cod)
-- tbl_ordatencion: FOREIGN KEY (ordatencion_tpatencion_cod) REFERENCES sch_clinica.tbl_tpatencion(tpatencion_cod)
-- tbl_ordatencion: FOREIGN KEY (ordatencion_tpaciente_cod) REFERENCES sch_clinica.tbl_tppaciente(tppaciente_cod)
-- tbl_ordatencion: FOREIGN KEY (ordatencion_negprc_emp_aseg_ecod) REFERENCES sch_clinica.tbl_empresa(empresa_cod)
-- tbl_ordatencion: FOREIGN KEY (ordatencion_negprc_emp_aseg_acod) REFERENCES sch_clinica.tbl_aseguradora(aseguradora_cod)
-- tbl_ordatencion: FOREIGN KEY (ordatencion_aseg_vntcod) REFERENCES sch_clinica.tbl_docvntsunat(docvntsunat_cod)
-- tbl_paciente: FOREIGN KEY (paciente_hstclinica_cod) REFERENCES sch_clinica.tbl_hstclinica(hstclinica_cod)
-- tbl_paciente: FOREIGN KEY (paciente_parentesco_cod) REFERENCES sch_clinica.tbl_parentesco(parentesco_cod)
-- tbl_persona: FOREIGN KEY (persona_ubigeo) REFERENCES sch_clinica.tbl_distrito(distrito_cod)
-- tbl_persona: FOREIGN KEY (persona_tpsangre) REFERENCES sch_clinica.tbl_tpsangre(tpsangre_cod)
-- tbl_persona: FOREIGN KEY (persona_tpidentidad) REFERENCES sch_clinica.tbl_tpidensunat(tpidensunat_cod)
-- tbl_persona: FOREIGN KEY (persona_estcivil) REFERENCES sch_clinica.tbl_catestado_civil(catestado_civil_cod)
-- tbl_persona: FOREIGN KEY (persona_nacionalidad) REFERENCES sch_clinica.tbl_pais(pais_cod)
-- tbl_profatencion_espmedica: FOREIGN KEY (profatencion_espmedica_pacod) REFERENCES sch_clinica.tbl_profatencion(profatencion_persona_cod)
-- tbl_recetamed: FOREIGN KEY (recetamed_ordatenciondet_cod, recetamed_ordatenciondet_item) REFERENCES sch_clinica.tbl_ordatenciondet(ordatenciondet_ordatencion_cod, ordatenciondet_item) ON UPDATE CASCADE ON DELETE CASCADE
-- tbl_recetamed: FOREIGN KEY (recetamed_hcc_cod) REFERENCES sch_clinica.tbl_hstclinica_consulta(hstclinica_consulta_cod)
-- tbl_recetamed: FOREIGN KEY (recetamed_area_cod) REFERENCES sch_clinica.tbl_area(area_cod)
-- tbl_recetamedsegus: FOREIGN KEY (recetamedsegus_segus_cod, recetamedsegus_segus_item) REFERENCES sch_clinica.tbl_tarifariodet(tarifariodet_cod, tarifariodet_item)
-- tbl_segus_det: FOREIGN KEY (segus_det_tdcod, segus_det_tditem) REFERENCES sch_clinica.tbl_segus(segus_tarifariodet_cod, segus_tarifariodet_item)
-- tbl_tratamiento: FOREIGN KEY (tratamiento_tppaciente_cod) REFERENCES sch_clinica.tbl_tppaciente(tppaciente_cod)
-- tbl_tratamiento: FOREIGN KEY (tratamiento_estado) REFERENCES sch_clinica.tbl_cattrat_estado(cattrat_estado_cod)
-- tbl_tratamiento_sesion: FOREIGN KEY (tratamiento_sesion_estado) REFERENCES sch_clinica.tbl_cattrat_estado(cattrat_estado_cod)

-- Psicología guarda sus servicios y sesiones aparte (solo las columnas que lee la aplicación y las claves).
CREATE TABLE sch_clinica.tbl_psicologia_serv (
    psicologia_serv_cod integer NOT NULL PRIMARY KEY,
    psicologia_serv_paciente_cod integer NOT NULL,
    psicologia_serv_oacod integer NOT NULL,
    psicologia_serv_tarifariocod integer NOT NULL,
    psicologia_serv_tarifarioitem integer NOT NULL
);

CREATE TABLE sch_clinica.tbl_psicologia_serv_sesion (
    psicologia_serv_sesion_cod integer NOT NULL PRIMARY KEY,
    psicologia_serv_sesion_pscod integer NOT NULL REFERENCES sch_clinica.tbl_psicologia_serv (psicologia_serv_cod),
    psicologia_serv_sesion_fprogramada timestamp without time zone,
    psicologia_serv_sesion_duracion integer NOT NULL,
    psicologia_serv_sesion_pacod integer NOT NULL,
    psicologia_serv_sesion_emcod integer NOT NULL,
    psicologia_serv_sesion_asistencia integer NOT NULL
);
