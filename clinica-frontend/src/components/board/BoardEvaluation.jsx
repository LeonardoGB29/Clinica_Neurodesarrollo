import { useState } from "react";
import { ChevronDown, ClipboardCheck, ListChecks, Quote, Target, TriangleAlert, Users } from "lucide-react";
import { formatDate } from "../../utils/dates";
import { computeGas, lastDelta, lastScore, scoreSeries } from "../../utils/progress";
import CycleChart from "../dashboard/CycleChart";
import { DeltaBadge } from "../dashboard/ProgressDashboard";
import Badge from "../ui/Badge";
import Button from "../ui/Button";
import Card from "../ui/Card";
import { ListEmpty, ListError, ListLoading } from "../ui/ListState";
import RingProgress from "../ui/RingProgress";
import Sparkline from "../ui/Sparkline";

const FALLBACK_COLOR = "#0083A8";

/** Resultado de un objetivo a la fecha: nivel, cambio desde la sesión anterior y lugar respecto a la meta. */
function measure(objective, sessions) {
  const score = lastScore(sessions, objective.id);
  return {
    ...objective,
    score,
    delta: lastDelta(sessions, objective.id),
    gas: computeGas(score, objective.baseline, objective.target),
    history: scoreSeries(sessions, objective.id)
      .map((p) => p.value)
      .filter((v) => v !== null),
  };
}

function Stat({ icon: Icon, label, value, tone = "text-primary-600" }) {
  return (
    <div className="rounded-xl border border-slate-200 p-3">
      <p className="flex items-center gap-1.5 text-xs text-slate-500">
        <Icon size={14} className={`shrink-0 ${tone}`} />
        {label}
      </p>
      <p className="mt-1 text-2xl font-bold tabular-nums text-navy">{value}</p>
    </div>
  );
}

/** Barra 0-100 con el nivel actual y dos marcas: línea base (gris) y meta (azul oscuro). */
function GoalBar({ objective, color }) {
  const { score, baseline, target } = objective;
  return (
    <div
      className="relative h-3 flex-1 rounded-full bg-slate-100"
      role="img"
      aria-label={`${score === null ? "Sin evaluar" : `Nivel actual ${score}%`}, línea base ${baseline}%, meta ${target}%`}
    >
      <div className="h-3 rounded-full" style={{ width: `${score ?? 0}%`, backgroundColor: color }} />
      <span className="absolute -top-1 h-5 w-0.5 -translate-x-1/2 bg-slate-400" style={{ left: `${baseline}%` }} />
      <span className="absolute -top-1 h-5 w-1 -translate-x-1/2 rounded bg-navy" style={{ left: `${target}%` }} />
    </div>
  );
}

function ObjectiveRow({ objective, color }) {
  const { score, delta, gas, history, baseline, target } = objective;
  return (
    <li>
      <div className="flex flex-wrap items-start justify-between gap-x-3 gap-y-1">
        <p className="min-w-0 flex-1 basis-60 break-words text-sm font-medium leading-snug text-slate-800">{objective.text}</p>
        {gas ? <Badge tone={gas.level === 0 ? "primary" : gas.tone}>{gas.label}</Badge> : <Badge>Sin evaluar</Badge>}
      </div>
      <div className="mt-3 flex items-center gap-3">
        <GoalBar objective={objective} color={color} />
        <span className="w-11 text-right text-sm font-bold tabular-nums text-navy">{score === null ? "—" : `${score}%`}</span>
        <span className="hidden w-20 sm:block">
          {history.length > 1 && <Sparkline data={history} color={color} width={80} height={26} />}
        </span>
      </div>
      <p className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-slate-500">
        <span>Línea base {baseline}%</span>
        <span>Meta {target}%</span>
        <DeltaBadge delta={delta} />
      </p>
    </li>
  );
}

