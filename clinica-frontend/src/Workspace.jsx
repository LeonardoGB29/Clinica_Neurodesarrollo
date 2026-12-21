import { useCallback, useState } from "react";
import AgendaPage from "./components/agenda/AgendaPage";
import PatientsPage from "./components/patients/PatientsPage";
import ProfessionalsPage from "./components/professionals/ProfessionalsPage";
import ClinicalRecordPage from "./components/record/ClinicalRecordPage";
import { isAdmin } from "./utils/roles";

/**
 * Navegación de la sesión iniciada: empieza en la agenda de citas. Un paciente se abre desde la agenda
 * o desde Pacientes (buscándolo); su ficha de evolución cuelga de Pacientes en el menú.
 */
export default function Workspace({ session, onLogout, push }) {
  const [view, setView] = useState("agenda"); // agenda | patients | record | professionals
  const [patientId, setPatientId] = useState(null);
  const onError = useCallback((message) => push(message, "error"), [push]);

  const navigate = useCallback((target) => {
    setView(target);
    setPatientId(null);
    window.scrollTo({ top: 0 });
  }, []);
  const openPatient = useCallback((id) => {
    setPatientId(id);
    setView("record");
    window.scrollTo({ top: 0 });
  }, []);

  if (view === "record" && patientId) {
    return (
      <ClinicalRecordPage
        key={patientId}
        patientId={patientId}
        session={session}
        onLogout={onLogout}
        onNavigate={navigate}
        push={push}
      />
    );
  }
  if (view === "professionals" && isAdmin(session)) {
    return <ProfessionalsPage session={session} onLogout={onLogout} onNavigate={navigate} push={push} />;
  }
  if (view === "patients") {
    return <PatientsPage session={session} onLogout={onLogout} onNavigate={navigate} onOpenPatient={openPatient} />;
  }
  return (
    <AgendaPage
      session={session}
      onLogout={onLogout}
      onNavigate={navigate}
      onOpenPatient={openPatient}
      onError={onError}
    />
  );
}
