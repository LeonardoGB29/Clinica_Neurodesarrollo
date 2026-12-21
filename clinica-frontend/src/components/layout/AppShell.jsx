import { useState } from "react";
import { useShellContext } from "../../hooks/useShellContext";
import { isAdmin } from "../../utils/roles";
import Sidebar from "./Sidebar";
import Topbar from "./Topbar";

const PLACEHOLDER_PROFESSIONAL = { initials: "", fullName: "", college: "", licenseNumber: "" };

/** Marco de las pantallas que no son la ficha (agenda, pacientes): barra lateral + barra superior + contenido. */
export default function AppShell({ session, view, onNavigate, onLogout, crumbs, children }) {
  const shell = useShellContext(session);
  const [menuOpen, setMenuOpen] = useState(false);
  const professional = shell?.professional ?? PLACEHOLDER_PROFESSIONAL;
  const specialty = shell?.specialty ?? { short: "" };

  return (
    <div className="flex min-h-screen bg-surface">
      <Sidebar
        professional={professional}
        specialty={specialty}
        view={view}
        open={menuOpen}
        onClose={() => setMenuOpen(false)}
        onLogout={onLogout}
        onNavigate={onNavigate}
        isAdmin={isAdmin(session)}
      />
      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar crumbs={crumbs} onMenu={() => setMenuOpen(true)} />
        <main className="mx-auto w-full max-w-[1360px] flex-1 px-4 py-6 lg:px-6">{children}</main>
      </div>
    </div>
  );
}
