import { useEffect, useState } from "react";
import * as api from "../api/clinicaApi";

/**
 * Datos de la barra lateral y superior fuera de la ficha: profesional logueado y su especialidad.
 * Las cuentas sin profesional (coordinación, sistemas) usan un respaldo con su nombre de usuario.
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
        specialty: specialty ?? { name: session.usuario?.rol ?? "Centro", short: session.usuario?.rol ?? "Centro" },
      });
    })();
    return () => {
      active = false;
    };
  }, [session]);

  return ctx;
}
