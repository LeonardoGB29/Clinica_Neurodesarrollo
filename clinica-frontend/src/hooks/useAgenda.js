import { useCallback, useEffect, useMemo, useState } from "react";
import * as api from "../api/clinicaApi";
import { errorMessage } from "../api/client";
import { mondayOf } from "../utils/dates";

/**
 * Datos de la agenda con una sola consulta por semana (GET /agenda/semana). De ella salen las citas del día elegido y
 * las marcas del calendario; cambiar de día dentro de la misma semana no vuelve a consultar.
 *
 * @param {string} date  Día seleccionado (yyyy-MM-dd).
 * @returns {{ week: {status: "loading"|"ready"|"error", items: object[], error: string|null}, day: typeof week,
 *            counts: Record<string, number>, reload: () => void }}
 */
export function useAgenda(date) {
  const monday = mondayOf(date);
  const [week, setWeek] = useState({ status: "loading", items: [], error: null });
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setWeek({ status: "loading", items: [], error: null });
    api
      .getAgendaSemana(monday)
      .then((items) => active && setWeek({ status: "ready", items, error: null }))
      .catch((err) => active && setWeek({ status: "error", items: [], error: errorMessage(err) }));
    return () => {
      active = false;
    };
  }, [monday, reloadKey]);

  const day = useMemo(() => ({ ...week, items: week.items.filter((a) => a.date === date) }), [week, date]);
  const counts = useMemo(() => {
    const totals = {};
    week.items.forEach((a) => {
      totals[a.date] = (totals[a.date] ?? 0) + 1;
    });
    return totals;
  }, [week]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  return { week, day, counts, reload };
}
