import { ageFromBirthDate, formatDate } from "./dates";

/**
 * Línea de datos del paciente: "5001 · 7 años · Femenino · Nac. 14 may 2019".
 * Con datos de la clínica la fecha de nacimiento o el sexo pueden faltar: se omiten en lugar de mostrar "NaN años".
 */
export function patientSummary(patient) {
  const parts = [patient.historyNumber];
  if (patient.birthDate) parts.push(`${ageFromBirthDate(patient.birthDate)} años`);
  if (patient.sex === "M") parts.push("Masculino");
  else if (patient.sex === "F") parts.push("Femenino");
  if (patient.birthDate) parts.push(`Nac. ${formatDate(patient.birthDate)}`);
  return parts.filter(Boolean).join(" · ");
}

/** "Rosa Mora (Madre) · 900 000 001", omitiendo lo que falte; cadena vacía si no hay apoderado. */
export function guardianSummary(guardian) {
  if (!guardian || !guardian.name) return "";
  const name = guardian.relation ? `${guardian.name} (${guardian.relation})` : guardian.name;
  return [name, guardian.phone].filter(Boolean).join(" · ");
}
