import { useCallback, useEffect, useRef, useState } from "react";
import * as api from "../api/clinicaApi";
import { errorMessage } from "../api/client";
import { mondayOf } from "../utils/dates";

/**
 * Datos de la agenda: citas del día seleccionado (GET /agenda?fecha=) y cantidad de citas por día de la
 * semana de ese día (GET /agenda/resumen?fecha=, para marcar el calendario).
 *
 * @param {object} options
 * @param {string} options.date   Día seleccionado (yyyy-MM-dd).
 * @param {(message: string) => void} [options.onError]  Errores no bloqueantes (el resumen de la semana).
 * @returns {{ day: {status: "loading"|"ready"|"error", items: object[], error: string|null},
 *            counts: Record<string, number>, reload: () => void }}
 */
export function useAgenda({ date, onError }) {
  const week = mondayOf(date);
  const [day, setDay] = useState({ status: "loading", items: [], error: null });
  const [counts, setCounts] = useState({});
  const [reloadKey, setReloadKey] = useState(0);

  const onErrorRef = useRef(onError);
  useEffect(() => {
    onErrorRef.current = onError;
  }, [onError]);

  useEffect(() => {
    let active = true;
    setDay((s) => ({ ...s, status: "loading", error: null }));
    api
      .getAgenda(date)
      .then((items) => active && setDay({ status: "ready", items, error: null }))
      .catch((err) => active && setDay({ status: "error", items: [], error: errorMessage(err) }));
    return () => {
      active = false;
    };
  }, [date, reloadKey]);

  // Si el resumen falla, el calendario sigue funcionando sin marcas.
  useEffect(() => {
    let active = true;
    api
      .getAgendaResumen(week)
      .then((days) => active && setCounts(Object.fromEntries(days.map((d) => [d.date, d.total]))))
      .catch((err) => {
        if (!active) return;
        setCounts({});
        onErrorRef.current?.(`No se pudo cargar el resumen de la semana: ${errorMessage(err)}`);
      });
    return () => {
      active = false;
    };
  }, [week, reloadKey]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  return { day, counts, reload };
}
