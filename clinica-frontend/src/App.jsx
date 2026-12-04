import LoginScreen from "./components/auth/LoginScreen";
import { ToastStack, useToast } from "./components/ui/Toast";
import { useAuth } from "./hooks/useAuth";
import Workspace from "./Workspace";

/**
 * Raíz de la aplicación: sesión (JWT) + notificaciones.
 * Sin sesión se muestra el login; con sesión, la agenda de citas y, desde ella, la ficha de evolución.
 */
export default function App() {
  const { session, notice, login, logout } = useAuth();
  const { toasts, push, dismiss } = useToast();

  return (
    <>
      {session ? (
        <Workspace key={session.usuario?.id ?? "sesion"} session={session} onLogout={logout} push={push} />
      ) : (
        <LoginScreen onLogin={login} notice={notice} />
      )}
      <ToastStack toasts={toasts} onDismiss={dismiss} />
    </>
  );
}
