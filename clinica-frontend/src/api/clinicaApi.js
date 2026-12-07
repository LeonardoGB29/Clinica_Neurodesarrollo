/**
 * Endpoints del contrato API (/api/v1). Ver ../../../clinica-backend/README.md
 * y STACK_TECNOLOGICO.md (sección 6). La forma de cada respuesta está documentada
 * junto a cada función y en el OpenAPI de la API (/swagger-ui.html).
 */
import { request, requestBlob } from "./client";

const enc = encodeURIComponent;

// ----------------------------------------------------------------- autenticación
/** POST /auth/login → { token, tipo, expiraEnSegundos, usuario: { id, nombreUsuario, rol, profesionalId, specialtyId } } */
export const login = (usuario, clave) =>
  request("/auth/login", { method: "POST", body: { usuario, clave }, auth: false });

// ----------------------------------------------------------------- catálogos y cabecera
/** GET /profesionales/me → currentProfessional */
export const getProfesionalActual = () => request("/profesionales/me");

/** GET /especialidades → lista con la forma de SPECIALTIES[id] */
export const getEspecialidades = () => request("/especialidades");

/** GET /pacientes/{id} → patient */
export const getPaciente = (pacienteId) => request(`/pacientes/${enc(pacienteId)}`);

// ----------------------------------------------------------------- ciclo
/** GET /pacientes/{id}/ciclos?especialidad=TO → { ...cycle, objectives } (404 si no hay ciclo abierto) */
export const getCicloActivo = (pacienteId, especialidad) =>
  request(`/pacientes/${enc(pacienteId)}/ciclos`, { query: { especialidad } });

/**
 * POST /pacientes/{id}/ciclos {specialtyId, startDate?, frequency?, totalSessions?} → 201 { ...cycle, objectives: [] }
 * (sesión 1, sin objetivos) · 409 si el paciente ya tiene un ciclo abierto de esa especialidad
 */
export const crearCiclo = (pacienteId, body) =>
  request(`/pacientes/${enc(pacienteId)}/ciclos`, { method: "POST", body });

/** GET /ciclos/{id} → { ...cycle, objectives } (también para ciclos cerrados) */
export const getCiclo = (cicloId) => request(`/ciclos/${enc(cicloId)}`);

/** GET /ciclos/{id}/sesiones → sessionHistory */
export const getSesiones = (cicloId) => request(`/ciclos/${enc(cicloId)}/sesiones`);

/** POST /ciclos/{id}/sesiones → sesión registrada (al guardar la 12.ª el backend cierra el ciclo) */
export const registrarSesion = (cicloId, sesion) =>
  request(`/ciclos/${enc(cicloId)}/sesiones`, { method: "POST", body: sesion });

/** GET /ciclos/{id}/reporte.pdf → { blob, filename } */
export const descargarReportePdf = (cicloId) => requestBlob(`/ciclos/${enc(cicloId)}/reporte.pdf`);

// ----------------------------------------------------------------- objetivos
/** GET /banco-objetivos?especialidad=TO → objectiveBank[TO] */
export const getBancoObjetivos = (especialidad) => request("/banco-objetivos", { query: { especialidad } });

/**
 * POST /banco-objetivos {text, specialtyId?, steps?} → 201 creado · 200 si ya existía con el mismo texto.
 * steps: subobjetivos (pasos) sugeridos; se copian al activar el objetivo en un ciclo.
 */
export const crearObjetivoBanco = (text, specialtyId, steps = []) =>
  request("/banco-objetivos", {
    method: "POST",
    body: { text, steps, ...(specialtyId ? { specialtyId } : {}) },
  });

/** POST /ciclos/{id}/objetivos {bankId, baseline?, target?} → objetivo activo · 409 si ya hay 3 */
export const activarObjetivo = (cicloId, bankId, extra = {}) =>
  request(`/ciclos/${enc(cicloId)}/objetivos`, { method: "POST", body: { bankId, ...extra } });

/** PATCH /ciclos/{id}/objetivos/{objetivoId} {baseline?, target?} → objetivo actualizado */
export const ajustarObjetivo = (cicloId, objetivoId, { baseline, target }) =>
  request(`/ciclos/${enc(cicloId)}/objetivos/${enc(objetivoId)}`, { method: "PATCH", body: { baseline, target } });

/** DELETE /ciclos/{id}/objetivos/{objetivoId} → 204 */
export const retirarObjetivo = (cicloId, objetivoId) =>
  request(`/ciclos/${enc(cicloId)}/objetivos/${enc(objetivoId)}`, { method: "DELETE" });

// ----------------------------------------------------------------- subobjetivos (pasos)
const pasosUrl = (cicloId, objetivoId) => `/ciclos/${enc(cicloId)}/objetivos/${enc(objetivoId)}/pasos`;

/** POST /ciclos/{id}/objetivos/{objetivoId}/pasos {text} → 201 { id, text, order } */
export const agregarPaso = (cicloId, objetivoId, text) =>
  request(pasosUrl(cicloId, objetivoId), { method: "POST", body: { text } });

/** PATCH /ciclos/{id}/objetivos/{objetivoId}/pasos/{pasoId} {text} → { id, text, order } */
export const editarPaso = (cicloId, objetivoId, pasoId, text) =>
  request(`${pasosUrl(cicloId, objetivoId)}/${enc(pasoId)}`, { method: "PATCH", body: { text } });

/** DELETE /ciclos/{id}/objetivos/{objetivoId}/pasos/{pasoId} → 204 */
export const retirarPaso = (cicloId, objetivoId, pasoId) =>
  request(`${pasosUrl(cicloId, objetivoId)}/${enc(pasoId)}`, { method: "DELETE" });

// ----------------------------------------------------------------- vista 360° y notas
/** GET /pacientes/{id}/vista-360 → otherSpecialtiesProgress */
export const getVista360 = (pacienteId) => request(`/pacientes/${enc(pacienteId)}/vista-360`);

/** GET /pacientes/{id}/notas → sharedNotes */
export const getNotas = (pacienteId) => request(`/pacientes/${enc(pacienteId)}/notas`);

// ----------------------------------------------------------------- agenda
/**
 * GET /agenda?fecha=YYYY-MM-DD → [{ id, date, time, durationMinutes, status, specialtyId, specialtyName,
 * professionalName, patient: { id, fullName, initials, historyNumber, diagnoses } }] ordenado por hora.
 * Un profesional recibe solo sus citas; coordinación y sistemas, las de todo el centro.
 */
export const getAgenda = (fecha) => request("/agenda", { query: { fecha } });

/** GET /agenda/resumen?mes=YYYY-MM → [{ date, total }] (solo los días del mes que tienen citas) */
export const getAgendaResumen = (mes) => request("/agenda/resumen", { query: { mes } });

// ----------------------------------------------------------------- búsqueda de pacientes
/**
 * GET /pacientes?q=texto → [{ id, fullName, initials, historyNumber, diagnoses }] (máx. 50, por nombre).
 * Todas las palabras de q deben aparecer en el nombre o en la historia clínica; ignora mayúsculas y tildes.
 */
export const buscarPacientes = (q) => request("/pacientes", { query: { q } });
