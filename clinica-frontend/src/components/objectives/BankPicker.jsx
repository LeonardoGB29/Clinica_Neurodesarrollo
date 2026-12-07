import { useEffect, useId, useMemo, useRef, useState } from "react";
import { Check, ChevronDown, Search, X } from "lucide-react";

/** Máximo de resultados dibujados a la vez; el resto se alcanza afinando la búsqueda. */
const MAX_VISIBLE = 100;

/** Minúsculas y sin tildes, para que "atencion" encuentre "atención". */
const normalize = (text) =>
  String(text)
    .normalize("NFD")
    .replace(/\p{M}/gu, "")
    .toLowerCase();

/** Palabras clave de la búsqueda (todas deben aparecer en el objetivo, en cualquier orden). */
const keywords = (query) => normalize(query).split(/\s+/).filter(Boolean);

/** Resalta en el texto las palabras clave buscadas. */
function Highlight({ text, words }) {
  if (!words.length) return text;
  const escaped = words.map((w) => w.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"));
  // Se compara sobre el texto normalizado (misma longitud que el original salvo casos raros de Unicode).
  const norm = normalize(text);
  if (norm.length !== text.length) return text;
  const regex = new RegExp(`(${escaped.join("|")})`, "g");
  const parts = [];
  let last = 0;
  for (const match of norm.matchAll(regex)) {
    if (match.index > last) parts.push(text.slice(last, match.index));
    parts.push(
      <mark key={match.index} className="rounded bg-accent-100 px-0.5 text-navy">
        {text.slice(match.index, match.index + match[0].length)}
      </mark>
    );
    last = match.index + match[0].length;
  }
  parts.push(text.slice(last));
  return parts;
}

/**
 * Selector del banco de objetivos: un campo que al hacer clic despliega la lista y, al escribir, la filtra por
 * palabras clave (así se ve si ya existe un objetivo parecido). El banco puede crecer a cientos de objetivos,
 * por eso se filtra en el cliente y la lista tiene scroll. Se cierra al elegir, con Esc o al hacer clic fuera.
 */
export default function BankPicker({ bank, selectedId, onSelect, disabled, specialtyShort }) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [cursor, setCursor] = useState(null);
  const rootRef = useRef(null);
  const listId = useId();

  // El texto normalizado se calcula una sola vez por cambio del banco, no en cada tecla.
  // Se busca en el objetivo y en sus pasos (subobjetivos).
  const indexed = useMemo(
    () => bank.map((b) => ({ ...b, haystack: normalize([b.text, ...(b.steps ?? [])].join(" ")) })),
    [bank]
  );
  const words = useMemo(() => keywords(query), [query]);
  const matches = useMemo(
    () => (words.length ? indexed.filter((b) => words.every((w) => b.haystack.includes(w))) : indexed),
    [indexed, words]
  );
  const visible = matches.slice(0, MAX_VISIBLE);
  const selected = bank.find((b) => b.id === selectedId) ?? null;
  const cursorId = visible.some((b) => b.id === cursor) ? cursor : (visible[0]?.id ?? null);

  // Clic fuera del selector: se cierra la lista.
  useEffect(() => {
    if (!open) return undefined;
    const onDown = (e) => {
      if (rootRef.current && !rootRef.current.contains(e.target)) setOpen(false);
    };
    document.addEventListener("mousedown", onDown);
    return () => document.removeEventListener("mousedown", onDown);
  }, [open]);

  const openList = () => {
    if (disabled || open) return;
    setQuery("");
    setCursor(selectedId || null);
    setOpen(true);
  };

  const choose = (id) => {
    onSelect(id);
    setOpen(false);
    setQuery("");
  };

  const moveCursor = (step) => {
    if (!visible.length) return;
    const current = visible.findIndex((b) => b.id === cursorId);
    const next = visible[(current + step + visible.length) % visible.length];
    setCursor(next.id);
    document.getElementById(`${listId}-${next.id}`)?.scrollIntoView({ block: "nearest" });
  };

  const onKeyDown = (e) => {
    if (e.key === "ArrowDown" || e.key === "ArrowUp") {
      e.preventDefault();
      if (!open) openList();
      else moveCursor(e.key === "ArrowDown" ? 1 : -1);
    } else if (e.key === "Enter" && open) {
      e.preventDefault();
      if (cursorId) choose(cursorId);
    } else if (e.key === "Escape" && open) {
      e.preventDefault();
      setOpen(false);
    }
  };

  return (
    <div ref={rootRef} className="relative">
      <label className="label" htmlFor={`${listId}-search`}>
        Seleccionar del banco de objetivos
      </label>
      <div className="relative">
        <Search size={15} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
        <input
          id={`${listId}-search`}
          type="text"
          className="input pl-9 pr-16"
          placeholder={
            bank.length ? `Haz clic y busca entre ${bank.length} objetivos…` : "No quedan objetivos disponibles"
          }
          value={open ? query : (selected?.text ?? "")}
          onChange={(e) => {
            setQuery(e.target.value);
            if (!open) setOpen(true);
          }}
          onClick={openList}
          onFocus={openList}
          onKeyDown={onKeyDown}
          disabled={disabled}
          autoComplete="off"
          role="combobox"
          aria-expanded={open}
          aria-controls={listId}
          aria-autocomplete="list"
          aria-activedescendant={open && cursorId ? `${listId}-${cursorId}` : undefined}
        />
        {selected && !open && !disabled && (
          <button
            type="button"
            onClick={() => onSelect("")}
            className="absolute right-8 top-1/2 -translate-y-1/2 rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
            aria-label="Quitar la selección"
          >
            <X size={14} />
          </button>
        )}
        <ChevronDown
          size={16}
          className={`pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 transition ${
            open ? "rotate-180" : ""
          }`}
        />
      </div>

      {open && (
        <div className="absolute left-0 right-0 z-30 mt-1 overflow-hidden rounded-lg border border-slate-200 bg-white shadow-card-hover">
          <ul id={listId} role="listbox" aria-label="Objetivos del banco" className="scrollbar-thin max-h-60 overflow-y-auto">
            {visible.map((b) => {
              const active = b.id === selectedId;
              return (
                <li
                  key={b.id}
                  id={`${listId}-${b.id}`}
                  role="option"
                  aria-selected={active}
                  onMouseDown={(e) => e.preventDefault()}
                  onClick={() => choose(b.id)}
                  onMouseEnter={() => setCursor(b.id)}
                  className={`flex cursor-pointer items-start gap-2 border-b border-slate-100 px-3 py-2 text-sm last:border-b-0 ${
                    b.id === cursorId ? "bg-primary-50" : ""
                  } ${active ? "font-medium text-primary-800" : "text-slate-700"}`}
                >
                  <Check size={14} className={`mt-0.5 shrink-0 ${active ? "text-primary-600" : "invisible"}`} />
                  <span className="min-w-0 flex-1">
                    <Highlight text={b.text} words={words} />
                    {b.steps?.length > 0 && (
                      <span className="mt-0.5 block text-xs font-normal text-slate-500">
                        {b.steps.length} {b.steps.length === 1 ? "paso" : "pasos"}:{" "}
                        {b.steps.map((st, i) => (
                          <span key={st}>
                            {i > 0 && " · "}
                            <Highlight text={st} words={words} />
                          </span>
                        ))}
                      </span>
                    )}
                  </span>
                </li>
              );
            })}
            {!visible.length && (
              <li className="px-3 py-4 text-center text-xs text-slate-500">
                {bank.length
                  ? `Ningún objetivo del banco coincide con "${query.trim()}".`
                  : "No quedan objetivos disponibles en el banco."}
              </li>
            )}
          </ul>
          <p className="border-t border-slate-100 bg-slate-50 px-3 py-1.5 text-xs text-slate-500" aria-live="polite">
            {words.length
              ? `${matches.length} de ${bank.length} objetivos coinciden`
              : `${bank.length} objetivos disponibles en el banco de ${specialtyShort}.`}
            {matches.length > MAX_VISIBLE && ` Se muestran los primeros ${MAX_VISIBLE}; escribe más palabras para afinar.`}
          </p>
        </div>
      )}
    </div>
  );
}
