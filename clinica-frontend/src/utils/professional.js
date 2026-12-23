/** Colegio y N.º de colegiatura ("CTMP 14582"); vacío si la clínica no los informa. */
export const collegeLabel = (professional) =>
  [professional?.college, professional?.licenseNumber].filter(Boolean).join(" ");
