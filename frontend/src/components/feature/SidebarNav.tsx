import { APP_PAGES, type AppPage } from "../../types/navigation";

type SidebarNavProps = {
  activePage: AppPage;
  onNavigate: (page: AppPage) => void;
};

export function SidebarNav({ activePage, onNavigate }: SidebarNavProps) {
  return (
    <nav className="sidebar-nav" aria-label="Primary">
      {APP_PAGES.map((item) => (
        <button
          key={item.id}
          type="button"
          className={`sidebar-nav__item ${activePage === item.id ? "sidebar-nav__item--active" : ""}`.trim()}
          onClick={() => onNavigate(item.id)}
        >
          <span className="sidebar-nav__icon" />
          <span>{item.label}</span>
        </button>
      ))}
    </nav>
  );
}
