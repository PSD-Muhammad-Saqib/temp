import { useEffect, useState } from "react";
import { Button } from "../../components/ui/Button";
import { InputField } from "../../components/ui/InputField";
import { SectionBadge } from "../../components/ui/SectionBadge";
import { StatPill } from "../../components/ui/StatPill";
import { checkBackendStatus, type BackendStatus } from "../../services/backendStatus";
import { verifyLogin, type AuthCredentials, type AuthUser } from "../../services/auth";

const spotlightTags = ["Upload Control", "Kafka Flow", "HLS Delivery"];
const previewCards = [
  { title: "Video intake", subtitle: "Raw uploads routed into the pipeline" },
  { title: "Encoding orchestration", subtitle: "FFmpeg-backed HLS packaging status" },
  { title: "Secure playback", subtitle: "Redis + pre-signed streaming session flow" },
];

const backendStatusMessage: Record<BackendStatus, string> = {
  checking: "Checking backend availability...",
  online: "Backend is active and reachable.",
  offline: "Backend is offline or unreachable right now.",
};

type AuthScreenProps = {
  onAuthenticated: (user: AuthUser, credentials: AuthCredentials) => void;
};

const initialCredentials: AuthCredentials = {
  username: "admin",
  password: "ChangeMe123!",
};

export function AuthScreen({ onAuthenticated }: AuthScreenProps) {
  const [backendStatus, setBackendStatus] = useState<BackendStatus>("checking");
  const [credentials, setCredentials] = useState<AuthCredentials>(initialCredentials);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();

    async function loadBackendStatus() {
      setBackendStatus("checking");
      const status = await checkBackendStatus(controller.signal);
      setBackendStatus(status);
    }

    void loadBackendStatus();

    return () => controller.abort();
  }, []);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setErrorMessage(null);

    try {
      const user = await verifyLogin(credentials);
      onAuthenticated(user, credentials);
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : "Unable to verify login.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="auth-screen">
      <div className="auth-screen__hero glass-panel">
        <div className="auth-screen__overlay" />
        <div className="auth-screen__hero-grid">
          <div className="auth-screen__content">
            <SectionBadge>Operator Access</SectionBadge>
            <h1>Direct the full streaming pipeline from one cinematic control surface.</h1>
            <p className="body-copy">
              Authenticate once, then step into the movie intake, upload workflow, and system status views built around
              the backend we already finished.
            </p>

            <div className="auth-screen__tags">
              {spotlightTags.map((tag) => (
                <span key={tag} className="auth-tag">
                  {tag}
                </span>
              ))}
            </div>

            <div className="auth-screen__stats">
              <StatPill label="Modules" value="5 active" />
              <StatPill label="Transport" value="Kafka wired" />
              <StatPill label="Storage" value="S3 + Redis" />
            </div>
          </div>

          <div className="auth-screen__preview-stack">
            {previewCards.map((card, index) => (
              <article key={card.title} className={`preview-card preview-card--${index + 1}`}>
                <p>{card.title}</p>
                <span>{card.subtitle}</span>
              </article>
            ))}
          </div>
        </div>
      </div>

      <div className="auth-screen__panel glass-panel">
        <div className="section-heading">
          <p className="eyebrow">Sign In</p>
          <h2>Backend operator credentials</h2>
        </div>

        <form className="auth-form" onSubmit={handleSubmit}>
          <InputField
            label="Username"
            value={credentials.username}
            onChange={(event) => setCredentials((current) => ({ ...current, username: event.target.value }))}
            placeholder="admin"
            autoComplete="username"
          />

          <InputField
            label="Password"
            type="password"
            value={credentials.password}
            onChange={(event) => setCredentials((current) => ({ ...current, password: event.target.value }))}
            placeholder="ChangeMe123!"
            autoComplete="current-password"
          />

          <div className="auth-form__actions">
            <Button type="submit" fullWidth disabled={submitting}>
              {submitting ? "Verifying..." : "Enter console"}
            </Button>
            <Button variant="secondary" fullWidth type="button">
              View system notes
            </Button>
          </div>

          {errorMessage ? (
            <div className="auth-form__alert" role="alert" aria-live="polite">
              <span className="auth-form__alert-dot" />
              <p>{errorMessage}</p>
            </div>
          ) : null}
        </form>

        <div className="auth-screen__footer-note">
          <span className={`status-dot status-dot--${backendStatus}`} />
          <p>{backendStatusMessage[backendStatus]}</p>
        </div>
      </div>
    </section>
  );
}
