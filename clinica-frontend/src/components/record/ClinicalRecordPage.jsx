import { useCallback, useEffect, useState } from "react";
import { Eye, Orbit, Save } from "lucide-react";
import logo from "../../assets/logo-horizontal.svg";
import * as api from "../../api/clinicaApi";
import { API_URL, errorMessage } from "../../api/client";
import { useBoardReports } from "../../hooks/useBoardReports";
import { useClinicalRecord } from "../../hooks/useClinicalRecord";
import { formatDate, todayIso } from "../../utils/dates";
import { canWriteBoardReport, isAdmin, isSuperuser, roleLabel } from "../../utils/roles";
import BoardReports from "../board/BoardReports";
import NoCycleCard from "../cycle/NoCycleCard";
import ProgressDashboard from "../dashboard/ProgressDashboard";
import EvolutionTimeline from "../evolution/EvolutionTimeline";
import SessionHeader from "../header/SessionHeader";
import View360 from "../interdisciplinary/View360";
import Sidebar, { RECORD_TABS } from "../layout/Sidebar";
import Topbar from "../layout/Topbar";
import ObjectivesPanel from "../objectives/ObjectivesPanel";
import Card from "../ui/Card";
import ConfirmDialog from "../ui/ConfirmDialog";
import Sheet from "../ui/Sheet";
import { ErrorScreen, LoadingScreen } from "../ui/StatusScreen";

/** Especialidades para el selector de neuropediatría y admin (GET /especialidades, ordenadas). */
function useSpecialtyChoice(enabled) {
  const [list, setList] = useState([]);
  const [selected, setSelected] = useState(null);
  useEffect(() => {
    if (!enabled) return undefined;
    let active = true;
    api.getEspecialidades().then((items) => {
      if (!active) return;
      setList(items);
      setSelected((current) => current ?? items[0]?.id ?? null);
    });
    return () => {
      active = false;
    };
  }, [enabled]);
  return { list, selected, setSelected };
}

/** Selector de especialidad de la ficha, solo para superusuarios (ven todo en solo lectura). */
function SpecialtyPicker({ list, selected, onSelect }) {
  return (
    <div className="no-print flex flex-wrap items-center gap-2 rounded-xl border border-primary-100 bg-primary-50/60 px-4 py-3">
      <span className="inline-flex items-center gap-1.5 text-sm font-semibold text-navy">
        <Eye size={15} className="text-primary-500" />
        Solo lectura · especialidad:
      </span>
      {list.map((s) => (
        <button
          key={s.id}
          type="button"
          onClick={() => onSelect(s.id)}
          aria-pressed={selected === s.id}
          className={`rounded-full px-3 py-1 text-xs font-semibold ring-1 transition ${
            selected === s.id ? "bg-primary-600 text-white ring-primary-600" : "bg-white text-slate-600 ring-slate-200 hover:ring-primary-300"
          }`}
        >
          {s.short}
        </button>
      ))}
    </div>
  );
}

/**
 * Ficha de evolución de un paciente. El menú izquierdo tiene sus pestañas: "Sesión actual" (lo que se llena hoy,
 * al centro), "Evolución por sesiones" (histórico), "Dashboard" e "Informe de junta". Todo el estado vive en useClinicalRecord.
 * Neuropediatría y admin la ven en solo lectura y eligen la especialidad; neuropediatría redacta el informe de junta.
 */
