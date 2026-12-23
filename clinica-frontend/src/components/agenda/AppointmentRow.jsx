import { ChevronRight } from "lucide-react";
import Avatar from "../ui/Avatar";
import Badge from "../ui/Badge";
import DiagnosisLine from "../ui/DiagnosisLine";
import { APPOINTMENT_STATUS, CLOSED_STATUSES } from "./appointmentStatus";

/** Fila de una cita del día: hora, paciente, orden de atención y estado. Al hacer clic se abre la ficha del paciente. */
export default function AppointmentRow({ appointment, onOpen, showSpecialty, isNext, pastDay }) {
  const { patient, status } = appointment;
  const meta = APPOINTMENT_STATUS[status] ?? APPOINTMENT_STATUS.scheduled;
  // Atenuadas: citas ya cerradas (atendida, ausente, cancelada) o de un día pasado.
  const faded = pastDay || CLOSED_STATUSES.has(status);

  return (
    <li>
      <button
        type="button"
        onClick={() => onOpen(patient.id)}
        className={`flex w-full items-center gap-3 rounded-xl border p-3 text-left transition hover:border-primary-200 hover:shadow-card focus:outline-none focus-visible:ring-4 focus-visible:ring-primary-100 ${
          isNext ? "border-accent-300 bg-accent-50/50 ring-2 ring-accent-100" : "border-slate-200 bg-white"
        } ${faded ? "opacity-70" : ""}`}
      >
        <div className="w-14 shrink-0 text-center">
          <p className="text-sm font-bold tabular-nums text-navy">{appointment.time.slice(0, 5)}</p>
        </div>
        <Avatar initials={patient.initials} size="md" tone="soft" />
        <div className="min-w-0 flex-1">
          <p className="line-clamp-2 font-semibold leading-snug text-navy">{patient.fullName}</p>
          <p className="truncate text-xs text-slate-500">
            {[
              patient.historyNumber,
              appointment.orderId && `Orden ${appointment.orderId}`,
              showSpecialty && appointment.specialtyName,
            ]
              .filter(Boolean)
              .join(" · ")}
          </p>
          <DiagnosisLine diagnoses={patient.diagnoses} />
        </div>
        {/* Solo se muestra cuando hay algo que decir: la próxima cita o un estado distinto de "por atender". */}
        {isNext ? (
          <Badge tone="accent" dot>
            Siguiente
          </Badge>
        ) : (
          status !== "scheduled" && (
            <Badge tone={meta.tone} dot>
              {meta.label}
            </Badge>
          )
        )}
        <ChevronRight size={16} className="shrink-0 text-slate-300" />
      </button>
    </li>
  );
}
