import { CalendarDays, ClipboardList, LogOut, Users, X } from "lucide-react";
import logo from "../../assets/logo-horizontal.svg";
import Avatar from "../ui/Avatar";

/**
 * Opciones del menú. `view` marca la pantalla que representan (para resaltarla y navegar),
 * y `child` las muestra como subopción de la anterior.
 */
const NAV = [
  { label: "Agenda", icon: CalendarDays, view: "agenda" },
  { label: "Pacientes", icon: Users, view: "patients" },
  { label: "Ficha de evolución", icon: ClipboardList, view: "record", child: true },
];

function SidebarContent({ professional, specialty, view, onClose, onLogout, onNavigate }) {
  // La ficha (subopción de Pacientes) solo existe con un paciente abierto.
  const items = NAV.filter(({ view: v }) => v !== "record" || view === "record");

  return (
    <>
      <div className="flex items-start justify-between gap-2 border-b border-slate-100 px-5 py-5">
        <div>
          <img src={logo} alt="Clínica San Juan de Dios" className="h-10 w-auto" />
          <p className="mt-2 text-xs font-semibold uppercase tracking-wider text-primary-600">
            Centro de Neurodesarrollo
          </p>
        </div>
        {onClose && (
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 lg:hidden"
            aria-label="Cerrar menú"
          >
            <X size={18} />
          </button>
        )}
      </div>

      <nav className="flex-1 space-y-1 px-3 py-4" aria-label="Navegación principal">
        {items.map(({ label, icon: Icon, view: itemView, child }) => {
          const active = itemView !== undefined && itemView === view;
          // Con la ficha abierta, "Pacientes" es la opción de la que cuelga: se marca sin resaltarla del todo.
          const parentOfActive = itemView === "patients" && view === "record";
          return (
            <a
              key={label}
              href="#"
              onClick={(e) => {
                e.preventDefault();
                if (itemView && itemView !== view) {
                  onClose?.();
                  onNavigate?.(itemView);
                }
              }}
              aria-current={active ? "page" : undefined}
              className={`flex items-center gap-3 rounded-lg py-2.5 text-sm font-medium transition ${
                child ? "ml-6 pl-3 pr-3" : "px-3"
              } ${
                active
                  ? "bg-primary-50 text-primary-700"
                  : parentOfActive
                    ? "text-navy hover:bg-slate-50"
                    : "text-slate-600 hover:bg-slate-50 hover:text-navy"
              }`}
            >
              <Icon
                size={child ? 16 : 18}
                className={active ? "text-primary-600" : parentOfActive ? "text-primary-500" : "text-slate-400"}
              />
              {label}
            </a>
          );
        })}
      </nav>

      <div className="px-3 pb-3">
        <div className="flex items-center gap-3 rounded-xl bg-surface p-3">
          <Avatar initials={professional.initials} size="sm" />
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold text-navy">{professional.fullName}</p>
            <p className="truncate text-xs text-slate-500">
              {specialty.short} · {professional.college} {professional.licenseNumber}
            </p>
          </div>
          {onLogout && (
            <button
              type="button"
              onClick={onLogout}
              className="shrink-0 rounded-lg p-1.5 text-slate-400 transition hover:bg-white hover:text-rose-600"
              aria-label="Cerrar sesión"
              title="Cerrar sesión"
            >
              <LogOut size={16} />
            </button>
          )}
        </div>
      </div>
    </>
  );
}

export default function Sidebar({ professional, specialty, view, open, onClose, onLogout, onNavigate }) {
  const content = { professional, specialty, view, onLogout, onNavigate };
  return (
    <>
      {/* Escritorio */}
      <aside className="no-print sticky top-0 hidden h-screen w-64 shrink-0 flex-col border-r border-slate-200 bg-white lg:flex">
        <SidebarContent {...content} />
      </aside>

      {/* Móvil / tablet: cajón deslizable */}
      {open && (
        <div className="no-print fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-navy/40" onClick={onClose} aria-hidden="true" />
          <aside className="absolute left-0 top-0 flex h-full w-72 flex-col bg-white shadow-xl">
            <SidebarContent {...content} onClose={onClose} />
          </aside>
        </div>
      )}
    </>
  );
}
