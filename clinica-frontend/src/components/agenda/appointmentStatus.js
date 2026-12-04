/** Estados de la cita (API) → etiqueta y tono del Badge. */
export const APPOINTMENT_STATUS = {
  scheduled: { label: "Por atender", tone: "primary" },
  "in-progress": { label: "En atención", tone: "accent" },
  attended: { label: "Atendido", tone: "success" },
  absent: { label: "Ausente", tone: "danger" },
  cancelled: { label: "Cancelada", tone: "neutral" },
};

/** Estados en los que el paciente aún está por atender. */
export const PENDING_STATUSES = new Set(["scheduled", "in-progress"]);

/** Estados de una cita ya cerrada. */
export const CLOSED_STATUSES = new Set(["attended", "absent", "cancelled"]);

/**
 * Id de la próxima cita: la primera aún por atender cuya hora de término no ha pasado.
 * @param {object[]} appointments  Citas del día ordenadas por hora.
 * @param {Date} now
 */
export function findNextAppointmentId(appointments, now = new Date()) {
  const nowMinutes = now.getHours() * 60 + now.getMinutes();
  const next = appointments.find((a) => {
    if (!PENDING_STATUSES.has(a.status)) return false;
    const [hours, minutes] = a.time.split(":").map(Number);
    return hours * 60 + minutes + a.durationMinutes > nowMinutes;
  });
  return next?.id ?? null;
}
