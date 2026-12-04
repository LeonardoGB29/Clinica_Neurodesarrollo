import { useCallback, useEffect, useRef, useState } from "react";
import * as api from "../api/clinicaApi";
import { errorMessage } from "../api/client";

/**
 * Datos de la agenda: citas del día seleccionado (GET /agenda?fecha=) y cantidad de citas por día del mes
 * visible (GET /agenda/resumen?mes=, para marcar el calendario).
 *
 * @param {object} options
 * @param {string} options.date   Día seleccionado (yyyy-MM-dd).
 * @param {string} options.month  Mes visible (yyyy-MM).
 * @param {(message: string) => void} [options.onError]  Errores no bloqueantes (el resumen del mes).
 * @returns {{ day: {status: "loading"|"ready"|"error", items: object[], error: string|null},
 *            counts: Record<string, number>, reload: () => void }}
 */
export function useAgenda({ date, month, onError }) {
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
      .getAgendaResumen(month)
      .then((days) => active && setCounts(Object.fromEntries(days.map((d) => [d.date, d.total]))))
      .catch((err) => {
        if (!active) return;
        setCounts({});
        onErrorRef.current?.(`No se pudo cargar el resumen del mes: ${errorMessage(err)}`);
      });
    return () => {
      active = false;
    };
  }, [month, reloadKey]);

  const reload = useCallback(() => setReloadKey((k) => k + 1), []);
  return { day, counts, reload };
}
