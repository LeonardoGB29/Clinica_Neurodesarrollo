import { FilePlus2, FileText, Pencil, Save } from "lucide-react";
import { formatLongDate, todayIso } from "../../utils/dates";
import Badge from "../ui/Badge";
import Button from "../ui/Button";
import Card from "../ui/Card";
import { ListEmpty, ListError, ListLoading } from "../ui/ListState";

const MAX_REPORT = 10000;
const MAX_INDICATIONS = 5000;

/** Formulario de neuropediatría: informe nuevo o corrección de uno propio. */
function BoardReportForm({ draft, saving, onChange, onSave, onCancel }) {
  const submit = (e) => {
    e.preventDefault();
    onSave();
  };
  return (
    <form onSubmit={submit} className="space-y-4 rounded-xl border border-primary-100 bg-primary-50/40 p-4">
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

function BoardReport({ report, isLatest, onEdit }) {
  return (
    <article className="rounded-xl border border-slate-200 p-4">
      <header className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <h3 className="font-semibold text-navy">Junta del {formatLongDate(report.date)}</h3>
          <p className="mt-0.5 text-xs text-slate-500">
            {report.authorName} · Neuropediatría{report.updatedAt && " · corregido"}
          </p>
        </div>
        <div className="flex items-center gap-2">
          {isLatest && <Badge tone="accent">Más reciente</Badge>}
          {onEdit && (
            <Button variant="outline" size="sm" icon={Pencil} onClick={onEdit}>
              Corregir
            </Button>
          )}
        </div>
      </header>
      <p className="mt-3 whitespace-pre-wrap break-words text-sm leading-relaxed text-slate-700">{report.report}</p>
      {report.indications && (
        <div className="mt-4 rounded-lg border border-accent-100 bg-accent-50 p-3">
          <p className="text-xs font-semibold uppercase tracking-wide text-accent-700">Indicaciones para las terapias</p>
          <p className="mt-1 whitespace-pre-wrap break-words text-sm leading-relaxed text-slate-700">{report.indications}</p>
        </div>
      )}
    </article>
  );
}

/**
 * Informes de junta del paciente (uno por junta, el más reciente primero). Neuropediatría los redacta; los terapeutas y
 * admin los leen. `board` es el resultado de useBoardReports.
 */
export default function BoardReports({ board, patientName, canWrite, notify }) {
  const { status, error, reports, draft, saving, actions } = board;
  const save = async () => {
    const result = await actions.save();
    if (result) notify(result);
  };

  return (
    <Card
      title="Informe de junta"
      subtitle={`${patientName} · ${canWrite ? "lo leen todas las terapias del paciente" : "redactado por neuropediatría · solo lectura"}`}
      icon={FileText}
      actions={
        canWrite &&
        !draft &&
        status === "ready" && (
          <Button icon={FilePlus2} onClick={actions.startNew}>
            Redactar informe
          </Button>
        )
      }
    >
      {status === "loading" && <ListLoading message="Cargando los informes de junta…" />}
      {status === "error" && (
        <ListError title="No se pudieron cargar los informes de junta" message={error} onRetry={actions.reload} />
      )}
      {status === "ready" && (
        <div className="space-y-4">
          {draft && (
            <BoardReportForm
              draft={draft}
              saving={saving}
              onChange={actions.change}
              onSave={save}
              onCancel={actions.cancel}
            />
          )}
          {reports
            .filter((r) => r.id !== draft?.id)
            .map((r) => (
              <BoardReport
                key={r.id}
                report={r}
                isLatest={r.id === reports[0].id}
                onEdit={r.editable && !draft ? () => actions.startEdit(r) : undefined}
              />
            ))}
          {!reports.length && !draft && (
            <ListEmpty icon={FileText}>Aún no hay informes de junta de este paciente.</ListEmpty>
          )}
        </div>
      )}
    </Card>
  );
}
