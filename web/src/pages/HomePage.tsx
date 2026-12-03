import React from "react";
import { Building2, CheckCircle2, Globe, Lock, ShieldCheck, Smartphone, Users } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import { USER_ROLES, type SubscriptionPlanConfig } from "../types/edunex";

interface HomePageProps {
  lang: AppLang;
  onToggleLang: () => void;
  darkMode: boolean;
  onToggleDark: () => void;
  navigate: (to: string) => void;
  plans: SubscriptionPlanConfig[];
  isSignedIn: boolean;
  hasFirebaseConfig: boolean;
  missingFirebaseVars?: string[];
}

export const HomePage: React.FC<HomePageProps> = ({
  lang,
  onToggleLang,
  darkMode,
  onToggleDark,
  navigate,
  plans,
  isSignedIn,
  hasFirebaseConfig,
  missingFirebaseVars = [],
}) => {
  return (
    <div className="page-content" style={{ maxWidth: 1240 }}>
      <header
        className="card"
        style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          flexWrap: "wrap",
          gap: 12,
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <div className="brand-mark">EN</div>
          <div>
            <div style={{ fontWeight: 800, fontSize: 18 }}>{t(lang, "brand")}</div>
            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{t(lang, "tagline")}</div>
          </div>
        </div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          <button type="button" className="btn btn-sm" onClick={onToggleLang}>
            {lang === "hi" ? "English" : "हिन्दी"}
          </button>
          <button type="button" className="btn btn-sm" onClick={onToggleDark}>
            {darkMode ? t(lang, "lightMode") : t(lang, "darkMode")}
          </button>
          <button type="button" className="btn" onClick={() => navigate("/register")}>
            {t(lang, "registerSchool")}
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => navigate(isSignedIn ? "/dashboard" : "/login")}
          >
            {isSignedIn ? t(lang, "openDashboard") : t(lang, "login")}
          </button>
        </div>
      </header>

      {!hasFirebaseConfig && (
        <div className="banner" role="status">
          <span>{t(lang, "noFirebaseBanner")}</span>
          {missingFirebaseVars.length > 0 && <code>{missingFirebaseVars.join(", ")}</code>}
        </div>
      )}

      <section className="hero-section">
        <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <span
            className="badge"
            style={{ background: "rgba(255,255,255,0.16)", color: "#ffffff", alignSelf: "flex-start" }}
          >
            <ShieldCheck size={14} /> {t(lang, "dpdpBadge")}
          </span>
          <h1 style={{ margin: 0, fontSize: "clamp(26px, 4vw, 40px)", lineHeight: 1.15 }}>
            {t(lang, "heroTitle")}
          </h1>
          <p style={{ margin: 0, opacity: 0.92, fontSize: 16 }}>{t(lang, "heroSubtitle")}</p>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap", marginTop: 6 }}>
            <button
              type="button"
              className="btn"
              style={{ background: "#fbbf24", color: "#1f1600", borderColor: "transparent" }}
              onClick={() => navigate(isSignedIn ? "/dashboard" : "/login")}
            >
              {isSignedIn ? t(lang, "openDashboard") : t(lang, "signInWithGoogle")}
            </button>
            <button
              type="button"
              className="btn"
              style={{ background: "rgba(255,255,255,0.14)", color: "#ffffff", borderColor: "rgba(255,255,255,0.35)" }}
              onClick={() => navigate("/register")}
            >
              {t(lang, "registerSchool")} / {t(lang, "registerCollege")}
            </button>
          </div>
        </div>

        <div
          className="card"
          style={{
            background: "rgba(15, 23, 42, 0.35)",
            borderColor: "rgba(255,255,255,0.2)",
            color: "#ffffff",
            display: "flex",
            flexDirection: "column",
            gap: 10,
          }}
        >
          <strong style={{ fontSize: 15 }}>
            {lang === "hi" ? "एकीकृत मल्टी-प्लेटफ़ॉर्म आर्किटेक्चर" : "Unified Multi-Platform Architecture"}
          </strong>
          <div style={{ display: "flex", gap: 8, alignItems: "center", fontSize: 14 }}>
            <Smartphone size={16} /> Native Android (Kotlin + Jetpack Compose)
          </div>
          <div style={{ display: "flex", gap: 8, alignItems: "center", fontSize: 14 }}>
            <Globe size={16} /> Responsive Web Dashboard (React + TypeScript on Vercel)
          </div>
          <div style={{ display: "flex", gap: 8, alignItems: "center", fontSize: 14 }}>
            <Lock size={16} /> Shared Firebase Auth + Cloud Firestore + Zero-Trust Rules
          </div>
          <div style={{ display: "flex", gap: 8, alignItems: "center", fontSize: 14 }}>
            <Building2 size={16} /> Future iOS Ready via Shared Multi-Tenant Schema
          </div>
        </div>
      </section>

      <section className="grid-3">
        <div className="card">
          <Users size={22} color="var(--primary)" />
          <h3 style={{ marginBottom: 6 }}>
            {lang === "hi" ? "8 भूमिकाएँ व सख्त अनुमतियाँ" : "8 Role Dashboards & RBAC"}
          </h3>
          <p style={{ margin: 0, color: "var(--text-muted)", fontSize: 14 }}>
            {lang === "hi"
              ? "सुपर एडमिन, मालिक, एडमिन, प्रधानाचार्य, शिक्षक, लेखाकार, अभिभावक और छात्र।"
              : "Super Admin, School Owner, School Admin, Principal, Teacher, Accountant, Parent, and Student."}
          </p>
        </div>
        <div className="card">
          <CheckCircle2 size={22} color="var(--teal)" />
          <h3 style={{ marginBottom: 6 }}>
            {lang === "hi" ? "छात्र, शिक्षक, कर्मचारी व अकादमिक" : "Complete People & Academics"}
          </h3>
          <p style={{ margin: 0, color: "var(--text-muted)", fontSize: 14 }}>
            {lang === "hi"
              ? "9-टैब छात्र प्रोफ़ाइल, 7 कर्मचारी श्रेणियाँ, कक्षा/वर्ग, पदोन्नति और अभिभावक लिंकिंग।"
              : "9-tab Student Profiles, 7 Staff categories, Classes, Sections, Academic Years, Promotion & Parent Linking."}
          </p>
        </div>
        <div className="card">
          <ShieldCheck size={22} color="var(--secondary)" />
          <h3 style={{ marginBottom: 6 }}>
            {lang === "hi" ? "स्कूल-स्तरीय डेटा अलगाव" : "Strict Tenant Isolation"}
          </h3>
          <p style={{ margin: 0, color: "var(--text-muted)", fontSize: 14 }}>
            {lang === "hi"
              ? "एक स्कूल का डेटा दूसरे स्कूल या अनधिकृत उपयोगकर्ता को कभी दिखाई नहीं देता।"
              : "Firestore security rules isolate every school, medical record, salary sheet, and parent link."}
          </p>
        </div>
      </section>

      <section className="card">
        <h2 style={{ marginTop: 0 }}>{lang === "hi" ? "8 उपयोगकर्ता भूमिकाएँ" : "Supported Platform Roles"}</h2>
        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))", gap: 10 }}>
          {USER_ROLES.map((r) => (
            <div key={r.value} style={{ padding: 12, borderRadius: 10, background: "var(--surface-alt)" }}>
              <div style={{ fontWeight: 700, fontSize: 14 }}>{lang === "hi" ? r.labelHi : r.labelEn}</div>
              <div style={{ fontSize: 11, color: "var(--text-muted)" }}>{r.value}</div>
            </div>
          ))}
        </div>
      </section>

      {plans.length > 0 && (
        <section className="card">
          <h2 style={{ marginTop: 0 }}>{lang === "hi" ? "सक्रिय सब्सक्रिप्शन प्लान" : "Live Subscription Plans"}</h2>
          <div className="grid-3">
            {plans.map((p) => (
              <div key={p.id} style={{ padding: 14, borderRadius: 12, border: "1px solid var(--border)" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                  <strong>{lang === "hi" ? p.nameHi : p.nameEn}</strong>
                  <span className="badge badge-primary">{p.code}</span>
                </div>
                <div style={{ fontSize: 22, fontWeight: 800, margin: "8px 0" }}>₹{p.monthlyPriceInr}/mo</div>
                <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
                  {lang === "hi" ? p.featuresSummaryHi : p.featuresSummaryEn}
                </div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
