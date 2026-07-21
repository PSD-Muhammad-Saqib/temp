import type { PropsWithChildren } from "react";
import type { AppPage } from "../../types/navigation";
import { SidebarNav } from "../feature/SidebarNav";
import { TopbarActions } from "../feature/TopbarActions";
import { BrandMark } from "../ui/BrandMark";

type AppShellProps = PropsWithChildren<{
  activePage: AppPage;
  onNavigate: (page: AppPage) => void;
  headline: string;
  subtitle: string;
  userInitials: string;
  onLogout?: () => void;
}>;

export function AppShell({ children, activePage, onNavigate, headline, subtitle, userInitials, onLogout }: AppShellProps) {
  return (
    <div className="app-shell">
      <div className="app-shell__backdrop" />
      <div className="app-shell__glow app-shell__glow--primary" />
      <div className="app-shell__glow app-shell__glow--secondary" />

      <div className="app-shell__frame">
        <div className="platform-shell glass-panel">
          <aside className="platform-shell__sidebar">
            <BrandMark />
            <SidebarNav activePage={activePage} onNavigate={onNavigate} />
          </aside>

          <div className="platform-shell__content">
            <header className="platform-shell__topbar">
              <div className="platform-shell__headline">
                <p className="eyebrow">Operator Workspace</p>
                <strong>{headline}</strong>
                <span>{subtitle}</span>
              </div>
              <TopbarActions userInitials={userInitials} onLogout={onLogout} />
            </header>

            <main className="platform-shell__body">{children}</main>
          </div>
        </div>
      </div>
    </div>
  );
}
