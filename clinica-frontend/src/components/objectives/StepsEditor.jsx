import { useState } from "react";
import { Check, Footprints, Pencil, Plus, Trash2, X } from "lucide-react";
import Button from "../ui/Button";

function StepRow({ step, index, onEdit, onRemove, notify, readOnly }) {
  const [editing, setEditing] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [text, setText] = useState(step.text);
  const [busy, setBusy] = useState(false);

  const save = async (e) => {
    e.preventDefault();
    if (busy) return;
    if (text.trim() === step.text) {
      setEditing(false);
      return;
    }
    setBusy(true);
    try {
      const res = await onEdit(step.id, text);
      notify(res);
      if (res.ok) setEditing(false);
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    if (busy) return;
    setBusy(true);
    try {
      notify(await onRemove(step.id));
    } finally {
      setBusy(false);
      setConfirming(false);
    }
  };

  return (
    <li className="flex items-center gap-2 rounded-lg bg-slate-50 px-2.5 py-1.5 text-sm">
      <span className="grid h-5 w-5 shrink-0 place-items-center rounded-full bg-white text-[11px] font-semibold text-slate-600 ring-1 ring-slate-200">
        {index + 1}
      </span>
      {editing ? (
        <form onSubmit={save} className="flex min-w-0 flex-1 items-center gap-1">
          <input
            className="input h-8 py-0 text-sm"
            value={text}
            onChange={(e) => setText(e.target.value)}
            maxLength={200}
            autoFocus
            aria-label="Texto del paso"
            onKeyDown={(e) => {
              if (e.key === "Escape") {
                setText(step.text);
                setEditing(false);
              }
            }}
          />
          <Button type="submit" size="icon" variant="ghost" icon={Check} disabled={!text.trim() || busy} aria-label="Guardar paso" />
          <Button
            size="icon"
            variant="ghost"
            icon={X}
            onClick={() => {
              setText(step.text);
              setEditing(false);
            }}
            aria-label="Cancelar edición"
          />
        </form>
      ) : (
        <>
          <span className="min-w-0 flex-1 text-slate-700">{step.text}</span>
          <div className={`no-print flex shrink-0 items-center gap-1 ${readOnly ? "hidden" : ""}`}>
            {confirming ? (
              <>
                <Button size="sm" variant="danger" icon={Check} onClick={remove} disabled={busy}>
                  Retirar
                </Button>
                <Button size="icon" variant="ghost" icon={X} onClick={() => setConfirming(false)} aria-label="Cancelar" />
              </>
            ) : (
              <>
                <Button
                  size="icon"
                  variant="ghost"
                  icon={Pencil}
                  onClick={() => {
                    setText(step.text);
                    setEditing(true);
                  }}
                  aria-label="Editar paso"
                  title="Editar paso"
                />
                <Button
                  size="icon"
                  variant="ghost"
                  icon={Trash2}
                  onClick={() => setConfirming(true)}
                  aria-label="Retirar paso"
                  title="Retirar paso"
                />
              </>
            )}
          </div>
        </>
      )}
    </li>
  );
}

/**
 * Subobjetivos (pasos) de un objetivo activo. El objetivo principal no se edita; los pasos sí:
 * se agregan, se corrigen o se retiran. Cada paso se mide en la sesión (aciertos / intentos).
 */
export default function StepsEditor({ objective, onAdd, onEdit, onRemove, notify, readOnly = false }) {
  const steps = objective.steps ?? [];
  const [text, setText] = useState("");
  const [busy, setBusy] = useState(false);

  const add = async (e) => {
    e.preventDefault();
    if (busy || !text.trim()) return;
    setBusy(true);
    try {
      const res = await onAdd(objective.id, text);
      notify(res);
      if (res.ok) setText("");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="mt-3 border-t border-slate-100 pt-3">
      <p className="mb-1.5 inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-slate-500">
        <Footprints size={12} className="text-primary-500" />
        Subobjetivos / pasos ({steps.length})
      </p>
      {steps.length > 0 ? (
        <ol className="space-y-1">
          {steps.map((st, i) => (
            <StepRow
              key={st.id}
              step={st}
              index={i}
              onEdit={(stepId, value) => onEdit(objective.id, stepId, value)}
              onRemove={(stepId) => onRemove(objective.id, stepId)}
              notify={notify}
              readOnly={readOnly}
            />
          ))}
        </ol>
      ) : (
        <p className="text-xs text-slate-500">
          {readOnly ? "Sin pasos." : "Sin pasos. Divide el objetivo en pasos medibles para seguir su avance."}
        </p>
      )}
      <form onSubmit={add} className={`no-print mt-2 flex gap-2 ${readOnly ? "hidden" : ""}`}>
        <input
          className="input h-9 py-0 text-sm"
          placeholder="Nuevo paso, ej. Permanecer sentado 5 minutos"
          value={text}
          onChange={(e) => setText(e.target.value)}
          maxLength={200}
          aria-label={`Nuevo paso para ${objective.text}`}
        />
        <Button type="submit" size="sm" variant="outline" icon={Plus} disabled={!text.trim() || busy}>
          Paso
        </Button>
      </form>
    </div>
  );
}
