/** Utilidades de fechas (formato ISO yyyy-MM-dd en hora local y textos en español). */

const pad = (n) => String(n).padStart(2, "0");

/** Fecha ISO de hoy (YYYY-MM-DD) para el formulario de la sesión actual. */
export function todayIso() {
  const d = new Date();
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

/** Edad en años a partir de la fecha de nacimiento (YYYY-MM-DD). */
export function ageFromBirthDate(birthDate, today = new Date()) {
  const b = new Date(`${birthDate}T00:00:00`);
  let age = today.getFullYear() - b.getFullYear();
  const m = today.getMonth() - b.getMonth();
  if (m < 0 || (m === 0 && today.getDate() < b.getDate())) age -= 1;
  return age;
}

/** Fecha corta en español: 24 sep 2026 */
export function formatDate(iso) {
  if (!iso) return "";
  const d = new Date(`${iso}T00:00:00`);
  return d.toLocaleDateString("es-PE", { day: "2-digit", month: "short", year: "numeric" });
}

/** Primera letra en mayúscula ("jueves" → "Jueves"). */
export const capitalize = (text) => text.charAt(0).toUpperCase() + text.slice(1);

/** Clave de mes "yyyy-MM" (month va de 0 a 11, como en Date). */
export const monthKey = (year, month) => `${year}-${pad(month + 1)}`;

/** Fecha ISO "yyyy-MM-dd" de un día de un mes (month va de 0 a 11). */
export const dayIso = (year, month, day) => `${monthKey(year, month)}-${pad(day)}`;

/** Fecha larga en español: "jueves, 3 de diciembre de 2026". */
/** Lunes (yyyy-MM-dd) de la semana de una fecha ISO. */
export const mondayOf = (iso) => {
  const d = new Date(`${iso}T00:00:00`);
  d.setDate(d.getDate() - ((d.getDay() + 6) % 7));
  return dayIso(d.getFullYear(), d.getMonth(), d.getDate());
};

export const formatLongDate = (iso) =>
  new Date(`${iso}T00:00:00`).toLocaleDateString("es-PE", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric",
  });

/** Mes y año en español: "Diciembre de 2026". */
export const formatMonthTitle = (year, month) =>
  capitalize(new Date(year, month, 1).toLocaleDateString("es-PE", { month: "long", year: "numeric" }));
