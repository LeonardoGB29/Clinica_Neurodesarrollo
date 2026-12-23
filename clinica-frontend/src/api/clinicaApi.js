/**
 * Endpoints del contrato API (/api/v1). Ver ../../../clinica-backend/README.md
 * y STACK_TECNOLOGICO.md (sección 6). La forma de cada respuesta está documentada
 * junto a cada función y en el OpenAPI de la API (/swagger-ui.html).
 */
import { request, requestBlob } from "./client";
import { getToken } from "./session";

const enc = encodeURIComponent;

// ----------------------------------------------------------------- caché por sesión
/**
 * Respuestas que casi no cambian mientras dura la sesión (profesional, especialidades, banco de objetivos) se piden una
 * sola vez en lugar de repetirse cada vez que se abre una ficha. La entrada se descarta al cambiar el token (cerrar
 * sesión o iniciar otra), si la petición falla y, si se indica, pasado `ttlMs`.
 */
const memo = new Map();

function memoPorSesion(clave, cargar, ttlMs = Infinity) {
  const token = getToken();
  const guardada = memo.get(clave);
  if (guardada && guardada.token === token && guardada.venceEn > Date.now()) return guardada.promesa;
  const promesa = cargar().catch((err) => {
    if (memo.get(clave)?.promesa === promesa) memo.delete(clave);
    throw err;
  });
  memo.set(clave, { token, promesa, venceEn: Date.now() + ttlMs });
  return promesa;
}

function olvidar(prefijo) {
  [...memo.keys()].filter((k) => k.startsWith(prefijo)).forEach((k) => memo.delete(k));
}

// ----------------------------------------------------------------- autenticación
/** POST /auth/login → { token, tipo, expiraEnSegundos, usuario: { id, nombreUsuario, rol, profesionalId, specialtyId } } */
export const login = (usuario, clave) =>
  request("/auth/login", { method: "POST", body: { usuario, clave }, auth: false });

// ----------------------------------------------------------------- catálogos y cabecera
/** GET /profesionales/me → currentProfessional */
export const getProfesionalActual = () => memoPorSesion("profesional", () => request("/profesionales/me"));

/** GET /especialidades → lista con la forma de SPECIALTIES[id] */
export const getEspecialidades = () => memoPorSesion("especialidades", () => request("/especialidades"));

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
export const getBancoObjetivos = (especialidad) =>
  memoPorSesion(`banco:${especialidad ?? ""}`, () => request("/banco-objetivos", { query: { especialidad } }), 5 * 60 * 1000);

/**
 * POST /banco-objetivos {text, specialtyId?, steps?} → 201 creado · 200 si ya existía con el mismo texto.
 * steps: subobjetivos (pasos) sugeridos; se copian al activar el objetivo en un ciclo.
 */
export const crearObjetivoBanco = (text, specialtyId, steps = []) =>
  request("/banco-objetivos", {
    method: "POST",
    body: { text, steps, ...(specialtyId ? { specialtyId } : {}) },
  }).finally(() => olvidar("banco:")); // el banco cambió: la próxima ficha lo vuelve a pedir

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

// ----------------------------------------------------------------- informes de junta
const informesJuntaUrl = (pacienteId) => `/pacientes/${enc(pacienteId)}/informes-junta`;

/** GET /pacientes/{id}/informes-junta → [{ id, date, report, indications, authorName, updatedAt, editable }], el último primero */
export const getInformesJunta = (pacienteId) => request(informesJuntaUrl(pacienteId));

/**
 * GET /pacientes/{id}/informes-junta/evaluacion?fecha= → [{ specialtyId, professionalName, cycle: { ...cycle, objectives },
 * sessions }]: último ciclo de cada terapia, tal como estaba en esa fecha.
 */
export const getEvaluacionJunta = (pacienteId, fecha) =>
  request(`${informesJuntaUrl(pacienteId)}/evaluacion`, { query: { fecha } });

/** POST /pacientes/{id}/informes-junta {date, report, indications} → 201 informe (solo neuropediatría) */
export const crearInformeJunta = (pacienteId, body) => request(informesJuntaUrl(pacienteId), { method: "POST", body });

/** PUT /pacientes/{id}/informes-junta/{informeId} → informe corregido (solo su autor) */
export const corregirInformeJunta = (pacienteId, informeId, body) =>
  request(`${informesJuntaUrl(pacienteId)}/${enc(informeId)}`, { method: "PUT", body });

// ----------------------------------------------------------------- agenda
/**
 * GET /agenda/semana?fecha=YYYY-MM-DD → [{ id, date, time, durationMinutes, status, specialtyId, specialtyName,
 * professionalName, orderId, patient: { id, fullName, initials, historyNumber, diagnoses } }] de lunes a domingo, por
 * fecha y hora. Un terapeuta recibe solo sus citas; neuropediatría y admin, las de todo el centro.
 *
 * Es la única consulta de la agenda: el día, las marcas del calendario y la búsqueda por paciente salen de ella. Se
 * reutiliza 2 minutos por semana para no repetirla al cambiar de día o volver de una ficha.
 * @param {string} lunes  Lunes de la semana (ver mondayOf).
 */
export const getAgendaSemana = (lunes) =>
  memoPorSesion(`agenda:${lunes}`, () => request("/agenda/semana", { query: { fecha: lunes } }), 2 * 60 * 1000);

// ----------------------------------------------------------------- psicólogos (solo admin)
/** GET /profesionales/psicologos → [{ id, fullName, account, specialtyId: "CO" | "AP" | null }] */
export const getPsicologos = () => request("/profesionales/psicologos");

/** PUT /profesionales/{id}/especialidad {specialtyId: "CO" | "AP"} → psicólogo actualizado */
export const asignarEspecialidadPsicologo = (id, specialtyId) =>
  request(`/profesionales/${enc(id)}/especialidad`, { method: "PUT", body: { specialtyId } });

// ----------------------------------------------------------------- búsqueda de pacientes
/**
 * GET /pacientes?q=texto → [{ id, fullName, initials, historyNumber, diagnoses }] (máx. 50, por nombre).
 * Todas las palabras de q deben aparecer en el nombre o en la historia clínica; ignora mayúsculas y tildes.
 */
export const buscarPacientes = (q) => request("/pacientes", { query: { q } });
