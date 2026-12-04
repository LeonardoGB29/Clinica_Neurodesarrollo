import { CalendarDays, ChevronLeft, ChevronRight } from "lucide-react";
import { dayIso, formatLongDate, formatMonthTitle } from "../../utils/dates";
import Button from "../ui/Button";
import Card from "../ui/Card";

const WEEKDAYS = ["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"];

/** Calendario mensual (lunes a domingo). Marca los días con citas y el día seleccionado. */
export default function MonthCalendar({ year, month, selected, today, counts, onSelect, onPrev, onNext, onToday }) {
  const leading = (new Date(year, month, 1).getDay() + 6) % 7; // lunes = 0
  const daysInMonth = new Date(year, month + 1, 0).getDate();
  const cells = [...Array(leading).fill(null), ...Array.from({ length: daysInMonth }, (_, i) => i + 1)];

  return (
    <Card
      title="Agenda de citas"
      subtitle="Elige un día para ver los pacientes a atender"
      icon={CalendarDays}
      actions={
        <Button variant="outline" size="sm" onClick={onToday}>
          Hoy
        </Button>
      }
    >
      <div className="mb-3 flex items-center justify-between">
        <button
          type="button"
          onClick={onPrev}
          className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 hover:text-navy"
          aria-label="Mes anterior"
        >
          <ChevronLeft size={18} />
        </button>
        <h3 className="text-sm font-semibold text-navy" aria-live="polite">
          {formatMonthTitle(year, month)}
        </h3>
        <button
          type="button"
          onClick={onNext}
          className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 hover:text-navy"
          aria-label="Mes siguiente"
        >
          <ChevronRight size={18} />
        </button>
      </div>

      <div className="grid grid-cols-7 gap-1 text-center">
        {WEEKDAYS.map((d) => (
          <span key={d} className="pb-1 text-xs font-semibold uppercase tracking-wide text-slate-500">
            {d}
          </span>
        ))}
        {cells.map((day, i) => {
          if (day === null) return <span key={`blank-${i}`} />;
          const iso = dayIso(year, month, day);
          const total = counts[iso] ?? 0;
          const isSelected = iso === selected;
          const isToday = iso === today;
          return (
            <button
              key={iso}
              type="button"
              onClick={() => onSelect(iso)}
              aria-pressed={isSelected}
              aria-label={`${formatLongDate(iso)}${total ? `, ${total} citas` : ", sin citas"}`}
              className={`relative flex h-11 flex-col items-center justify-center rounded-lg text-sm transition focus:outline-none focus-visible:ring-4 focus-visible:ring-primary-100 ${
                isSelected
                  ? "bg-primary-500 font-bold text-white shadow-sm"
                  : isToday
                    ? "bg-primary-50 font-bold text-primary-700 ring-1 ring-primary-200 hover:bg-primary-100"
                    : "text-slate-700 hover:bg-slate-100"
              }`}
            >
              {day}
              {total > 0 && (
                <span
                  aria-hidden="true"
                  className={`mt-1 h-1.5 w-1.5 rounded-full ${isSelected ? "bg-white/90" : "bg-primary-500"}`}
                />
              )}
            </button>
          );
        })}
      </div>
    </Card>
  );
}
