import { Activity, Award, ChevronDown, CircleCheck, Lock, NotebookPen } from "lucide-react";
import Badge from "../ui/Badge";
import ProgressBar from "../ui/ProgressBar";
import { formatDate } from "../../utils/dates";
import { successRate } from "../../utils/progress";
import { seriesColor } from "../../utils/theme";

function Field({ icon: Icon, label, text }) {
  return (
    <div>
      <p className="label inline-flex items-center gap-1.5">
        <Icon size={12} className="text-primary-500" />
        {label}
      </p>
      <p className="whitespace-pre-line text-sm leading-relaxed text-slate-700">
        {text || <span className="text-slate-500">Sin registro</span>}
      </p>
    </div>
  );
}

/**
 * Objetivos evaluados en la sesión: los activos y, después, los que se retiraron del ciclo más tarde
 * (el histórico los conserva con el texto que tenían).
 */
function evaluatedObjectives(session, objectives) {
  const active = new Set(objectives.map((o) => o.id));
  const retired = Object.entries(session.evaluations ?? {})
    .filter(([id]) => !active.has(id))
    .map(([id, ev]) => ({ id, text: ev.text ?? "Objetivo retirado", retired: true }));
  return [...objectives, ...retired];
}

/** Registro de una sesión ya guardada (solo lectura) dentro de la ficha en cascada. */
export default function SessionRecord({ session, objectives: activeObjectives, expanded, onToggle, justSaved = false }) {
  const objectives = evaluatedObjectives(session, activeObjectives);
  return (
    <li id={`sesion-${session.number}`} className="relative pl-11">
      <span className="absolute left-0 top-1 grid h-8 w-8 place-items-center rounded-full bg-primary-500 text-xs font-bold text-white ring-4 ring-white">
        {session.number}
      </span>

      <div
        className={`rounded-xl border transition ${
          justSaved ? "border-emerald-300 bg-emerald-50/40 ring-4 ring-emerald-100" : "border-slate-200 bg-slate-50/70"
        }`}
      >
        <button
          type="button"
          onClick={onToggle}
          aria-expanded={expanded}
          className="flex w-full items-center gap-3 px-4 py-3 text-left"
        >
          <div className="min-w-0 flex-1">
            <p className="font-semibold text-navy">
              Sesión {session.number}{" "}
              <span className="font-normal text-slate-500">· {formatDate(session.date)}</span>
            </p>
            <p className="truncate text-xs text-slate-500">{session.professionalName}</p>
          </div>

          {!expanded && (
            <div className="hidden items-center gap-1.5 sm:flex">
              {objectives.map((o, i) => {
                const v = successRate(session.evaluations?.[o.id]);
                return (
                  <span
                    key={o.id}
                    className="inline-flex items-center gap-1 rounded-full bg-white px-2 py-0.5 text-xs font-semibold text-slate-700 ring-1 ring-slate-200"
                    title={o.retired ? `${o.text} (retirado)` : o.text}
                  >
                    <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: seriesColor(i) }} />
                    {v === null ? "—" : `${v}%`}
                  </span>
                );
              })}
            </div>
          )}

          {justSaved && (
            <Badge tone="success">
              <CircleCheck size={11} /> Guardada ahora
            </Badge>
          )}
          <Badge tone="neutral">
            <Lock size={11} /> Solo lectura
          </Badge>
          <ChevronDown size={16} className={`shrink-0 text-slate-400 transition ${expanded ? "rotate-180" : ""}`} />
        </button>

        {/* Plegado en pantalla, pero presente en el DOM para que salga completo en el informe impreso. */}
        <div className={`space-y-4 border-t border-slate-200 px-4 py-4 ${expanded ? "" : "hidden print:block"}`}>
            <div>
              <p className="label">Evaluación de objetivos</p>
              <ul className="space-y-2">
                {objectives.map((o, i) => {
                  const ev = session.evaluations?.[o.id];
                  const v = successRate(ev);
                  // Pasos evaluados en esta sesión, con el texto que tenían al guardarla.
                  const steps = Object.entries(session.stepEvaluations ?? {}).filter(
                    ([, sev]) => sev.objectiveId === o.id
                  );
                  return (
                    <li key={o.id} className="text-sm">
                    <div className="grid grid-cols-[auto_1fr_auto] items-center gap-3">
                      <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: seriesColor(i) }} />
                      <div className="min-w-0">
                        <p className="truncate text-slate-700" title={o.text}>
                          {o.text}
                          {o.retired && (
                            <span className="ml-1.5 rounded bg-slate-200 px-1.5 py-0.5 text-[10px] font-semibold uppercase text-slate-600">
                              Retirado
                            </span>
                          )}
                        </p>
                        {v !== null && <ProgressBar value={v} color={seriesColor(i)} size="sm" className="mt-1" />}
                      </div>
                      <span className="text-right text-xs tabular-nums">
                        {v === null ? (
                          <span className="text-slate-500">No evaluado (desde S{o.addedInSession})</span>
                        ) : (
                          <>
                            <span className="font-bold text-navy">{v}%</span>
                            <span className="block text-slate-500">
                              {ev.hits} de {ev.total}
                            </span>
                          </>
                        )}
                      </span>
                    </div>
                    {steps.length > 0 && (
                      <ul className="mt-1.5 space-y-1 border-l-2 border-slate-200 pl-3 ml-1">
                        {steps.map(([stepId, sev]) => {
                          const sv = successRate(sev);
                          return (
                            <li key={stepId} className="grid grid-cols-[1fr_auto] items-center gap-3 text-xs">
                              <span className="text-slate-600">Paso: {sev.text}</span>
                              <span className="tabular-nums text-slate-500">
                                <span className="font-semibold text-navy">{sv === null ? "—" : `${sv}%`}</span> ·{" "}
                                {sev.hits} de {sev.total}
                              </span>
                            </li>
                          );
                        })}
                      </ul>
                    )}
                    </li>
                  );
                })}
              </ul>
            </div>
            <Field icon={Activity} label="Actividad realizada / Evolución" text={session.activity} />
            <Field icon={Award} label="Logro" text={session.achievement} />
            <Field icon={NotebookPen} label="Observaciones y recomendaciones" text={session.observations} />
        </div>
      </div>
    </li>
  );
}
