import { useState } from "react";
import { FilePlus2, FileText, Pencil, Save } from "lucide-react";
import { useBoardEvaluation } from "../../hooks/useBoardReports";
import { formatDate, formatLongDate, todayIso } from "../../utils/dates";
import { patientSummary } from "../../utils/patient";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import Button from "../ui/Button";
import Card from "../ui/Card";
import { ListEmpty, ListError, ListLoading } from "../ui/ListState";
import BoardEvaluation from "./BoardEvaluation";

const MAX_REPORT = 10000;
const MAX_INDICATIONS = 5000;

/** Formulario de neuropediatría: informe nuevo o corrección de uno propio. */
function BoardReportForm({ draft, saving, onChange, onSave, onCancel }) {
  const submit = (e) => {
    e.preventDefault();
    onSave();
  };
  return (
    <form onSubmit={submit} className="space-y-4">
      <div className="max-w-52">
        <label htmlFor="junta-fecha" className="label">
          Fecha de la junta
        </label>
        <input
          id="junta-fecha"
          type="date"
          className="input"
          max={todayIso()}
          value={draft.date}
          onChange={(e) => onChange({ date: e.target.value })}
          required
        />
      </div>
      <div>
        <label htmlFor="junta-informe" className="label">
          Informe <span className="text-accent-600">*</span>
        </label>
        <textarea
          id="junta-informe"
          rows={8}
          className="input resize-y"
          maxLength={MAX_REPORT}
          value={draft.report}
          onChange={(e) => onChange({ report: e.target.value })}
          placeholder="Estado del paciente, lo conversado en la junta y conclusiones…"
        />
      </div>
      <div>
        <label htmlFor="junta-indicaciones" className="label">
          Indicaciones para las terapias
        </label>
        <textarea
          id="junta-indicaciones"
          rows={4}
          className="input resize-y"
          maxLength={MAX_INDICATIONS}
          value={draft.indications}
          onChange={(e) => onChange({ indications: e.target.value })}
          placeholder="Qué debe ajustar o priorizar cada terapia…"
        />
      </div>
      <div className="flex flex-wrap justify-end gap-2">
        <Button variant="outline" onClick={onCancel} disabled={saving}>
          Cancelar
        </Button>
        <Button type="submit" icon={Save} disabled={saving || !draft.report.trim() || !draft.date}>
          {saving ? "Guardando…" : draft.id ? "Guardar corrección" : "Publicar informe"}
        </Button>
      </div>
    </form>
  );
}

/** Informe publicado: lo conversado en la junta y lo que debe ajustar cada terapia. */
function BoardReport({ report, onEdit }) {
  return (
    <article className="space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <p className="text-xs text-slate-500">
          {report.authorName} · Neuropediatría{report.updatedAt && " · corregido"}
        </p>
        {onEdit && (
          <Button variant="outline" size="sm" icon={Pencil} onClick={onEdit}>
            Corregir
          </Button>
        )}
      </div>
      {report.indications && (
        <div className="rounded-lg border border-accent-100 bg-accent-50 p-3">
          <p className="text-xs font-semibold uppercase tracking-wide text-accent-700">Indicaciones para las terapias</p>
          <p className="mt-1 whitespace-pre-wrap break-words text-sm leading-relaxed text-slate-700">{report.indications}</p>
        </div>
      )}
      <div>
        <p className="label">Informe</p>
        <p className="whitespace-pre-wrap break-words text-sm leading-relaxed text-slate-700">{report.report}</p>
      </div>
    </article>
  );
}

