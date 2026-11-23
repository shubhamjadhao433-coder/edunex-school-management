import React, { useState } from "react";
import { ArrowLeft, Building2, CheckCircle2, FileUp } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import type { BillingCycle, School, SubscriptionPlanConfig } from "../types/edunex";

interface SchoolOnboardingPageProps {
  lang: AppLang;
  navigate: (to: string) => void;
  isSignedIn: boolean;
  plans: SubscriptionPlanConfig[];
  mySchools: School[];
  busy: boolean;
  onRegisterSchool: (input: {
    schoolName: string;
    schoolType: string;
    registrationNumber: string;
    affiliationBoard: string;
    studentStrength: number;
    address: string;
    district: string;
    city: string;
    state: string;
    pinCode: string;
    principalName: string;
    contactPhone: string;
    contactEmail: string;
    verificationDocName: string;
    dpdpConsentAccepted: boolean;
    selectedPlan: SubscriptionPlanConfig | null;
    billingCycle: BillingCycle;
  }) => Promise<void>;
  onResubmitDoc: (school: School, docName: string) => Promise<void>;
}

export const SchoolOnboardingPage: React.FC<SchoolOnboardingPageProps> = ({
  lang,
  navigate,
  isSignedIn,
  plans,
  mySchools,
  busy,
  onRegisterSchool,
  onResubmitDoc,
}) => {
  const [schoolName, setSchoolName] = useState("");
  const [schoolType, setSchoolType] = useState("K-12");
  const [registrationNumber, setRegistrationNumber] = useState("");
  const [affiliationBoard, setAffiliationBoard] = useState("CBSE");
  const [studentStrength, setStudentStrength] = useState("500");
  const [address, setAddress] = useState("");
  const [district, setDistrict] = useState("");
  const [city, setCity] = useState("");
  const [stateName, setStateName] = useState("Maharashtra");
  const [pinCode, setPinCode] = useState("");
  const [principalName, setPrincipalName] = useState("");
  const [contactPhone, setContactPhone] = useState("");
  const [contactEmail, setContactEmail] = useState("");
  const [docName, setDocName] = useState("affiliation_certificate.pdf");
  const [billingCycle, setBillingCycle] = useState<BillingCycle>("MONTHLY");
  const [selectedPlanId, setSelectedPlanId] = useState<string>(plans[0]?.id || "");
  const [dpdpConsent, setDpdpConsent] = useState(true);
  const [err, setErr] = useState<string | null>(null);
  const [resubmitNames, setResubmitNames] = useState<Record<string, string>>({});

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr(null);
    if (!isSignedIn) {
      setErr(lang === "hi" ? "कृपया पहले Google से साइन इन करें।" : "Please sign in with Google first.");
      return;
    }
    if (schoolName.trim().length < 2 || registrationNumber.trim().length < 2 || principalName.trim().length < 2) {
      setErr(lang === "hi" ? "सभी अनिवार्य फ़ील्ड भरें।" : "Fill all required school and principal details.");
      return;
    }
    if (!dpdpConsent) {
      setErr(lang === "hi" ? "DPDP सहमति आवश्यक है।" : "DPDP Act 2023 consent is required.");
      return;
    }
    try {
      const plan = plans.find((p) => p.id === selectedPlanId) || plans[0] || null;
      await onRegisterSchool({
        schoolName,
        schoolType,
        registrationNumber,
        affiliationBoard,
        studentStrength: Number.parseInt(studentStrength || "100", 10) || 100,
        address,
        district,
        city: city || district,
        state: stateName,
        pinCode,
        principalName,
        contactPhone,
        contactEmail,
        verificationDocName: docName,
        dpdpConsentAccepted: dpdpConsent,
        selectedPlan: plan,
        billingCycle,
      });
      navigate("/dashboard");
    } catch (e2) {
      setErr((e2 as Error).message);
    }
  };

  return (
    <div className="page-content" style={{ maxWidth: 1040 }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10 }}>
        <button type="button" className="btn btn-sm" onClick={() => navigate("/")}>
          <ArrowLeft size={15} /> {t(lang, "home")}
        </button>
        {!isSignedIn && (
          <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate("/login")}>
            {t(lang, "signInWithGoogle")}
          </button>
        )}
      </div>

      {err && <div className="banner banner-error">{err}</div>}

      {mySchools.length > 0 && (
        <div className="card">
          <h3 style={{ marginTop: 0 }}>
            {lang === "hi" ? "आपके पंजीकृत स्कूल व सत्यापन स्थिति" : "Application Tracking & Verification Status"}
          </h3>
          <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
            {mySchools.map((s) => (
              <div
                key={s.id}
                style={{ padding: 12, borderRadius: 10, border: "1px solid var(--border)", display: "flex", flexDirection: "column", gap: 8 }}
              >
                <div style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: 8 }}>
                  <strong>{s.schoolName}</strong>
                  <div style={{ display: "flex", gap: 6 }}>
                    <span className="badge badge-primary">{s.joinCode}</span>
                    <span className="badge badge-warn">{s.verificationStatus}</span>
                    <span className="badge badge-success">{s.subscriptionStatus}</span>
                  </div>
                </div>
                {s.infoRequestMessage && (
                  <div style={{ fontSize: 13, color: "var(--secondary)" }}>
                    Admin Request: {s.infoRequestMessage}
                  </div>
                )}
                {s.rejectionReason && (
                  <div style={{ fontSize: 13, color: "var(--danger)" }}>Reason: {s.rejectionReason}</div>
                )}
                {s.verificationStatus === "MORE_INFO_REQUIRED" && (
                  <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                    <input
                      className="input"
                      style={{ maxWidth: 320 }}
                      placeholder="updated_registration_doc.pdf"
                      value={resubmitNames[s.id] || ""}
                      onChange={(e) => setResubmitNames((p) => ({ ...p, [s.id]: e.target.value }))}
                    />
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={() => onResubmitDoc(s, resubmitNames[s.id] || "updated_doc.pdf")}
                    >
                      <FileUp size={14} /> {lang === "hi" ? "दस्तावेज़ पुनः भेजें" : "Resubmit Info"}
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="card">
        <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 14 }}>
          <Building2 size={22} color="var(--primary)" />
          <h2 style={{ margin: 0 }}>{t(lang, "registerSchool")}</h2>
        </div>
        <form onSubmit={handleSubmit} className="grid-2">
          <div className="field">
            <label>School Name *</label>
            <input className="input" required value={schoolName} onChange={(e) => setSchoolName(e.target.value)} />
          </div>
          <div className="field">
            <label>School Type</label>
            <select className="select" value={schoolType} onChange={(e) => setSchoolType(e.target.value)}>
              <option value="K-12">K-12</option>
              <option value="Primary">Primary</option>
              <option value="Secondary">Secondary</option>
              <option value="Junior College">Junior College</option>
            </select>
          </div>
          <div className="field">
            <label>Registration Number *</label>
            <input
              className="input"
              required
              value={registrationNumber}
              onChange={(e) => setRegistrationNumber(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Affiliation Board</label>
            <select className="select" value={affiliationBoard} onChange={(e) => setAffiliationBoard(e.target.value)}>
              <option value="CBSE">CBSE</option>
              <option value="ICSE">ICSE</option>
              <option value="State Board">State Board</option>
              <option value="IB">IB</option>
            </select>
          </div>
          <div className="field">
            <label>Principal Name *</label>
            <input className="input" required value={principalName} onChange={(e) => setPrincipalName(e.target.value)} />
          </div>
          <div className="field">
            <label>Student Strength</label>
            <input
              type="number"
              className="input"
              value={studentStrength}
              onChange={(e) => setStudentStrength(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Contact Phone *</label>
            <input className="input" required value={contactPhone} onChange={(e) => setContactPhone(e.target.value)} />
          </div>
          <div className="field">
            <label>Contact Email *</label>
            <input
              type="email"
              className="input"
              required
              value={contactEmail}
              onChange={(e) => setContactEmail(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Address *</label>
            <input className="input" required value={address} onChange={(e) => setAddress(e.target.value)} />
          </div>
          <div className="field">
            <label>District *</label>
            <input className="input" required value={district} onChange={(e) => setDistrict(e.target.value)} />
          </div>
          <div className="field">
            <label>City</label>
            <input className="input" value={city} onChange={(e) => setCity(e.target.value)} />
          </div>
          <div className="field">
            <label>State *</label>
            <input className="input" required value={stateName} onChange={(e) => setStateName(e.target.value)} />
          </div>
          <div className="field">
            <label>PIN Code *</label>
            <input className="input" required value={pinCode} onChange={(e) => setPinCode(e.target.value)} />
          </div>
          <div className="field">
            <label>Verification Document Name</label>
            <input className="input" value={docName} onChange={(e) => setDocName(e.target.value)} />
          </div>
          <div className="field">
            <label>Subscription Plan</label>
            <select className="select" value={selectedPlanId} onChange={(e) => setSelectedPlanId(e.target.value)}>
              {plans.length === 0 ? (
                <option value="">Trial Request (Starter)</option>
              ) : (
                plans.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nameEn} — ₹{p.monthlyPriceInr}/mo
                  </option>
                ))
              )}
            </select>
          </div>
          <div className="field">
            <label>Billing Cycle</label>
            <select
              className="select"
              value={billingCycle}
              onChange={(e) => setBillingCycle(e.target.value as BillingCycle)}
            >
              <option value="MONTHLY">Monthly</option>
              <option value="ANNUAL">Annual</option>
            </select>
          </div>

          <div style={{ gridColumn: "1 / -1", display: "flex", flexDirection: "column", gap: 12 }}>
            <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13 }}>
              <input type="checkbox" checked={dpdpConsent} onChange={(e) => setDpdpConsent(e.target.checked)} />
              <span>
                {lang === "hi"
                  ? "मैं DPDP अधिनियम 2023 के तहत स्कूल व छात्र डेटा प्रसंस्करण की सहमति देता/देती हूँ।"
                  : "I consent to school and student data processing under DPDP Act 2023."}
              </span>
            </label>
            <button type="submit" className="btn btn-primary" disabled={busy || !isSignedIn}>
              <CheckCircle2 size={16} />
              <span>{busy ? t(lang, "loading") : t(lang, "registerSchool")}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
