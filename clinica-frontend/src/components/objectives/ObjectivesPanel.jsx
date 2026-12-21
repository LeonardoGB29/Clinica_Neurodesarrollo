import { useState } from "react";
import { Check, ChevronDown, CircleAlert, ListChecks, Lock, Plus, Target, Trash2, X } from "lucide-react";
import Badge from "../ui/Badge";
import Button from "../ui/Button";
import Card from "../ui/Card";
import BankPicker from "./BankPicker";
import StepsEditor from "./StepsEditor";
import { blurOnWheel } from "../../utils/inputs";
import { lastScore } from "../../utils/progress";
import { normalizeSpaces } from "../../utils/text";
import { seriesColor } from "../../utils/theme";

const clampPct = (value) => Math.max(0, Math.min(100, Number(value) || 0));

function ObjectiveCard({ objective, index, sessions, onRemove, onUpdate, stepActions, notify, readOnly }) {
  const [confirming, setConfirming] = useState(false);
  const last = lastScore(sessions, objective.id);
  const color = seriesColor(index);

  return (
    <li className="flex gap-3 rounded-xl border border-slate-200 bg-white p-4 transition hover:shadow-card">
      <span
        className="mt-0.5 grid h-7 w-7 shrink-0 place-items-center rounded-full text-xs font-bold text-white"
        style={{ backgroundColor: color }}
      >
        {index + 1}
      </span>

      <div className="min-w-0 flex-1">
        <p className="font-medium leading-snug text-navy" title="El objetivo principal no se edita; sus pasos sí">
          {objective.text}
          <Lock size={11} className="no-print ml-1.5 inline align-baseline text-slate-400" aria-hidden="true" />
        </p>
        <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-2 text-xs text-slate-600">
          <label className="inline-flex items-center gap-1.5">
            Línea base
            <input
              type="number"
              onWheel={blurOnWheel}
              min={0}
              max={100}
              value={objective.baseline}
              disabled={readOnly}
              onChange={(e) => onUpdate(objective.id, { baseline: clampPct(e.target.value) })}
              className="input h-9 w-[4.5rem] px-2 py-0 text-sm"
              aria-label="Línea base (%)"
            />
            %
          </label>
          <label className="inline-flex items-center gap-1.5">
            <Target size={13} className="text-primary-500" />
            Meta
            <input
              type="number"
              onWheel={blurOnWheel}
              min={0}
              max={100}
              value={objective.target}
              disabled={readOnly}
              onChange={(e) => onUpdate(objective.id, { target: clampPct(e.target.value) })}
              className="input h-9 w-[4.5rem] px-2 py-0 text-sm"
              aria-label="Meta del ciclo (%)"
            />
            %
          </label>
          <span className="text-slate-500">Desde la sesión {objective.addedInSession}</span>
          {last !== null && <Badge tone="primary">Última sesión: {last}%</Badge>}
        </div>
        <StepsEditor
          objective={objective}
          onAdd={stepActions.onAdd}
          onEdit={stepActions.onEdit}
          onRemove={stepActions.onRemove}
          notify={notify}
          readOnly={readOnly}
        />
      </div>

      <div className={`no-print shrink-0 ${readOnly ? "hidden" : ""}`}>
        {confirming ? (
          <div className="flex items-center gap-1">
            <Button size="sm" variant="danger" icon={Check} onClick={() => onRemove(objective.id)}>
              Retirar
            </Button>
            <Button size="sm" variant="ghost" icon={X} onClick={() => setConfirming(false)} aria-label="Cancelar" />
          </div>
        ) : (
          <Button
            size="icon"
            variant="ghost"
            icon={Trash2}
            onClick={() => setConfirming(true)}
            aria-label="Retirar objetivo del ciclo"
            title="Retirar objetivo del ciclo"
          />
        )}
      </div>
    </li>
  );
}

