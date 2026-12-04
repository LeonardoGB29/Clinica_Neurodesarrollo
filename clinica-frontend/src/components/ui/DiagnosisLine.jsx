/** Primer diagnóstico del paciente y "+N" si tiene más (el detalle completo va en el tooltip). */
export default function DiagnosisLine({ diagnoses }) {
  const first = diagnoses?.[0];
  if (!first) return null;
  const extra = diagnoses.length - 1;
  return (
    <p className="mt-0.5 truncate text-xs text-slate-500" title={diagnoses.join(" · ")}>
      {first}
      {extra > 0 && ` +${extra}`}
    </p>
  );
}