/** Cabecera de la junta: el paciente y las juntas que tuvo; al elegir una se ve su informe y cómo estaba ese día. */
function BoardHeader({ patient, reports, selectedId, onSelect, action, locked }) {
  const chip = (id, label) => (
    <button
      key={id ?? "today"}
      type="button"
      onClick={() => onSelect(id)}
      disabled={locked}
      aria-pressed={selectedId === id}
      className={`rounded-full px-3 py-1 text-xs font-semibold ring-1 transition disabled:cursor-not-allowed disabled:opacity-50 ${
        selectedId === id ? "bg-primary-600 text-white ring-primary-600" : "bg-white text-slate-600 ring-slate-200 hover:ring-primary-300"
      }`}
    >
      {label}
    </button>
  );
  return (
    <section className="card overflow-hidden">
      <div className="h-1.5 bg-linear-to-r from-primary-500 via-primary-300 to-accent-500" />
      <div className="flex flex-wrap items-start justify-between gap-4 p-5">
        <div className="flex min-w-0 items-start gap-4">
          <Avatar initials={patient.initials} size="xl" tone="soft" />
          <div className="min-w-0">
            <p className="label">Informe de junta</p>
            <h1 className="text-xl font-bold leading-tight text-navy">{patient.fullName}</h1>
            <p className="mt-1 text-sm text-slate-500">{patientSummary(patient)}</p>
            <div className="mt-2 flex flex-wrap gap-1.5">
              {patient.diagnoses.map((d) => (
                <Badge key={d} tone="navy">
                  {d}
                </Badge>
              ))}
            </div>
          </div>
        </div>
        {action}
      </div>
      <div className="flex flex-wrap items-center gap-2 border-t border-slate-100 px-5 py-3">
        <span className="text-xs font-semibold text-navy">Ver:</span>
        {chip(null, "Estado actual")}
        {reports.map((r) => chip(r.id, `Junta ${formatDate(r.date)}`))}
      </div>
    </section>
  );
}

/**
 * Informe de junta del paciente: la evaluación de todas sus terapias a la fecha de la junta y, al lado, lo que redactó
 * neuropediatría. Los terapeutas y admin solo leen. `board` es el resultado de useBoardReports.
 */
export default function BoardReports({ board, patient, specialties, canWrite, notify }) {
  const { status, error, reports, draft, saving, actions } = board;
  /** undefined = sin elegir (se abre la última junta); null = estado actual, sin informe. */
  const [chosen, setChosen] = useState(undefined);
  const selected = chosen === null ? null : (reports.find((r) => r.id === chosen) ?? reports[0] ?? null);
  const loaded = status === "ready";
  const date = draft ? draft.date : loaded ? (selected?.date ?? todayIso()) : "";
  const evaluation = useBoardEvaluation(patient.id, date);

  const save = async () => {
    const result = await actions.save();
    if (!result) return;
    if (result.ok) setChosen(result.id);
    notify(result);
  };

  if (status === "loading") return <ListLoading message="Cargando los informes de junta…" />;
  if (status === "error") {
    return <ListError title="No se pudieron cargar los informes de junta" message={error} onRetry={actions.reload} />;
  }

  return (
    <>
      <BoardHeader
        patient={patient}
        reports={reports}
        selectedId={draft ? draft.id : (selected?.id ?? null)}
        onSelect={setChosen}
        locked={Boolean(draft)}
        action={
          canWrite &&
          !draft && (
            <Button icon={FilePlus2} onClick={actions.startNew}>
              Redactar informe
            </Button>
          )
        }
      />
      <div className="grid items-start gap-6 xl:grid-cols-5">
        <div className="min-w-0 xl:col-span-3">
          <BoardEvaluation evaluation={evaluation} specialties={specialties} />
        </div>
        <Card
          className="min-w-0 xl:sticky xl:top-20 xl:col-span-2 xl:max-h-[calc(100vh-6rem)] xl:overflow-y-auto"
          title={draft ? (draft.id ? "Corregir informe" : "Nuevo informe") : selected ? `Junta del ${formatLongDate(selected.date)}` : "Informe"}
          subtitle={canWrite ? "Lo leen todas las terapias del paciente" : "Redactado por neuropediatría · solo lectura"}
          icon={FileText}
        >
          {draft ? (
            <BoardReportForm draft={draft} saving={saving} onChange={actions.change} onSave={save} onCancel={actions.cancel} />
          ) : selected ? (
            <BoardReport report={selected} onEdit={selected.editable ? () => actions.startEdit(selected) : undefined} />
          ) : (
            <ListEmpty icon={FileText}>
              {reports.length ? "Elige una junta para leer su informe." : "Aún no hay informes de junta de este paciente."}
            </ListEmpty>
          )}
        </Card>
      </div>
    </>
  );
}
