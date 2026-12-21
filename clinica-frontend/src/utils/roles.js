/** Neuropediatría y admin (procesos y sistemas): ven todo el centro en solo lectura. */
export const isSuperuser = (session) => ["NEUROPEDIATRA", "ADMIN"].includes(session?.usuario?.rol);

/** Solo admin asigna la especialidad de los psicólogos. */
export const isAdmin = (session) => session?.usuario?.rol === "ADMIN";

/** Nombre del rol para mostrar. */
export const roleLabel = (rol) =>
  ({ TERAPEUTA: "Terapeuta", NEUROPEDIATRA: "Neuropediatría", ADMIN: "Administración" })[rol] ?? rol ?? "Centro";
