import { useCallback, useEffect, useState } from "react";
import { UserCog } from "lucide-react";
import * as api from "../../api/clinicaApi";
import { errorMessage } from "../../api/client";
import AppShell from "../layout/AppShell";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import Card from "../ui/Card";
import { ListEmpty, ListError, ListLoading } from "../ui/ListState";

/** Iniciales sin el título ("Lic.", "Ps."). */
const initialsOf = (name) =>
  name
    .split(/\s+/)
    .filter((w) => w && !w.endsWith("."))
    .slice(0, 2)
    .map((w) => w[0])
    .join("")
    .toUpperCase();

/** Psicología se divide en dos terapias del centro; cada psicólogo trabaja en una. */
const OPTIONS = [
  { id: "CO", label: "Conductual" },
  { id: "AP", label: "Aprendizaje" },
];

/**
 * Solo admin (procesos y sistemas): asigna a cada psicólogo de la clínica su terapia (Conductual o Aprendizaje).
 * Sin asignación el psicólogo no puede entrar al sistema.
 */
export default function ProfessionalsPage({ session, onLogout, onNavigate, push }) {
  const [state, setState] = useState({ status: "loading", items: [], error: null });
  const [saving, setSaving] = useState(null);

  const load = useCallback(() => {
    setState({ status: "loading", items: [], error: null });
    api
      .getPsicologos()
      .then((items) => setState({ status: "ready", items, error: null }))
      .catch((err) => setState({ status: "error", items: [], error: errorMessage(err) }));
  }, []);
  useEffect(load, [load]);

  const assign = async (p, specialtyId) => {
    if (saving || p.specialtyId === specialtyId) return;
    setSaving(p.id);
    try {
      const updated = await api.asignarEspecialidadPsicologo(p.id, specialtyId);
      setState((s) => ({ ...s, items: s.items.map((x) => (x.id === p.id ? { ...x, ...updated } : x)) }));
      push(`${p.fullName}: Terapia ${OPTIONS.find((o) => o.id === specialtyId).label}.`, "success");
    } catch (err) {
      push(errorMessage(err), "error");
    } finally {
      setSaving(null);
    }
  };

  return (
    <AppShell
      session={session}
      view="professionals"
      onNavigate={onNavigate}
      onLogout={onLogout}
      crumbs={[{ label: "Profesionales" }]}
    >
      <div className="mx-auto max-w-3xl">
        <Card
          title="Psicólogos del centro"
          subtitle="Asigna a cada uno su terapia. Sin asignación no puede ingresar al sistema."
          icon={UserCog}
        >
          {state.status === "loading" && <ListLoading message="Cargando psicólogos…" />}
          {state.status === "error" && <ListError title="No se pudo cargar la lista" message={state.error} onRetry={load} />}
          {state.status === "ready" &&
            (state.items.length ? (
              <ul className="space-y-2">
                {state.items.map((p) => (
                  <li key={p.id} className="flex flex-wrap items-center gap-3 rounded-xl border border-slate-200 bg-white p-3">
                    <Avatar initials={initialsOf(p.fullName)} size="md" tone="soft" />
                    <div className="min-w-0 flex-1">
                      <p className="font-semibold text-navy">{p.fullName}</p>
                      {p.account && <p className="text-xs text-slate-500">Cuenta: {p.account}</p>}
                    </div>
                    {!p.specialtyId && <Badge tone="warning">Sin asignar</Badge>}
                    <div className="flex gap-1" role="group" aria-label={`Terapia de ${p.fullName}`}>
                      {OPTIONS.map((o) => (
                        <button
                          key={o.id}
                          type="button"
                          disabled={saving === p.id}
                          onClick={() => assign(p, o.id)}
                          aria-pressed={p.specialtyId === o.id}
                          className={`rounded-full px-3 py-1 text-xs font-semibold ring-1 transition disabled:opacity-60 ${
                            p.specialtyId === o.id
                              ? "bg-primary-600 text-white ring-primary-600"
                              : "bg-white text-slate-600 ring-slate-200 hover:ring-primary-300"
                          }`}
                        >
                          {o.label}
                        </button>
                      ))}
                    </div>
                  </li>
                ))}
              </ul>
            ) : (
              <ListEmpty>No hay psicólogos con cuenta en la clínica.</ListEmpty>
            ))}
        </Card>
      </div>
    </AppShell>
  );
}
