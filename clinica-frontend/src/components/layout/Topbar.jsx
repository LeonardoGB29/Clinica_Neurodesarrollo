import { Fragment } from "react";
import { ChevronRight, Menu, Orbit } from "lucide-react";

/**
 * Barra superior. `crumbs` es la ruta: [{ label, onClick? }]; con `onClick` el tramo es un enlace
 * y el último tramo (la pantalla actual) va resaltado.
 */
export default function Topbar({ crumbs = [], onMenu, onOpen360 }) {
  return (
    <header className="no-print sticky top-0 z-20 flex h-16 items-center gap-3 border-b border-slate-200 bg-white/90 px-4 backdrop-blur lg:px-6">
      <button
        type="button"
        onClick={onMenu}
        className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
        aria-label="Abrir menú"
      >
        <Menu size={20} />
      </button>

      <nav className="hidden min-w-0 items-center gap-1 text-sm text-slate-500 md:flex" aria-label="Ruta">
        {crumbs.map((crumb, i) => {
          const last = i === crumbs.length - 1;
          return (
            <Fragment key={`${i}-${crumb.label}`}>
              {i > 0 && <ChevronRight size={14} className="shrink-0 text-slate-300" />}
              {crumb.onClick && !last ? (
                <button
                  type="button"
                  onClick={crumb.onClick}
                  className="shrink-0 rounded px-1 hover:text-primary-700 hover:underline"
                >
                  {crumb.label}
                </button>
              ) : (
                <span className={last ? "truncate font-semibold text-navy" : "truncate"}>{crumb.label}</span>
              )}
            </Fragment>
          );
        })}
      </nav>

      <div className="ml-auto flex items-center gap-2 sm:gap-3">
        {onOpen360 && (
          <button
            type="button"
            onClick={onOpen360}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-primary-200 bg-primary-50 px-3 text-xs font-semibold text-primary-700 transition hover:bg-primary-100 focus:outline-none focus-visible:ring-4 focus-visible:ring-primary-100"
            title="Ver el progreso del paciente en las demás especialidades"
          >
            <Orbit size={15} />
            <span className="hidden sm:inline">Vista 360°</span>
          </button>
        )}
      </div>
    </header>
  );
}
