import { useEffect, useState } from "react";
import { AppShell } from "../components/layout/AppShell";
import { AuthScreen } from "../features/auth/AuthScreen";
import { OperatorDashboard } from "../features/dashboard/OperatorDashboard";
import {
  clearAuthSession,
  persistAuthSession,
  readAuthSession,
  verifyLogin,
  type AuthCredentials,
  type AuthUser,
} from "../services/auth";
import type { AppPage } from "../types/navigation";

export default function App() {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [credentials, setCredentials] = useState<AuthCredentials | null>(null);
  const [activePage, setActivePage] = useState<AppPage>("discover");
  const [restoringSession, setRestoringSession] = useState(true);

  useEffect(() => {
    async function restoreSession() {
      const session = readAuthSession();
      if (!session) {
        setRestoringSession(false);
        return;
      }

      try {
        const verifiedUser = await verifyLogin(session.credentials);
        setUser(verifiedUser);
        setCredentials(session.credentials);
      } catch {
        clearAuthSession();
        setUser(null);
        setCredentials(null);
      } finally {
        setRestoringSession(false);
      }
    }

    void restoreSession();
  }, []);

  const handleLogout = () => {
    clearAuthSession();
    setUser(null);
    setCredentials(null);
    setActivePage("discover");
  };

  return (
    <AppShell
      activePage={activePage}
      onNavigate={setActivePage}
      headline={user ? pageHeading(activePage) : "Authentication gateway"}
      subtitle={user ? pageSubtitle(activePage) : "Sign in to continue into the operator workspace"}
      userInitials={user ? initialsFor(user.username) : "MS"}
      onLogout={user ? handleLogout : undefined}
    >
      {restoringSession ? (
        <section className="page-stack">
          <section className="glass-panel page-panel page-panel--centered">
            <div className="loading-state">
              <span className="loading-state__orb" />
              <div>
                <h2>Restoring operator session</h2>
                <p>Checking saved credentials against the backend.</p>
              </div>
            </div>
          </section>
        </section>
      ) : user && credentials ? (
        <OperatorDashboard
          user={user}
          credentials={credentials}
          activePage={activePage}
          onNavigate={setActivePage}
        />
      ) : (
        <AuthScreen
          onAuthenticated={(nextUser, nextCredentials) => {
            persistAuthSession(nextUser, nextCredentials);
            setUser(nextUser);
            setCredentials(nextCredentials);
          }}
        />
      )}
    </AppShell>
  );
}

function pageHeading(page: AppPage) {
  switch (page) {
    case "discover":
      return "Platform overview";
    case "movies":
      return "Movie catalog";
    case "uploads":
      return "Upload intake";
    case "encoding":
      return "Encoding pipeline";
    case "streaming":
      return "Streaming delivery";
  }
}

function pageSubtitle(page: AppPage) {
  switch (page) {
    case "discover":
      return "A top-level read of catalog, pipeline, and playback readiness.";
    case "movies":
      return "Browse titles, inspect metadata, and decide what to stream.";
    case "uploads":
      return "Create a movie record and attach the raw source asset.";
    case "encoding":
      return "Track each title as it moves through processing states.";
    case "streaming":
      return "Open ready titles in the HLS player and validate delivery.";
  }
}

function initialsFor(username: string) {
  const parts = username.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return "OP";
  }

  return parts.slice(0, 2).map((part) => part[0]?.toUpperCase() ?? "").join("");
}
