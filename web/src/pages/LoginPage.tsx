import React, { useState } from "react";
import { ArrowLeft, KeyRound, School as SchoolIcon, ShieldCheck, UserPlus } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import { USER_ROLES, type SavedSchoolTenant, type School, type UserRole } from "../types/edunex";

interface LoginPageProps {
  lang: AppLang;
  navigate: (to: string) => void;
  hasFirebaseConfig: boolean;
  missingFirebaseVars?: string[];
  isSignedIn: boolean;
  userEmail: string | null;
  userName: string | null;
  schools: School[];
  savedTenants: SavedSchoolTenant[];
  busy: boolean;
  error: string | null;
  onGoogleSignIn: () => Promise<void>;
  onJoinSchool: (params: {
    joinCode: string;
    role: UserRole;
    fullName?: string;
    credentialId?: string;
    contactPhone?: string;
  }) => Promise<void>;
  onClaimGeneratedId?: (params: { generatedId: string; activationCode: string }) => Promise<void>;
  onSelectSchool: (school: School) => Promise<void>;
}

export const LoginPage: React.FC<LoginPageProps> = ({
  lang,
  navigate,
  hasFirebaseConfig,
  missingFirebaseVars = [],
  isSignedIn,
  userEmail,
  userName,
  schools,
  savedTenants,
  busy,
  error,
  onGoogleSignIn,
  onJoinSchool,
  onClaimGeneratedId,
  onSelectSchool,
}) => {
  const [mode, setMode] = useState<"SIGNIN" | "JOIN" | "CLAIM">("SIGNIN");
  const [joinCode, setJoinCode] = useState("");
  const [role, setRole] = useState<UserRole>("TEACHER");
  const [fullName, setFullName] = useState(userName || "");
  const [credentialId, setCredentialId] = useState("");
  const [contactPhone, setContactPhone] = useState("");
  const [dpdpAccepted, setDpdpAccepted] = useState(true);
  const [generatedId, setGeneratedId] = useState("");
  const [activationCode, setActivationCode] = useState("");
  const [localError, setLocalError] = useState<string | null>(null);

  const handleJoinSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLocalError(null);
    if (mode === "CLAIM") {
      const cleanId = generatedId.trim().toUpperCase().replace(/\s+/g, "");
      const cleanAct = activationCode.trim().toUpperCase().replace(/\s+/g, "");
      if (cleanId.length < 8) {
        setLocalError("Enter a valid Generated ID (e.g. EDU-SCH123-STU-0001).");
        return;
      }
      if (cleanAct.length < 6) {
        setLocalError("Enter the 8-character one-time Activation Code issued by your institution.");
        return;
      }
      if (onClaimGeneratedId) {
        await onClaimGeneratedId({ generatedId: cleanId, activationCode: cleanAct });
      }
      return;
    }

    const cleanCode = joinCode.trim().toUpperCase().replace(/\s+/g, "");
    if (!/^[A-Z0-9_-]{4,24}$/.test(cleanCode)) {
      setLocalError(
        lang === "hi"
          ? "कृपया 4-24 अक्षरों का मान्य स्कूल कोड दर्ज करें।"
          : "Enter a valid 4-24 character School Join Code."
      );
      return;
    }
    if (mode === "JOIN") {
      if (fullName.trim().length < 2) {
        setLocalError(lang === "hi" ? "कृपया पूरा नाम दर्ज करें।" : "Enter your full name.");
        return;
      }
      if (credentialId.trim().length < 2) {
        setLocalError(lang === "hi" ? "कृपया स्कूल आईडी दर्ज करें।" : "Enter your Employee/Admission Credential ID.");
        return;
      }
      if (!dpdpAccepted) {
        setLocalError(lang === "hi" ? "DPDP सहमति आवश्यक है।" : "Please accept DPDP Act 2023 consent.");
        return;
      }
    }
    await onJoinSchool({
      joinCode: cleanCode,
      role,
      fullName: fullName.trim() || undefined,
      credentialId: credentialId.trim() || undefined,
      contactPhone: contactPhone.trim() || undefined,
    });
  };

  return (
    <div className="page-content" style={{ maxWidth: 960 }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
        <button type="button" className="btn btn-sm" onClick={() => navigate("/")}>
          <ArrowLeft size={15} /> {t(lang, "home")}
        </button>
        <button type="button" className="btn btn-sm" onClick={() => navigate("/register")}>
          {t(lang, "registerSchool")} / {t(lang, "registerCollege")}
        </button>
      </div>

      {!hasFirebaseConfig && (
        <div className="banner" role="alert">
          <span>{t(lang, "noFirebaseBanner")}</span>
          {missingFirebaseVars.length > 0 && <code>{missingFirebaseVars.join(", ")}</code>}
        </div>
      )}

      {(error || localError) && (
        <div className="banner banner-error" role="alert">
          <span>{localError || error}</span>
        </div>
      )}

      <div className="grid-2">
        <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <ShieldCheck size={22} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{lang === "hi" ? "Google प्रमाणीकरण" : "EduNexOne Sign-In"}</h2>
          </div>
          <p style={{ margin: 0, color: "var(--text-muted)", fontSize: 14 }}>
            {lang === "hi"
              ? "Android और Web दोनों में एक ही Firebase Google खाते का उपयोग होता है।"
              : "Authenticate with Firebase Google Sign-In for tenant-isolated access to your school or college."}
          </p>

          {!isSignedIn ? (
            <button
              type="button"
              className="btn btn-primary"
              disabled={busy || !hasFirebaseConfig}
              onClick={onGoogleSignIn}
            >
              <KeyRound size={16} />
              <span>{busy ? t(lang, "loading") : t(lang, "signInWithGoogle")}</span>
            </button>
          ) : (
            <div style={{ padding: 12, borderRadius: 12, background: "var(--surface-alt)" }}>
              <div style={{ fontWeight: 700 }}>{userName || "Signed In User"}</div>
              <div style={{ fontSize: 13, color: "var(--text-muted)" }}>{userEmail}</div>
              <div style={{ marginTop: 10, display: "flex", gap: 8, flexWrap: "wrap" }}>
                <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate("/dashboard")}>
                  {t(lang, "openDashboard")}
                </button>
              </div>
            </div>
          )}

          {savedTenants.length > 0 && (
            <div>
              <div className="nav-label" style={{ paddingLeft: 0 }}>
                {lang === "hi" ? "सहेजे गए स्कूल क्रेडेंशियल" : "Saved Campus Workspaces"}
              </div>
              <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
                {savedTenants.map((st) => (
                  <button
                    key={`${st.schoolId}-${st.joinCode}`}
                    type="button"
                    className="btn"
                    style={{ justifyContent: "space-between" }}
                    onClick={() => {
                      setJoinCode(st.joinCode);
                      setRole(st.roleName);
                      setCredentialId(st.credentialId);
                    }}
                  >
                    <span>
                      {st.schoolName} ({st.joinCode})
                    </span>
                    <span className="badge badge-primary">{st.roleName}</span>
                  </button>
                ))}
              </div>
            </div>
          )}

          {schools.length > 0 && (
            <div>
              <div className="nav-label" style={{ paddingLeft: 0 }}>
                {lang === "hi" ? "आपके स्कूल" : "Your Member Institutions"}
              </div>
              <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
                {schools.map((s) => (
                  <button
                    key={s.id}
                    type="button"
                    className="btn"
                    style={{ justifyContent: "space-between" }}
                    onClick={async () => {
                      await onSelectSchool(s);
                      navigate("/dashboard");
                    }}
                  >
                    <span>{s.schoolName}</span>
                    <span className="badge badge-success">{s.institutionCode || s.joinCode}</span>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>

        <div className="card">
          <div className="tabs" style={{ marginBottom: 14 }}>
            <button
              type="button"
              className={`tab-btn ${mode === "SIGNIN" ? "active" : ""}`}
              onClick={() => setMode("SIGNIN")}
            >
              <SchoolIcon size={14} /> {lang === "hi" ? "स्कूल कोड से लॉगिन" : "School Code Sign-In"}
            </button>
            <button
              type="button"
              className={`tab-btn ${mode === "JOIN" ? "active" : ""}`}
              onClick={() => setMode("JOIN")}
            >
              <UserPlus size={14} /> {lang === "hi" ? "स्कूल से जुड़ें" : "Register with School"}
            </button>
            <button
              type="button"
              className={`tab-btn ${mode === "CLAIM" ? "active" : ""}`}
              onClick={() => setMode("CLAIM")}
            >
              <KeyRound size={14} /> {t(lang, "generatedIdLogin")}
            </button>
          </div>

          <form onSubmit={handleJoinSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            {mode === "CLAIM" ? (
              <>
                <div className="field">
                  <label htmlFor="generatedIdInput">Generated Student / Teacher ID</label>
                  <input
                    id="generatedIdInput"
                    className="input"
                    placeholder="e.g. EDU-SCHBVM123-STU-0001"
                    value={generatedId}
                    onChange={(e) => setGeneratedId(e.target.value.toUpperCase())}
                  />
                </div>
                <div className="field">
                  <label htmlFor="activationCodeInput">One-Time Activation Code</label>
                  <input
                    id="activationCodeInput"
                    className="input"
                    placeholder="8-character activation code"
                    value={activationCode}
                    onChange={(e) => setActivationCode(e.target.value.toUpperCase())}
                  />
                </div>
              </>
            ) : (
              <>
                <div className="field">
                  <label htmlFor="joinCodeInput">{lang === "hi" ? "स्कूल कोड (Join Code)" : "School Join Code"}</label>
                  <input
                    id="joinCodeInput"
                    className="input"
                    placeholder="e.g. BVM101"
                    value={joinCode}
                    onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
                  />
                </div>

                <div className="field">
                  <label htmlFor="roleSelect">{lang === "hi" ? "भूमिका चुनें" : "Campus Role"}</label>
                  <select
                    id="roleSelect"
                    className="select"
                    value={role}
                    onChange={(e) => setRole(e.target.value as UserRole)}
                  >
                    {USER_ROLES.filter((r) => r.value !== "SUPER_ADMIN" && r.value !== "SCHOOL_OWNER").map((r) => (
                      <option key={r.value} value={r.value}>
                        {lang === "hi" ? r.labelHi : r.labelEn}
                      </option>
                    ))}
                  </select>
                </div>

                {mode === "JOIN" && (
                  <>
                    <div className="field">
                      <label htmlFor="fullNameInput">{lang === "hi" ? "पूरा नाम" : "Full Name"}</label>
                      <input
                        id="fullNameInput"
                        className="input"
                        value={fullName}
                        onChange={(e) => setFullName(e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label htmlFor="credInput">
                        {lang === "hi" ? "कर्मचारी / प्रवेश आईडी" : "Employee Code / Admission No"}
                      </label>
                      <input
                        id="credInput"
                        className="input"
                        placeholder="EMP-104 / ADM-2401"
                        value={credentialId}
                        onChange={(e) => setCredentialId(e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label htmlFor="phoneInput">{lang === "hi" ? "फ़ोन नंबर (वैकल्पिक)" : "Phone (Optional)"}</label>
                      <input
                        id="phoneInput"
                        className="input"
                        value={contactPhone}
                        onChange={(e) => setContactPhone(e.target.value)}
                      />
                    </div>
                    <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13 }}>
                      <input
                        type="checkbox"
                        checked={dpdpAccepted}
                        onChange={(e) => setDpdpAccepted(e.target.checked)}
                      />
                      <span>
                        {lang === "hi"
                          ? "मैं DPDP अधिनियम 2023 डेटा सहमति स्वीकार करता/करती हूँ।"
                          : "I accept DPDP Act 2023 data processing consent."}
                      </span>
                    </label>
                  </>
                )}
              </>
            )}

            <button type="submit" className="btn btn-primary" disabled={busy || !isSignedIn}>
              {mode === "CLAIM"
                ? "Activate & Enter Campus"
                : mode === "SIGNIN"
                ? lang === "hi"
                  ? "स्कूल में प्रवेश करें"
                  : "Enter School Workspace"
                : lang === "hi"
                ? "सदस्यता अनुरोध भेजें"
                : "Submit Campus Registration"}
            </button>
            {!isSignedIn && (
              <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                {lang === "hi"
                  ? "पहले ऊपर Google से साइन इन करें, फिर क्रेडेंशियल सबमिट करें।"
                  : "Sign in with Google first, then submit your School Join Code or Generated ID."}
              </div>
            )}
          </form>
        </div>
      </div>
    </div>
  );
};