function TherapyCard({ therapy, specialty }) {
  const [open, setOpen] = useState(false);
  const { cycle, sessions, objectives, level } = therapy;
  const color = specialty?.color ?? FALLBACK_COLOR;
  const last = sessions[sessions.length - 1];
  const chartId = `junta-grafico-${therapy.specialtyId}`;
  const notes = last ? [["Logro", last.achievement], ["Observaciones", last.observations]].filter(([, text]) => text) : [];
  return (
    <section className="rounded-2xl border border-slate-200 p-4 lg:p-5" style={{ borderLeftWidth: 5, borderLeftColor: color }}>
      <header className="flex items-center gap-4">
        <RingProgress value={level ?? 0} size={68} stroke={7} color={color}>
          <span className="text-sm font-bold text-navy">{level === null ? "—" : `${level}%`}</span>
        </RingProgress>
        <div className="min-w-0 flex-1">
          <h3 className="text-base font-semibold text-navy">{specialty?.name ?? therapy.specialtyId}</h3>
          <p className="mt-0.5 text-sm text-slate-500">{therapy.professionalName}</p>
          <p className="mt-1 text-xs text-slate-500">
            {sessions.length} de {cycle.totalSessions} sesiones
            {last && ` · última: ${formatDate(last.date)}`}
            {cycle.status === "closed" && ` · ciclo cerrado${cycle.closedAt ? ` el ${formatDate(cycle.closedAt)}` : ""}`}
          </p>
        </div>
      </header>

      {objectives.length ? (
        <ul className="mt-5 space-y-5">
          {objectives.map((o) => (
            <ObjectiveRow key={o.id} objective={o} color={color} />
          ))}
        </ul>
      ) : (
        <p className="mt-4 text-sm text-slate-500">Sin objetivos en el ciclo.</p>
      )}

      {notes.length > 0 && (
        <div className="mt-5 flex gap-2.5 rounded-xl bg-surface px-4 py-3 text-sm leading-relaxed text-slate-600">
          <Quote size={14} className="mt-1 shrink-0 text-primary-400" />
          <div className="min-w-0 space-y-1">
            {notes.map(([label, text]) => (
              <p key={label} className="whitespace-pre-wrap break-words">
                <span className="font-semibold text-navy">{label}:</span> {text}
              </p>
            ))}
          </div>
        </div>
      )}

      {objectives.length > 0 && sessions.length > 0 && (
        <>
          <Button
            variant="ghost"
            size="sm"
            icon={ChevronDown}
            onClick={() => setOpen((o) => !o)}
            aria-expanded={open}
            aria-controls={chartId}
            className={`mt-3 [&>svg]:transition ${open ? "[&>svg]:rotate-180" : ""}`}
          >
            {open ? "Ocultar gráfico" : "Ver gráfico por sesión"}
          </Button>
          <div id={chartId} className="mt-3" hidden={!open}>
            {open && <CycleChart objectives={objectives} sessions={sessions} cycle={cycle} />}
          </div>
        </>
      )}
    </section>
  );
}

/** Evaluación del paciente en todas sus terapias a la fecha de la junta (resultado de useBoardEvaluation). */
export default function BoardEvaluation({ evaluation, specialties }) {
  const { status, error, date, reload } = evaluation;
  const therapies = evaluation.therapies.map((t) => {
    const objectives = t.cycle.objectives.map((o) => measure(o, t.sessions));
    const scores = objectives.map((o) => o.score).filter((v) => v !== null);
    const level = scores.length ? Math.round(scores.reduce((a, b) => a + b, 0) / scores.length) : null;
    return { ...t, objectives, level };
  });
  const evaluated = therapies.flatMap((t) => t.objectives).filter((o) => o.gas);
  const onTrack = evaluated.filter((o) => o.gas.level >= 0).length;

  return (
    <Card
      title="Evaluación por terapia"
      subtitle={date ? `Cómo estaba el paciente al ${formatDate(date)}` : undefined}
      icon={ClipboardCheck}
      bodyClassName="space-y-5"
    >
      {status === "loading" && <ListLoading message="Cargando la evaluación…" />}
      {status === "error" && <ListError title="No se pudo cargar la evaluación" message={error} onRetry={reload} />}
      {status === "ready" && !therapies.length && (
        <ListEmpty icon={ClipboardCheck}>El paciente no tenía terapias iniciadas en esa fecha.</ListEmpty>
      )}
      {status === "ready" && therapies.length > 0 && (
        <>
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Stat icon={Users} label="Terapias" value={therapies.length} />
            <Stat icon={ListChecks} label="Sesiones" value={therapies.reduce((n, t) => n + t.sessions.length, 0)} />
            <Stat icon={Target} label="Objetivos en meta" value={`${onTrack} de ${evaluated.length}`} tone="text-emerald-600" />
            <Stat icon={TriangleAlert} label="Por reforzar" value={evaluated.length - onTrack} tone="text-accent-600" />
          </div>
          <p className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500">
            <span className="inline-flex items-center gap-1.5">
              <span className="h-3.5 w-0.5 bg-slate-400" /> Línea base
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className="h-3.5 w-1 rounded bg-navy" /> Meta
            </span>
            <span>El % es el de la última sesión evaluada.</span>
          </p>
          {therapies.map((t) => (
            <TherapyCard key={t.cycle.id} therapy={t} specialty={specialties[t.specialtyId]} />
          ))}
        </>
      )}
    </Card>
  );
}
