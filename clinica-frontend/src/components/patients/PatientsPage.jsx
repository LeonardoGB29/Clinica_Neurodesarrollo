import { useState } from "react";
import { ChevronRight, Search, Users, X } from "lucide-react";
import { usePatientList } from "../../hooks/usePatientList";
import AppShell from "../layout/AppShell";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import Button from "../ui/Button";
import Card from "../ui/Card";
import DiagnosisLine from "../ui/DiagnosisLine";
import { ListEmpty, ListError, ListLoading } from "../ui/ListState";

function PatientRow({ patient, onOpen }) {
  return (
    <li>
      <button
        type="button"
        onClick={() => onOpen(patient.id)}
        className="flex w-full items-center gap-3 rounded-xl border border-slate-200 bg-white p-3 text-left transition hover:border-primary-200 hover:shadow-card focus:outline-none focus-visible:ring-4 focus-visible:ring-primary-100"
      >
        <Avatar initials={patient.initials} size="md" tone="soft" />
        <div className="min-w-0 flex-1">
          <p className="truncate font-semibold text-navy">{patient.fullName}</p>
          <p className="truncate text-xs text-slate-500">{patient.historyNumber}</p>
          <DiagnosisLine diagnoses={patient.diagnoses} />
        </div>
        {patient.times?.length > 0 && <Badge tone="primary">Hoy {patient.times.join(" · ")}</Badge>}
        <ChevronRight size={16} className="shrink-0 text-slate-300" />
      </button>
    </li>
  );
}

/**
 * Pacientes: por defecto los citados hoy; al buscar por nombre o historia clínica se listan las
 * coincidencias de todo el centro. Elegir uno abre su ficha de evolución.
 */
export default function PatientsPage({ session, onLogout, onNavigate, onOpenPatient }) {
  const [input, setInput] = useState("");
  const [term, setTerm] = useState(""); // búsqueda enviada; vacío = pacientes de hoy
  const { state, reload } = usePatientList(term);
  const searching = term !== "";

  const submit = (e) => {
    e.preventDefault();
    setTerm(input.trim());
  };
  const clear = () => {
    setInput("");
    setTerm("");
  };

  return (
    <AppShell session={session} view="patients" onNavigate={onNavigate} onLogout={onLogout} crumbs={[{ label: "Pacientes" }]}>
      <div className="mx-auto max-w-3xl">
        <Card
          title={searching ? "Resultados de la búsqueda" : "Pacientes de hoy"}
          subtitle={
            searching
              ? `Pacientes del centro que coinciden con "${term}"`
              : "Citados hoy · busca por nombre o historia clínica para encontrar a cualquier otro paciente"
          }
          icon={Users}
        >
          <form onSubmit={submit} className="mb-4 flex gap-2" role="search">
            <label className="relative flex-1">
              <span className="sr-only">Buscar paciente por nombre o historia clínica</span>
              <Search size={15} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
              <input
                type="text"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                placeholder="Buscar paciente por nombre o HC…"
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

          {state.status === "loading" && (
            <ListLoading message={searching ? "Buscando…" : "Cargando los pacientes de hoy…"} />
          )}
          {state.status === "error" && (
            <ListError title="No se pudo cargar la lista" message={state.error} onRetry={reload} />
          )}
          {state.status === "ready" &&
            (state.items.length ? (
              <>
                <p className="mb-2 text-xs text-slate-500" aria-live="polite">
                  {state.items.length} {state.items.length === 1 ? "paciente" : "pacientes"}
                </p>
                <ul className="space-y-2">
                  {state.items.map((p) => (
                    <PatientRow key={p.id} patient={p} onOpen={onOpenPatient} />
                  ))}
                </ul>
              </>
            ) : (
              <ListEmpty>
                {searching
                  ? `No se encontró ningún paciente para "${term}".`
                  : "No hay pacientes citados para hoy. Usa el buscador para encontrar a otro paciente."}
              </ListEmpty>
            ))}
        </Card>
      </div>
    </AppShell>
  );
}
