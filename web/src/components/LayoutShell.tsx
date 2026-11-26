import React, { useState } from "react";
import {
  Bell,
  BookOpen,
  Building2,
  CalendarCheck,
  CreditCard,
  GraduationCap,
  HelpCircle,
  Home,
  IndianRupee,
  Languages,
  LayoutDashboard,
  Link2,
  LogOut,
  Menu,
  Moon,
  Search,
  Settings,
  ShieldCheck,
  Sun,
  UserCheck,
  Users,
  X,
} from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import type { School, SchoolNotification, UserProfile, UserRole } from "../types/edunex";

export interface LayoutShellProps {
  route: string;
  navigate: (to: string) => void;
  lang: AppLang;
  onToggleLang: () => void;
  darkMode: boolean;
  onToggleDark: () => void;
  userEmail: string | null;
  userName: string | null;
  profile: UserProfile | null;
  activeSchool: School | null;
  schools: School[];
  activeRole: UserRole;
  isSuperAdmin: boolean;
  notifications: SchoolNotification[];
  searchQuery: string;
  onSearchChange: (q: string) => void;
  onSwitchSchool: (school: School) => void;
  onSignOut: () => void;
  children: React.ReactNode;
}

export const LayoutShell: React.FC<LayoutShellProps> = ({
  route,
  navigate,
  lang,
  onToggleLang,
  darkMode,
  onToggleDark,
  userEmail,
  userName,
  activeSchool,
  schools,
  activeRole,
  isSuperAdmin,
  notifications,
  searchQuery,
  onSearchChange,
  onSwitchSchool,
  onSignOut,
  children,
}) => {
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [showNotifs, setShowNotifs] = useState(false);
  const [showProfileMenu, setShowProfileMenu] = useState(false);

  const navTo = (to: string) => {
    setDrawerOpen(false);
    navigate(to);
  };

  const navItems: { path: string; label: string; icon: React.ReactNode; show: boolean }[] = [
    { path: "/", label: t(lang, "home"), icon: <Home size={18} />, show: true },
    { path: "/dashboard", label: t(lang, "schoolDashboard"), icon: <LayoutDashboard size={18} />, show: true },
    { path: "/dashboard/super-admin", label: t(lang, "superAdmin"), icon: <ShieldCheck size={18} />, show: isSuperAdmin },
    { path: "/dashboard/students", label: t(lang, "students"), icon: <GraduationCap size={18} />, show: true },
    { path: "/dashboard/teachers", label: t(lang, "teachers"), icon: <UserCheck size={18} />, show: true },
    {
      path: "/dashboard/staff",
      label: t(lang, "staff"),
      icon: <Users size={18} />,
      show: ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "PRINCIPAL", "ACCOUNTANT"].includes(activeRole),
    },
    { path: "/dashboard/academics", label: t(lang, "academics"), icon: <BookOpen size={18} />, show: true },
    {
      path: "/dashboard/parent-linking",
      label: t(lang, "parentLinking"),
      icon: <Link2 size={18} />,
      show: ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "PRINCIPAL"].includes(activeRole),
    },
    {
      path: "/dashboard/attendance",
      label: t(lang, "attendance"),
      icon: <CalendarCheck size={18} />,
      show: ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "PRINCIPAL", "TEACHER", "PARENT"].includes(activeRole),
    },
    {
      path: "/dashboard/fees",
      label: t(lang, "fees"),
      icon: <IndianRupee size={18} />,
      show: ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "PRINCIPAL", "ACCOUNTANT", "PARENT"].includes(activeRole),
    },
    { path: "/dashboard/notifications", label: t(lang, "notifications"), icon: <Bell size={18} />, show: true },
    { path: "/dashboard/subscription", label: t(lang, "subscription"), icon: <CreditCard size={18} />, show: true },
    { path: "/dashboard/profile", label: t(lang, "profile"), icon: <Building2 size={18} />, show: true },
    { path: "/dashboard/settings", label: t(lang, "settings"), icon: <Settings size={18} />, show: true },
    { path: "/dashboard/support", label: t(lang, "support"), icon: <HelpCircle size={18} />, show: true },
  ];

  return (
    <div className="app-shell">
      <div
        className={`drawer-backdrop ${drawerOpen ? "open" : ""}`}
        onClick={() => setDrawerOpen(false)}
        aria-hidden="true"
      />
      <aside className={`sidebar ${drawerOpen ? "open" : ""}`} aria-label="Sidebar Navigation">
        <div className="brand-row" style={{ justifyContent: "space-between" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <div className="brand-mark">EN</div>
            <div>
              <div style={{ fontWeight: 800, fontSize: 16 }}>{t(lang, "brand")}</div>
              <div style={{ fontSize: 11, color: "var(--text-muted)" }}>{activeRole}</div>
            </div>
          </div>
          <button
            type="button"
            className="btn btn-sm mobile-only"
            aria-label="Close navigation menu"
            onClick={() => setDrawerOpen(false)}
          >
            <X size={16} />
          </button>
        </div>

        {activeSchool && (
          <div className="card" style={{ padding: 12, boxShadow: "none" }}>
            <div style={{ fontSize: 11, color: "var(--text-muted)", fontWeight: 700 }}>
              {lang === "hi" ? "सक्रिय स्कूल" : "ACTIVE CAMPUS"}
            </div>
            <div style={{ fontWeight: 700, fontSize: 14, marginTop: 2 }}>{activeSchool.schoolName}</div>
            <div style={{ display: "flex", gap: 6, marginTop: 6, flexWrap: "wrap" }}>
              <span className="badge badge-primary">{activeSchool.joinCode}</span>
              <span className="badge badge-success">{activeSchool.verificationStatus}</span>
            </div>
            {schools.length > 1 && (
              <select
                className="select"
                style={{ marginTop: 8, fontSize: 12 }}
                aria-label="Switch active school"
                value={activeSchool.id}
                onChange={(e) => {
                  const found = schools.find((s) => s.id === e.target.value);
                  if (found) onSwitchSchool(found);
                }}
              >
                {schools.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.schoolName} ({s.joinCode})
                  </option>
                ))}
              </select>
            )}
          </div>
        )}

        <nav className="nav-group">
          <div className="nav-label">{lang === "hi" ? "मुख्य नेविगेशन" : "Workspace"}</div>
          {navItems
            .filter((item) => item.show)
            .map((item) => {
              const isActive =
                item.path === "/dashboard"
                  ? route === "/dashboard" || route === "/dashboard/school-admin"
                  : item.path === "/"
                  ? route === "/"
                  : route.startsWith(item.path);
              return (
                <button
                  key={item.path}
                  type="button"
                  className={`nav-item ${isActive ? "active" : ""}`}
                  onClick={() => navTo(item.path)}
                >
                  {item.icon}
                  <span>{item.label}</span>
                </button>
              );
            })}
        </nav>

        <div style={{ marginTop: "auto", display: "flex", flexDirection: "column", gap: 6 }}>
          <button type="button" className="nav-item" onClick={() => navTo("/register")}>
            <Building2 size={18} />
            <span>{t(lang, "registerSchool")}</span>
          </button>
          {userEmail && (
            <button type="button" className="nav-item" onClick={onSignOut}>
              <LogOut size={18} />
              <span>{t(lang, "signOut")}</span>
            </button>
          )}
        </div>
      </aside>

      <div className="main-column">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="btn btn-sm mobile-only"
              aria-label="Open navigation menu"
              onClick={() => setDrawerOpen(true)}
            >
              <Menu size={18} />
            </button>
            <div className="search-box">
              <Search size={16} color="var(--text-muted)" />
              <input
                type="search"
                value={searchQuery}
                onChange={(e) => onSearchChange(e.target.value)}
                placeholder={t(lang, "searchPlaceholder")}
                aria-label="Global Search"
              />
            </div>
          </div>

          <div className="topbar-actions">
            <button type="button" className="btn btn-sm" onClick={onToggleLang} aria-label="Toggle language">
              <Languages size={15} />
              <span>{lang === "hi" ? "EN" : "हिं"}</span>
            </button>
            <button type="button" className="btn btn-sm" onClick={onToggleDark} aria-label="Toggle theme">
              {darkMode ? <Sun size={15} /> : <Moon size={15} />}
              <span>{darkMode ? t(lang, "lightMode") : t(lang, "darkMode")}</span>
            </button>
            <button
              type="button"
              className="btn btn-sm"
              aria-label="Notifications"
              onClick={() => setShowNotifs((v) => !v)}
            >
              <Bell size={15} />
              <span className="badge badge-primary">{notifications.length}</span>
            </button>
            <div style={{ position: "relative" }}>
              <button
                type="button"
                className="btn btn-sm"
                onClick={() => setShowProfileMenu((v) => !v)}
                aria-label="User Profile Menu"
              >
                <span>{userName || (userEmail ? userEmail.split("@")[0] : t(lang, "login"))}</span>
              </button>
              {showProfileMenu && (
                <div
                  className="card"
                  style={{
                    position: "absolute",
                    right: 0,
                    top: "110%",
                    width: 240,
                    zIndex: 40,
                    display: "flex",
                    flexDirection: "column",
                    gap: 8,
                  }}
                >
                  <div style={{ fontWeight: 700, fontSize: 13 }}>{userName || "Guest"}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)", wordBreak: "break-all" }}>
                    {userEmail || "Not signed in"}
                  </div>
                  <span className="badge badge-primary">{activeRole}</span>
                  <button
                    type="button"
                    className="btn btn-sm"
                    onClick={() => {
                      setShowProfileMenu(false);
                      navTo("/login");
                    }}
                  >
                    {lang === "hi" ? "स्कूल बदलें / लॉगिन" : "Switch Campus / Sign In"}
                  </button>
                  {userEmail && (
                    <button
                      type="button"
                      className="btn btn-sm btn-danger"
                      onClick={() => {
                        setShowProfileMenu(false);
                        onSignOut();
                      }}
                    >
                      {t(lang, "signOut")}
                    </button>
                  )}
                </div>
              )}
            </div>
          </div>
        </header>

        {showNotifs && (
          <div className="page-content" style={{ paddingBottom: 0 }}>
            <div className="card">
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <strong>{t(lang, "notifications")}</strong>
                <button type="button" className="btn btn-sm" onClick={() => setShowNotifs(false)}>
                  <X size={14} />
                </button>
              </div>
              {notifications.length === 0 ? (
                <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
                  {lang === "hi" ? "अभी कोई सूचना नहीं है।" : "No campus notifications yet."}
                </p>
              ) : (
                <div style={{ display: "flex", flexDirection: "column", gap: 8, marginTop: 10 }}>
                  {notifications.slice(0, 5).map((n) => (
                    <div key={n.id} style={{ padding: 10, borderRadius: 10, background: "var(--surface-alt)" }}>
                      <div style={{ fontWeight: 700, fontSize: 13 }}>{n.title}</div>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{n.message}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}

        <main className="page-content">{children}</main>
      </div>
    </div>
  );
};
