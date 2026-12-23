import { useEffect, useMemo, useState } from "react";
import { CalendarSearch, Search, X } from "lucide-react";
import { capitalize, formatLongDate, mondayOf, todayIso } from "../../utils/dates";
import Button from "../ui/Button";
import Card from "../ui/Card";
import { ListEmpty, ListError, ListLoading } from "../ui/ListState";
import AppointmentRow from "./AppointmentRow";

/**
 * Búsqueda en la agenda por paciente (nombre o historia clínica): muestra los días en que tiene sesión,
 * en la semana del día elegido en el calendario.
 */
export function PatientAgendaSearchBar({ onSearch, term }) {
  const [input, setInput] = useState(term);
  useEffect(() => setInput(term), [term]);

  const submit = (e) => {
    e.preventDefault();
    onSearch(input.trim());
  };
  const clear = () => {
    setInput("");
    onSearch("");
  };

  return (
    <form onSubmit={submit} className="mb-4 flex gap-2" role="search">
      <label className="relative flex-1">
        <span className="sr-only">Buscar en la agenda por paciente</span>
        <Search size={15} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="¿Qué días tiene sesión? Nombre o historia clínica del paciente…"
          className="input pl-9 pr-9"
          autoComplete="off"
        />
        {input && (
          <button
            type="button"
            onClick={clear}
            className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
            aria-label="Limpiar búsqueda"
          >
            <X size={14} />
          </button>
        )}
      </label>
      <Button type="submit" icon={Search}>
        Buscar
      </Button>
    </form>
  );
}

/** Texto sin tildes y en minúsculas, para comparar nombres. */
const plain = (text) => (text ?? "").normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase();

/** Pacientes cuyo nombre contiene todas las palabras (en cualquier orden) o cuya historia clínica es el texto. */
function matchesPatient(patient, term) {
  const name = plain(patient.fullName);
  const text = plain(term).trim();
  return plain(patient.historyNumber) === text || text.split(/\s+/).every((word) => name.includes(word));
}

/** Resultados agrupados por día, filtrados de la semana ya cargada (`state`); "Ver día" lleva el calendario a esa fecha. */
export function PatientAgendaResults({ term, date, state, onRetry, onOpen, onShowDay, showSpecialty }) {
  const week = mondayOf(date);

  const days = useMemo(() => {
    const map = new Map();
    state.items
      .filter((a) => matchesPatient(a.patient, term))
      .forEach((a) => map.set(a.date, [...(map.get(a.date) ?? []), a]));
    return [...map.entries()];
  }, [state.items, term]);
  const today = todayIso();

  return (
    <Card
      title="Días con sesión"
      subtitle={`Pacientes que coinciden con "${term}" · semana del ${formatLongDate(week)}`}
      icon={CalendarSearch}
    >
      {state.status === "loading" && <ListLoading message="Buscando sesiones…" />}
      {state.status === "error" && (
        <ListError title="No se pudo buscar" message={state.error} onRetry={onRetry} />
      )}
      {state.status === "ready" &&
        (days.length ? (
          <ol className="space-y-4">
            {days.map(([date, items]) => (
              <li key={date}>
                <div className="mb-2 flex items-center justify-between gap-2">
                  <p className={`text-sm font-semibold ${date === today ? "text-accent-700" : "text-navy"}`}>
                    {capitalize(formatLongDate(date))}
                    {date === today && " · hoy"}
                  </p>
                  <Button variant="ghost" size="sm" onClick={() => onShowDay(date)}>
                    Ver día
                  </Button>
                </div>
                <ul className="space-y-2">
                  {items.map((a) => (
                    <AppointmentRow
                      key={a.id}
                      appointment={a}
                      onOpen={onOpen}
                      showSpecialty={showSpecialty}
                      isNext={false}
                      pastDay={date < today}
                    />
                  ))}
                </ul>
              </li>
            ))}
          </ol>
        ) : (
          <ListEmpty>No hay sesiones de ese paciente esta semana. Elige otro día en el calendario para ver su semana.</ListEmpty>
        ))}
    </Card>
  );
}
