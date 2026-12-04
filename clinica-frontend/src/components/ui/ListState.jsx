import { CircleAlert, LoaderCircle, RefreshCw, UserRound } from "lucide-react";
import Button from "./Button";

/** Estado "cargando" de una lista. */
export function ListLoading({ message }) {
  return (
    <div className="flex items-center gap-2 py-10 text-sm text-slate-500" aria-busy="true">
      <LoaderCircle size={18} className="animate-spin text-primary-500" />
      {message}
    </div>
  );
}

/** Estado "error" de una lista, con reintento. */
export function ListError({ title, message, onRetry }) {
  return (
    <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700" role="alert">
      <p className="inline-flex items-center gap-1.5 font-semibold">
        <CircleAlert size={15} /> {title}
      </p>
      <p className="mt-1 text-xs">{message}</p>
      <Button variant="outline" size="sm" icon={RefreshCw} onClick={onRetry} className="mt-3">
        Reintentar
      </Button>
    </div>
  );
}

/** Estado "sin resultados" de una lista. */
export function ListEmpty({ icon: Icon = UserRound, children }) {
  return (
    <div className="rounded-xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500">
      <Icon size={28} className="mx-auto mb-2 text-slate-300" />
      {children}
    </div>
  );
}
