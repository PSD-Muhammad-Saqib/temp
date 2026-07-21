type TopbarActionsProps = {
  userInitials: string;
  onLogout?: () => void;
};

export function TopbarActions({ userInitials, onLogout }: TopbarActionsProps) {
  return (
    <div className="topbar-actions">
      <button type="button" className="topbar-actions__chip">
        Live pipeline
      </button>
      <button
        type="button"
        className="topbar-actions__avatar"
        aria-label={onLogout ? "Sign out" : "Profile"}
        onClick={onLogout}
        title={onLogout ? "Sign out" : "Profile"}
      >
        {userInitials}
      </button>
    </div>
  );
}
