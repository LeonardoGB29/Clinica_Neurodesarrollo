import { useEffect, useState } from "react";
import * as api from "../api/clinicaApi";
import { roleLabel } from "../utils/roles";

/**
 * Datos de la barra lateral y superior fuera de la ficha: profesional logueado y su especialidad.
 * Las cuentas sin profesional (neuropediatría, admin) usan un respaldo con su nombre de usuario y su rol.
 */
export function useShellContext(session) {
  const [ctx, setCtx] = useState(null);

  useEffect(() => {
    let active = true;
    (async () => {
      const [professional, specialties] = await Promise.all([
        api.getProfesionalActual().catch(() => null),
        api.getEspecialidades().catch(() => []),
      ]);
      if (!active) return;
      const name = session.usuario?.nombreUsuario ?? "Usuario";
      const specialty = specialties.find((s) => s.id === (professional?.specialtyId ?? session.usuario?.specialtyId));
      setCtx({
        professional: professional ?? {
          fullName: name,
          initials: name.slice(0, 2).toUpperCase(),
          college: "",
          licenseNumber: "",
        },
        specialty: specialty ?? { name: roleLabel(session.usuario?.rol), short: roleLabel(session.usuario?.rol) },
      });
    })();
    return () => {
      active = false;
    };
  }, [session]);

  return ctx;
}
