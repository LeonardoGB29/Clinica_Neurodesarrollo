import { useCallback, useEffect, useRef, useState } from "react";
import * as api from "../api/clinicaApi";
import { errorMessage } from "../api/client";
import { todayIso } from "../utils/dates";

/**
 * Evaluación del paciente en todas sus terapias a una fecha. Las fechas ya consultadas se reutilizan mientras la pestaña
 * siga abierta; al volver a entrar se piden de nuevo, por si hubo sesiones nuevas.
 *
 * @param {string} patientId
 * @param {string} date  yyyy-MM-dd; vacía mientras se escribe la fecha: se conserva la última evaluación mostrada.
 */
export function useBoardEvaluation(patientId, date) {
  const [state, setState] = useState({ status: "loading", therapies: [], error: null, date: null });
  const [reloadKey, setReloadKey] = useState(0);
  const cache = useRef(new Map());

  useEffect(() => {
    if (!date || date > todayIso()) return undefined;
    const key = `${patientId}|${date}`;
    const cached = cache.current.get(key);
    if (cached) {
      setState({ status: "ready", therapies: cached, error: null, date });
      return undefined;
    }
    let active = true;
    setState({ status: "loading", therapies: [], error: null, date });
    api
      .getEvaluacionJunta(patientId, date)
      .then((therapies) => {
        cache.current.set(key, therapies);
        if (active) setState({ status: "ready", therapies, error: null, date });
      })
      .catch((err) => active && setState({ status: "error", therapies: [], error: errorMessage(err), date }));
    return () => {
      active = false;
    };
  }, [patientId, date, reloadKey]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  return { ...state, reload };
}

/**
 * Informes de junta de un paciente y el borrador de neuropediatría. El borrador vive aquí (y no en la pestaña) para que
 * no se pierda al cambiar de pestaña o de especialidad mientras se redacta.
 *
 * @param {string} patientId
 * @returns {{ status: "loading"|"ready"|"error", error: string|null, reports: object[], draft: object|null,
 *            saving: boolean, actions: object }}
 */
export function useBoardReports(patientId) {
  const [state, setState] = useState({ status: "loading", reports: [], error: null });
  const [draft, setDraft] = useState(null); // { id: null = nuevo, date, report, indications }
  const [saving, setSaving] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setState({ status: "loading", reports: [], error: null });
    api
      .getInformesJunta(patientId)
      .then((reports) => active && setState({ status: "ready", reports, error: null }))
      .catch((err) => active && setState({ status: "error", reports: [], error: errorMessage(err) }));
    return () => {
      active = false;
    };
  }, [patientId, reloadKey]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  const startNew = useCallback(() => setDraft({ id: null, date: todayIso(), report: "", indications: "" }), []);
  const startEdit = useCallback(
    (r) => setDraft({ id: r.id, date: r.date, report: r.report, indications: r.indications ?? "" }),
    []
  );
  const change = useCallback((patch) => setDraft((d) => (d ? { ...d, ...patch } : d)), []);
  const cancel = useCallback(() => setDraft(null), []);

  const save = async () => {
    if (!draft || saving) return null;
    setSaving(true);
    try {
      const body = { date: draft.date || null, report: draft.report, indications: draft.indications };
      const saved = draft.id
        ? await api.corregirInformeJunta(patientId, draft.id, body)
        : await api.crearInformeJunta(patientId, body);
      setDraft(null);
      setState((s) => ({
        status: "ready",
        error: null,
        reports: [saved, ...s.reports.filter((r) => r.id !== saved.id)].sort((a, b) => b.date.localeCompare(a.date)),
      }));
      return { ok: true, id: saved.id, message: draft.id ? "Informe de junta corregido." : "Informe de junta publicado." };
    } catch (err) {
      return { ok: false, message: errorMessage(err) };
    } finally {
      setSaving(false);
    }
  };

  return { ...state, draft, saving, actions: { reload, startNew, startEdit, change, cancel, save } };
}