export default function ClinicalRecordPage({ patientId, session, onLogout, onNavigate, push }) {
  const onError = useCallback((message) => push(message, "error"), [push]);
  const readOnly = isSuperuser(session);
  const choice = useSpecialtyChoice(readOnly);
  const specialtyId = readOnly ? choice.selected : (session.usuario?.specialtyId ?? null);
  const record = useClinicalRecord({
    // El superusuario espera a tener la especialidad elegida antes de cargar.
    patientId: readOnly && !specialtyId ? null : patientId,
    specialtyId,
    readOnly,
    onError,
  });
  const [tab, setTab] = useState("session");
  const board = useBoardReports(patientId);
  const [showErrors, setShowErrors] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  /** Número de la sesión recién guardada: se resalta en el historial para que no parezca que se perdió. */
  const [savedSession, setSavedSession] = useState(null);
  const [openingCycle, setOpeningCycle] = useState(false);
  /** Vista 360° en un panel lateral deslizable, para no sobrecargar la ficha. */
  const [view360Open, setView360Open] = useState(false);
  const open360 = useCallback(() => setView360Open(true), []);
  const close360 = useCallback(() => setView360Open(false), []);

  const notify = (result) => push(result.message, result.ok ? "success" : "error");

  /** Doble confirmación: el botón de guardar abre un diálogo; solo al confirmarlo se registra la sesión. */
  const [confirmingSave, setConfirmingSave] = useState(false);
  const cancelSave = useCallback(() => setConfirmingSave(false), []);

  const requestSave = () => {
    if (saving) return;
    if (Object.keys(record.draftErrors ?? {}).length) {
      // Con errores no se pide confirmación: se muestran los campos pendientes.
      handleSave();
      return;
    }
    setConfirmingSave(true);
  };

  const confirmSave = async () => {
    await handleSave();
    setConfirmingSave(false);
  };

  const handleSave = async () => {
    if (saving) return;
    setSaving(true);
    try {
      const result = await record.actions.saveSession();
      setShowErrors(!result.ok);
      notify(result);
      if (result.ok) {
        const n = result.savedNumber;
        setSavedSession(n);
        // La sesión guardada queda resaltada en "Evolución por sesiones"; aquí aparece vacía la siguiente.
        window.scrollTo({ top: 0, behavior: "smooth" });
        window.setTimeout(() => setSavedSession((current) => (current === n ? null : current)), 10000);
      } else {
        setTab("session");
        window.setTimeout(
          () => document.getElementById("evolution-form")?.scrollIntoView({ behavior: "smooth", block: "start" }),
          50
        );
      }
    } finally {
      setSaving(false);
    }
  };

  /** Abre GET /ciclos/{id}/reporte.pdf: la pestaña se abre en el clic (evita el bloqueo de ventanas emergentes). */
  const handleGeneratePdf = async () => {
    const popup = window.open("", "_blank");
    if (popup) {
      popup.document.title = "Reporte PDF · Ficha de evolución";
      popup.document.body.innerHTML =
        '<p style="font-family:Inter,system-ui,sans-serif;padding:2rem;color:#0B3C5D">Generando el reporte PDF de la ficha de evolución…</p>';
    }
    push("Generando el reporte PDF de la ficha de evolución…", "info");
    try {
      const { blob, filename } = await record.actions.fetchReportPdf();
      const url = URL.createObjectURL(blob);
      if (popup && !popup.closed) {
        popup.location.href = url;
      } else {
        const link = document.createElement("a");
        link.href = url;
        link.download = filename;
        document.body.appendChild(link);
        link.click();
        link.remove();
      }
      window.setTimeout(() => URL.revokeObjectURL(url), 10 * 60 * 1000);
    } catch (err) {
      popup?.close();
      push(`No se pudo generar el reporte PDF: ${errorMessage(err)}`, "error");
    }
  };

  const handleRemoveObjective = async (objectiveId) => {
    const result = await record.actions.removeObjective(objectiveId);
    push(result.message, result.ok ? "info" : "error");
  };

  /**
   * Abre un nuevo ciclo (POST /pacientes/{id}/ciclos) desde la tarjeta "Sin ciclo abierto" o desde el
   * bloque "Ciclo completado" del historial. El resultado (201 / 409 / 403…) se muestra en el Toast.
   */
  const handleOpenCycle = async (values) => {
    if (openingCycle) return;
    setOpeningCycle(true);
    try {
      const result = await record.actions.openCycle(values);
      notify(result);
      if (result.ok) {
        setShowErrors(false);
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
    } finally {
      setOpeningCycle(false);
    }
  };

  /** Con el ciclo cerrado, el botón de la cabecera lleva al formulario de nuevo ciclo del historial. */
  const focusNewCycleForm = () => {
    setTab("session");
    window.setTimeout(() => {
      document.getElementById("nuevo-ciclo")?.scrollIntoView({ behavior: "smooth", block: "center" });
      document.getElementById("nuevo-ciclo-fecha")?.focus({ preventScroll: true });
    }, 50);
  };


  if (record.status === "loading") return <LoadingScreen />;
  if (record.status === "error") {
    return (
      <ErrorScreen
        error={record.error}
        onRetry={record.actions.reload}
        onLogout={onLogout}
        onBack={() => onNavigate("patients")}
        backLabel="Volver a Pacientes"
      />
    );
  }
  /** 404 en GET /pacientes/{id}/ciclos: no hay ciclo abierto de la especialidad → tarjeta para abrir uno. */
  const noCycle = record.status === "no-cycle";
  /** Los superusuarios no tienen profesional: se muestra su cuenta y su rol. */
  const professional = record.professional ?? {
    fullName: session.usuario?.nombreUsuario ?? "Usuario",
    initials: (session.usuario?.nombreUsuario ?? "U").slice(0, 2).toUpperCase(),
    college: "",
    licenseNumber: "",
  };
  const shellSpecialty = readOnly
    ? { name: roleLabel(session.usuario?.rol), short: roleLabel(session.usuario?.rol) }
    : record.specialty;
  /** Sin ciclo abierto solo quedan la tarjeta para abrirlo y el informe de junta, que es del paciente. */
  const tabs = noCycle ? RECORD_TABS.filter((t) => ["session", "board"].includes(t.id)) : RECORD_TABS;
  const activeTab = tabs.some((t) => t.id === tab) ? tab : "session";
  const changeTab = (id) => {
    setTab(id);
    window.scrollTo({ top: 0 });
  };

  return (
    <div className="flex min-h-screen bg-surface">
      <Sidebar
        professional={professional}
        specialty={shellSpecialty}
        open={menuOpen}
        onClose={() => setMenuOpen(false)}
        onLogout={onLogout}
        view="record"
        onNavigate={onNavigate}
        isAdmin={isAdmin(session)}
        recordTab={activeTab}
        onRecordTab={changeTab}
        recordTabs={tabs}
      />

      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar
          crumbs={[
            { label: "Pacientes", onClick: () => onNavigate("patients") },
            { label: record.patient.fullName },
            { label: tabs.find((t) => t.id === activeTab)?.label },
          ]}
          onMenu={() => setMenuOpen(true)}
          onOpen360={open360}
        />

        <main className="mx-auto w-full max-w-[1360px] flex-1 space-y-6 px-4 py-6 lg:px-6 print:max-w-none print:p-0">
          {readOnly && activeTab !== "board" && (
            <SpecialtyPicker list={choice.list} selected={specialtyId} onSelect={choice.setSelected} />
          )}
          {activeTab === "board" ? (
            <BoardReports
              board={board}
              patient={record.patient}
              specialties={record.specialties ?? {}}
              canWrite={canWriteBoardReport(session)}
              notify={notify}
            />
          ) : noCycle && readOnly ? (
            <Card title="Sin ciclo abierto" subtitle={`${record.patient.fullName} · ${record.specialty?.name ?? ""}`}>
              <p className="text-sm text-slate-600">
                El paciente no tiene un ciclo abierto en esta especialidad. Elige otra especialidad para ver su evolución.
              </p>
            </Card>
          ) : noCycle ? (
            <div className="mx-auto w-full max-w-5xl">
              <NoCycleCard
                patient={record.patient}
                professional={record.professional}
                specialty={record.specialty}
                onOpen={handleOpenCycle}
                busy={openingCycle}
              />
            </div>
          ) : (
            <>
              {/* Cabecera visible solo en el reporte impreso / PDF */}
              <div className="hidden items-center justify-between border-b border-slate-200 pb-3 print:flex">
                <img src={logo} alt="Clínica San Juan de Dios" className="h-10 w-auto" />
                <div className="text-right text-xs text-slate-500">
                  <p className="font-semibold text-navy">Reporte de Ficha de Evolución - Centro de Neurodesarrollo</p>
                  <p>Generado el {formatDate(todayIso())} por {professional.fullName}</p>
                </div>
              </div>

              <SessionHeader
                patient={record.patient}
                cycle={record.cycle}
                draft={record.draft}
                cycleClosed={record.cycleClosed}
                onGeneratePdf={handleGeneratePdf}
                onSave={requestSave}
                onOpenNextCycle={focusNewCycleForm}
                readOnly={readOnly}
              />

              {tab === "dashboard" && (
                <ProgressDashboard objectives={record.objectives} sessions={record.sessions} cycle={record.cycle} defaultOpen />
              )}

              {tab === "session" && (
                <>
                  <ObjectivesPanel
                    objectives={record.objectives}
                    availableFromBank={record.availableFromBank}
                    specialty={record.specialty}
                    canAdd={record.canAddObjective}
                    maxObjectives={record.cycle.maxObjectives}
                    sessions={record.sessions}
                    onAddFromBank={record.actions.addObjectiveFromBank}
                    onCreate={record.actions.createObjective}
                    onRemove={handleRemoveObjective}
                    onUpdate={record.actions.updateObjective}
                    onAddStep={record.actions.addStep}
                    onEditStep={record.actions.editStep}
                    onRemoveStep={record.actions.removeStep}
                    notify={notify}
                    readOnly={readOnly}
                  />
                  {!readOnly && (
                    <EvolutionTimeline
                      mode="form"
                      sessions={record.sessions}
                      objectives={record.objectives}
                      draft={record.draft}
                      cycle={record.cycle}
                      cycleClosed={record.cycleClosed}
                      specialty={record.specialty}
                      errors={record.draftErrors}
                      showErrors={showErrors}
                      actions={record.actions}
                      onSave={requestSave}
                      onOpenCycle={handleOpenCycle}
                      openingCycle={openingCycle}
                    />
                  )}
                </>
              )}

              {tab === "history" && (
                <EvolutionTimeline
                  mode="history"
                  sessions={record.sessions}
                  objectives={record.objectives}
                  draft={record.draft}
                  cycle={record.cycle}
                  cycleClosed={record.cycleClosed}
                  specialty={record.specialty}
                  actions={record.actions}
                  savedSession={savedSession}
                />
              )}
            </>
          )}

          <footer className="no-print pb-2 text-center text-xs text-slate-500">
            Prototipo de validación · Sistema de Gestión Clínica Interdisciplinaria · Centro de Neurodesarrollo
            (TEA/TDAH) · Conectado a la API {API_URL}
          </footer>
        </main>
      </div>

      {record.draft && (
        <ConfirmDialog
          open={confirmingSave}
          title={`¿Guardar la sesión ${record.draft.number}?`}
          confirmLabel={saving ? "Guardando…" : `Sí, guardar sesión ${record.draft.number}`}
          confirmIcon={Save}
          busy={saving}
          onConfirm={confirmSave}
          onCancel={cancelSave}
        />
      )}

      {/* Vista 360° interdisciplinaria: panel lateral sobre la ficha (botón de la barra superior o menú) */}
      <Sheet
        open={view360Open}
        onClose={close360}
        title="Vista 360° interdisciplinaria"
        subtitle={`${record.patient.fullName} · objetivos y progreso en las demás especialidades · solo lectura`}
        icon={Orbit}
      >
        <View360
          embedded
          otherSpecialties={record.otherSpecialties ?? []}
          specialties={record.specialties ?? {}}
          currentSpecialty={record.specialty}
          objectives={record.objectives ?? []}
          sessions={record.sessions ?? []}
          sharedNotes={record.sharedNotes ?? []}
        />
      </Sheet>
    </div>
  );
}