export default function ObjectivesPanel({
  objectives,
  availableFromBank,
  specialty,
  canAdd,
  maxObjectives,
  sessions,
  onAddFromBank,
  onCreate,
  onRemove,
  onUpdate,
  onAddStep,
  onEditStep,
  onRemoveStep,
  notify,
  readOnly = false,
}) {
  const [selected, setSelected] = useState("");
  const [newText, setNewText] = useState("");
  /** Pasos del objetivo nuevo: se guardan con él en el banco de la especialidad. */
  const [newSteps, setNewSteps] = useState([]);
  const [newStep, setNewStep] = useState("");
  const stepActions = { onAdd: onAddStep, onEdit: onEditStep, onRemove: onRemoveStep };

  const pushNewStep = () => {
    const clean = normalizeSpaces(newStep);
    if (!clean) return;
    if (newSteps.some((st) => st.toLowerCase() === clean.toLowerCase())) {
      setNewStep("");
      return;
    }
    setNewSteps((list) => [...list, clean]);
    setNewStep("");
  };
  const [busy, setBusy] = useState(false);
  /** Plegado por defecto para ahorrar espacio; abierto si aún no hay objetivos (hay que agregarlos). */
  const [open, setOpen] = useState(objectives.length === 0 || readOnly);

  // Las acciones llaman a la API y resuelven { ok, message }; mientras tanto se bloquean los botones.
  const handleAdd = async () => {
    if (busy) return;
    setBusy(true);
    try {
      const res = await onAddFromBank(selected);
      notify(res);
      if (res.ok) setSelected("");
    } finally {
      setBusy(false);
    }
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    try {
      // Un paso escrito y no agregado con "+" también se incluye.
      const pending = newStep.trim();
      const steps = pending && !newSteps.some((st) => st.toLowerCase() === pending.toLowerCase())
        ? [...newSteps, pending]
        : newSteps;
      const res = await onCreate(newText, steps);
      notify(res);
      if (res.ok) {
        setNewText("");
        setNewSteps([]);
        setNewStep("");
      }
    } finally {
      setBusy(false);
    }
  };

  return (
    <Card
      id="objetivos"
      title="Gestión de objetivos"
      subtitle={`Máximo ${maxObjectives} objetivos por ciclo de 12 semanas · Banco de ${specialty.name}`}
      icon={ListChecks}
      bodyClassName={open ? "" : "pb-0! print:pb-5!"}
      actions={
        <>
          <Badge tone={canAdd ? "primary" : "warning"}>
            {objectives.length} / {maxObjectives} activos
          </Badge>
          <Button
            variant="ghost"
            size="sm"
            icon={ChevronDown}
            onClick={() => setOpen((o) => !o)}
            aria-expanded={open}
            aria-controls="objetivos-contenido"
            className={`no-print [&>svg]:transition ${open ? "[&>svg]:rotate-180" : ""}`}
          >
            {open ? "Ocultar" : "Mostrar"}
          </Button>
        </>
      }
    >
      {/* Plegado se oculta en pantalla, pero se mantiene en el reporte impreso / PDF. */}
      <div id="objetivos-contenido" className={open ? "" : "hidden print:block"}>
      {!readOnly && (
      <>
      <div className="no-print grid gap-4 md:grid-cols-2">
        <div>
          <BankPicker
            bank={availableFromBank}
            selectedId={selected}
            onSelect={setSelected}
            disabled={!canAdd}
            specialtyShort={specialty.short}
          />
          <Button icon={Plus} onClick={handleAdd} disabled={!canAdd || !selected || busy} className="mt-3 w-full sm:w-auto">
            Agregar al ciclo
          </Button>
        </div>

        <form onSubmit={handleCreate}>
          <label className="label" htmlFor="new-objective">
            ¿No está en el banco? Crea uno nuevo
          </label>
          <input
            id="new-objective"
            className="input"
            placeholder="Ej. Escribir su nombre"
            value={newText}
            onChange={(e) => setNewText(e.target.value)}
            maxLength={160}
          />

          <p className="label mt-3">Subobjetivos / pasos para alcanzarlo</p>
          {newSteps.length > 0 && (
            <ol className="mb-2 space-y-1">
              {newSteps.map((st, i) => (
                <li key={st} className="flex items-center gap-2 rounded-lg bg-slate-50 px-2.5 py-1.5 text-sm text-slate-700">
                  <span className="grid h-5 w-5 shrink-0 place-items-center rounded-full bg-white text-[11px] font-semibold text-slate-600 ring-1 ring-slate-200">
                    {i + 1}
                  </span>
                  <span className="min-w-0 flex-1">{st}</span>
                  <button
                    type="button"
                    onClick={() => setNewSteps((list) => list.filter((x) => x !== st))}
                    className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
                    aria-label={`Quitar el paso ${st}`}
                  >
                    <X size={14} />
                  </button>
                </li>
              ))}
            </ol>
          )}
          <div className="flex gap-2">
            <input
              className="input"
              placeholder={newSteps.length ? "Otro paso…" : "Ej. Permanecer sentado"}
              value={newStep}
              onChange={(e) => setNewStep(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter") {
                  e.preventDefault();
                  pushNewStep();
                }
              }}
              maxLength={200}
              aria-label="Nuevo paso del objetivo"
            />
            <Button
              variant="outline"
              size="icon"
              icon={Plus}
              onClick={pushNewStep}
              disabled={!newStep.trim()}
              aria-label="Agregar paso"
              title="Agregar paso"
            />
          </div>

          <Button
            type="submit"
            variant="accent"
            icon={Plus}
            className="mt-3 w-full sm:w-auto"
            disabled={newText.trim().length < 8 || busy}
          >
            Crear objetivo
          </Button>
          <p className="mt-1 text-xs text-slate-500">
            {canAdd
              ? `Se guardará con sus pasos en el banco de ${specialty.short} (visible para todos los profesionales de la especialidad) y se activará en este ciclo.`
              : `Sin cupo en este ciclo: se guardará con sus pasos en el banco de ${specialty.short} para futuros usos.`}
          </p>
        </form>
      </div>

      </>
      )}

      {!readOnly && !canAdd && (
        <div className="no-print mt-4 flex items-start gap-2 rounded-lg border border-accent-100 bg-accent-50 px-3 py-2 text-xs text-accent-700">
          <CircleAlert size={14} className="mt-0.5 shrink-0" />
          Límite de {maxObjectives} objetivos alcanzado para este ciclo. Retira uno para agregar otro o planifícalo para
          el siguiente ciclo.
        </div>
      )}

      <ul className="mt-5 space-y-3">
        {objectives.map((o, i) => (
          <ObjectiveCard
            key={o.id}
            objective={o}
            index={i}
            sessions={sessions}
            onRemove={onRemove}
            onUpdate={onUpdate}
            stepActions={stepActions}
            notify={notify}
            readOnly={readOnly}
          />
        ))}
        {!objectives.length && (
          <li className="rounded-xl border border-dashed border-slate-300 p-6 text-center text-sm text-slate-500">
            {readOnly ? "Aún no hay objetivos activos en este ciclo." : "Aún no hay objetivos activos. Selecciona uno del banco o crea uno nuevo."}
          </li>
        )}
      </ul>
      </div>
    </Card>
  );
}
