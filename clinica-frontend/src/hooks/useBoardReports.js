import { useCallback, useEffect, useState } from "react";
import * as api from "../api/clinicaApi";
import { errorMessage } from "../api/client";
import { todayIso } from "../utils/dates";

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
      return { ok: true, message: draft.id ? "Informe de junta corregido." : "Informe de junta publicado." };
    } catch (err) {
      return { ok: false, message: errorMessage(err) };
    } finally {
      setSaving(false);
    }
  };

  return { ...state, draft, saving, actions: { reload, startNew, startEdit, change, cancel, save } };
}
