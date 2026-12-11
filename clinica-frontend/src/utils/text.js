/** Quita los espacios de los extremos y colapsa los internos en uno solo (null/undefined → ""). */
export const normalizeSpaces = (text) => String(text ?? "").trim().replace(/\s+/g, " ");
