import { useMemo } from "react";
import { Clock, Users } from "lucide-react";
import { capitalize, formatLongDate, todayIso } from "../../utils/dates";
import Badge from "../ui/Badge";
import Card from "../ui/Card";
import { ListEmpty, ListError, ListLoading } from "../ui/ListState";
import AppointmentRow from "./AppointmentRow";
import { PENDING_STATUSES, findNextAppointmentId } from "./appointmentStatus";

/** Panel derecho de la agenda: pacientes del día seleccionado, ordenados por hora. */
export default function DayPatients({ date, isToday, state, onRetry, onOpen, showSpecialty }) {
  const appointments = state.items;
  const pending = appointments.filter((a) => PENDING_STATUSES.has(a.status)).length;
  const done = appointments.filter((a) => a.status === "attended").length;
  const pastDay = date < todayIso();
  const nextId = useMemo(() => (isToday ? findNextAppointmentId(appointments) : null), [appointments, isToday]);

  return (
    <Card
      title={isToday ? "Pacientes de hoy" : "Pacientes del día"}
      subtitle={capitalize(formatLongDate(date))}
      icon={Users}
      actions={isToday && <Badge tone="accent">Hoy</Badge>}
    >
      {state.status === "loading" && <ListLoading message="Cargando las citas…" />}
      {state.status === "error" && (
        <ListError title="No se pudo cargar la agenda" message={state.error} onRetry={onRetry} />
      )}
      {state.status === "ready" && (
        <>
          <div className="mb-3 flex flex-wrap gap-2">
            <Badge tone="primary">
              <Clock size={12} /> {pending} por atender
            </Badge>
            <Badge tone="success">{done} atendidos</Badge>
            <Badge tone="neutral">{appointments.length} en total</Badge>
          </div>

          {appointments.length ? (
            <ul className="space-y-2">
              {appointments.map((a) => (
                <AppointmentRow
                  key={a.id}
                  appointment={a}
                  onOpen={onOpen}
                  showSpecialty={showSpecialty}
                  isNext={a.id === nextId}
                  pastDay={pastDay}
                />
              ))}
            </ul>
          ) : (
            <ListEmpty>No hay pacientes citados para este día.</ListEmpty>
          )}
        </>
      )}
    </Card>
  );
}
