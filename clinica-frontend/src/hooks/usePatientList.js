import { useCallback, useEffect, useState } from "react";
import * as api from "../api/clinicaApi";
import { errorMessage } from "../api/client";
import { todayIso } from "../utils/dates";

/** Citas de hoy → un paciente por fila; si tiene varias citas se juntan sus horas en `times`. */
export function toTodaysPatients(appointments) {
  const byId = new Map();
  appointments.forEach((a) => {
    const entry = byId.get(a.patient.id) ?? { ...a.patient, times: [] };
    entry.times.push(a.time.slice(0, 5));
    byId.set(a.patient.id, entry);
  });
  return [...byId.values()];
}

/**
 * Lista de la pantalla Pacientes: sin término, los pacientes citados hoy (GET /agenda);
 * con término, las coincidencias de todo el centro por nombre o historia clínica (GET /pacientes?q=).
 *
 * @param {string} term  Búsqueda enviada ("" = pacientes de hoy).
 * @returns {{ state: {status: "loading"|"ready"|"error", items: object[], error: string|null}, reload: () => void }}
 */
export function usePatientList(term) {
  const [state, setState] = useState({ status: "loading", items: [], error: null });
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setState((s) => ({ ...s, status: "loading", error: null }));
    const request = term ? api.buscarPacientes(term) : api.getAgenda(todayIso()).then(toTodaysPatients);
    request
      .then((items) => active && setState({ status: "ready", items, error: null }))
      .catch((err) => active && setState({ status: "error", items: [], error: errorMessage(err) }));
    return () => {
      active = false;
    };
  }, [term, reloadKey]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  return { state, reload };
}
