import { useCallback, useState } from "react";
import { useAgenda } from "../../hooks/useAgenda";
import { monthKey, todayIso } from "../../utils/dates";
import AppShell from "../layout/AppShell";
import DayPatients from "./DayPatients";
import MonthCalendar from "./MonthCalendar";

/** Mes visible del calendario a partir de una fecha ISO. */
const monthOf = (iso) => ({ year: Number(iso.slice(0, 4)), month: Number(iso.slice(5, 7)) - 1 });

/**
 * Pantalla inicial: calendario mensual a la izquierda y, a la derecha, los pacientes del día
 * (GET /agenda?fecha=…). Al elegir un paciente se abre su ficha de evolución.
 */
export default function AgendaPage({ session, onLogout, onNavigate, onOpenPatient, onError }) {
  const today = todayIso();
  const [selected, setSelected] = useState(today);
  const [view, setView] = useState(() => monthOf(today));
  const { day, counts, reload } = useAgenda({ date: selected, month: monthKey(view.year, view.month), onError });

  const shiftMonth = useCallback((delta) => {
    setView(({ year, month }) => {
      const d = new Date(year, month + delta, 1);
      return { year: d.getFullYear(), month: d.getMonth() };
    });
  }, []);

  const goToday = useCallback(() => {
    setView(monthOf(today));
    setSelected(today);
  }, [today]);

  // Coordinación y sistemas ven citas de varias especialidades: se indica la de cada una.
  const showSpecialty = !session.usuario?.specialtyId;

  return (
    <AppShell session={session} view="agenda" onNavigate={onNavigate} onLogout={onLogout} crumbs={[{ label: "Agenda" }]}>
      <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,28rem)] xl:grid-cols-[minmax(0,1fr)_minmax(0,34rem)]">
        <MonthCalendar
          year={view.year}
          month={view.month}
          selected={selected}
          today={today}
          counts={counts}
          onSelect={setSelected}
          onPrev={() => shiftMonth(-1)}
          onNext={() => shiftMonth(1)}
          onToday={goToday}
        />
        <DayPatients
          date={selected}
          isToday={selected === today}
          state={day}
          onRetry={reload}
          onOpen={onOpenPatient}
          showSpecialty={showSpecialty}
        />
      </div>
    </AppShell>
  );
}
