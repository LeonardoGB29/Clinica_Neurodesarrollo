/** Neuropediatría y admin (procesos y sistemas): ven la evolución de todo el centro en solo lectura. */
export const isSuperuser = (session) => ["NEUROPEDIATRA", "ADMIN"].includes(session?.usuario?.rol);

/** Solo neuropediatría redacta los informes de junta; los demás los leen. */
export const canWriteBoardReport = (session) => session?.usuario?.rol === "NEUROPEDIATRA";

/** Solo admin asigna la especialidad de los psicólogos. */
export const isAdmin = (session) => session?.usuario?.rol === "ADMIN";

/** Nombre del rol para mostrar. */
export const roleLabel = (rol) =>
  ({ TERAPEUTA: "Terapeuta", NEUROPEDIATRA: "Neuropediatría", ADMIN: "Administración" })[rol] ?? rol ?? "Centro";
