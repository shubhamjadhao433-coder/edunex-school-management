import React, { useState } from "react";
import { ArrowLeft, Building2, CheckCircle2, FileUp, GraduationCap } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import type { BillingCycle, InstitutionType, School, SubscriptionPlanConfig } from "../types/edunex";

interface SchoolOnboardingPageProps {
  lang: AppLang;
  navigate: (to: string) => void;
  isSignedIn: boolean;
  plans: SubscriptionPlanConfig[];
  mySchools: School[];
  busy: boolean;
  initialInstitutionType?: InstitutionType;
  onRegisterSchool: (input: {
    institutionType: InstitutionType;
    schoolName: string;
    schoolType: string;
    registrationNumber: string;
    affiliationBoard: string;
    recognitionDetails: string;
    authorizedAdminName: string;
    website: string;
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
  onResubmitApplication: (
    school: School,
    input: {
      schoolName: string;
      affiliationBoard: string;
      recognitionDetails: string;
      authorizedAdminName: string;
      website: string;
      address: string;
      district: string;
      state: string;
      pinCode: string;
      principalName: string;
      contactPhone: string;
      contactEmail: string;
      verificationDocName: string;
    }
  ) => Promise<void>;
}

export const SchoolOnboardingPage: React.FC<SchoolOnboardingPageProps> = ({
  lang,
  navigate,
  isSignedIn,
  plans,
  mySchools,
  busy,
  initialInstitutionType = "SCHOOL",
  onRegisterSchool,
  onResubmitApplication,
}) => {
  const [institutionType, setInstitutionType] = useState<InstitutionType>(initialInstitutionType);
  const [schoolName, setSchoolName] = useState("");
  const [schoolType, setSchoolType] = useState(initialInstitutionType === "COLLEGE" ? "Degree College" : "K-12");
  const [registrationNumber, setRegistrationNumber] = useState("");
  const [affiliationBoard, setAffiliationBoard] = useState(initialInstitutionType === "COLLEGE" ? "UGC / University" : "CBSE");
  const [recognitionDetails, setRecognitionDetails] = useState("");
  const [authorizedAdminName, setAuthorizedAdminName] = useState("");
  const [website, setWebsite] = useState("");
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
  const [resubmitDrafts, setResubmitDrafts] = useState<
    Record<string, { schoolName: string; affiliationBoard: string; recognitionDetails: string; authorizedAdminName: string; docName: string }>
  >({});

  const switchInstitutionType = (next: InstitutionType) => {
    setInstitutionType(next);
    if (next === "COLLEGE") {
      setSchoolType("Degree College");
      setAffiliationBoard("UGC / University");
    } else {
      setSchoolType("K-12");
      setAffiliationBoard("CBSE");
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr(null);
    if (!isSignedIn) {
      setErr(lang === "hi" ? "कृपया पहले Google से साइन इन करें।" : "Please sign in with Google first.");
      return;
    }
    if (schoolName.trim().length < 2 || registrationNumber.trim().length < 2 || principalName.trim().length < 2) {
      setErr(lang === "hi" ? "सभी अनिवार्य फ़ील्ड भरें।" : "Fill all required institution and principal/head details.");
      return;
    }
    if (!dpdpConsent) {
      setErr(lang === "hi" ? "DPDP सहमति आवश्यक है।" : "DPDP Act 2023 consent is required.");
      return;
    }
    try {
      const plan = plans.find((p) => p.id === selectedPlanId) || plans[0] || null;
      await onRegisterSchool({
        institutionType,
        schoolName,
        schoolType,
        registrationNumber,
        affiliationBoard,
        recognitionDetails,
        authorizedAdminName: authorizedAdminName || principalName,
        website,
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
            {lang === "hi" ? "पंजीकृत संस्थान व सत्यापन स्थिति" : "Application Tracking & Verification Status"}
          </h3>
          <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
            {mySchools.map((s) => {
              const draft = resubmitDrafts[s.id] || {
                schoolName: s.schoolName,
                affiliationBoard: s.affiliationBoard,
                recognitionDetails: s.recognitionDetails || "",
                authorizedAdminName: s.authorizedAdminName || s.principalName,
                docName: s.verificationDocName,
              };
              const canResubmit = s.verificationStatus === "MORE_INFO_REQUIRED" || s.verificationStatus === "REJECTED";
              return (
                <div
                  key={s.id}
                  style={{ padding: 12, borderRadius: 10, border: "1px solid var(--border)", display: "flex", flexDirection: "column", gap: 8 }}
                >
                  <div style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: 8 }}>
                    <div>
                      <strong>{s.schoolName}</strong>{" "}
                      <span className="badge">{s.institutionType || "SCHOOL"}</span>
                    </div>
                    <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                      <span className="badge badge-primary">{s.institutionCode || s.joinCode}</span>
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
                    <div style={{ fontSize: 13, color: "var(--danger)" }}>Rejection Reason: {s.rejectionReason}</div>
                  )}
                  {canResubmit && (
                    <div className="grid-2" style={{ gap: 8, marginTop: 4 }}>
                      <input
                        className="input"
                        placeholder="Institution Name"
                        value={draft.schoolName}
                        onChange={(e) =>
                          setResubmitDrafts((p) => ({ ...p, [s.id]: { ...draft, schoolName: e.target.value } }))
                        }
                      />
                      <input
                        className="input"
                        placeholder="Board / University"
                        value={draft.affiliationBoard}
                        onChange={(e) =>
                          setResubmitDrafts((p) => ({ ...p, [s.id]: { ...draft, affiliationBoard: e.target.value } }))
                        }
                      />
                      <input
                        className="input"
                        placeholder="Recognition Details"
                        value={draft.recognitionDetails}
                        onChange={(e) =>
                          setResubmitDrafts((p) => ({ ...p, [s.id]: { ...draft, recognitionDetails: e.target.value } }))
                        }
                      />
                      <input
                        className="input"
                        placeholder="Updated Verification Document"
                        value={draft.docName}
                        onChange={(e) =>
                          setResubmitDrafts((p) => ({ ...p, [s.id]: { ...draft, docName: e.target.value } }))
                        }
                      />
                      <div style={{ gridColumn: "1 / -1" }}>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          onClick={async () => {
                            try {
                              setErr(null);
                              await onResubmitApplication(s, {
                                schoolName: draft.schoolName,
                                affiliationBoard: draft.affiliationBoard,
                                recognitionDetails: draft.recognitionDetails,
                                authorizedAdminName: draft.authorizedAdminName,
                                website: s.website || "",
                                address: s.address,
                                district: s.district,
                                state: s.state,
                                pinCode: s.pinCode,
                                principalName: s.principalName,
                                contactPhone: s.contactPhone,
                                contactEmail: s.contactEmail,
                                verificationDocName: draft.docName || "updated_doc.pdf",
                              });
                            } catch (e3) {
                              setErr((e3 as Error).message);
                            }
                          }}
                        >
                          <FileUp size={14} /> {lang === "hi" ? "आवेदन पुनः भेजें" : "Edit & Resubmit Application"}
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}

      <div className="card">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10, marginBottom: 14 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            {institutionType === "COLLEGE" ? <GraduationCap size={22} color="var(--primary)" /> : <Building2 size={22} color="var(--primary)" />}
            <h2 style={{ margin: 0 }}>
              {institutionType === "COLLEGE" ? t(lang, "registerCollege") : t(lang, "registerSchool")}
            </h2>
          </div>
          <div className="tabs" style={{ borderBottom: "none", paddingBottom: 0 }}>
            <button
              type="button"
              className={`tab-btn ${institutionType === "SCHOOL" ? "active" : ""}`}
              onClick={() => switchInstitutionType("SCHOOL")}
            >
              {t(lang, "registerSchool")}
            </button>
            <button
              type="button"
              className={`tab-btn ${institutionType === "COLLEGE" ? "active" : ""}`}
              onClick={() => switchInstitutionType("COLLEGE")}
            >
              {t(lang, "registerCollege")}
            </button>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="grid-2">
          <div className="field">
            <label>{institutionType === "COLLEGE" ? "College Name *" : "School Name *"}</label>
            <input className="input" required value={schoolName} onChange={(e) => setSchoolName(e.target.value)} />
          </div>
          <div className="field">
            <label>{institutionType === "COLLEGE" ? "College Category" : "School Type"}</label>
            <select className="select" value={schoolType} onChange={(e) => setSchoolType(e.target.value)}>
              {institutionType === "COLLEGE" ? (
                <>
                  <option value="Degree College">Degree College</option>
                  <option value="Engineering / Poly">Engineering / Polytechnic</option>
                  <option value="Junior College">Junior College</option>
                  <option value="Autonomous Institute">Autonomous Institute</option>
                </>
              ) : (
                <>
                  <option value="K-12">K-12</option>
                  <option value="Primary">Primary</option>
                  <option value="Secondary">Secondary</option>
                  <option value="Junior College">Junior College</option>
                </>
              )}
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
            <label>{institutionType === "COLLEGE" ? "Affiliating University / UGC" : "Affiliation Board"}</label>
            <input className="input" value={affiliationBoard} onChange={(e) => setAffiliationBoard(e.target.value)} />
          </div>
          <div className="field">
            <label>Recognition / Accreditation Details</label>
            <input
              className="input"
              placeholder={institutionType === "COLLEGE" ? "NAAC A+ / AICTE Code" : "UDISE / State Govt Recognition No"}
              value={recognitionDetails}
              onChange={(e) => setRecognitionDetails(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Authorized Admin Name</label>
            <input
              className="input"
              placeholder="Primary Admin / Registrar Name"
              value={authorizedAdminName}
              onChange={(e) => setAuthorizedAdminName(e.target.value)}
            />
          </div>
          <div className="field">
            <label>{institutionType === "COLLEGE" ? "Principal / Director Name *" : "Principal Name *"}</label>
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
            <label>Official Email *</label>
            <input
              type="email"
              className="input"
              required
              value={contactEmail}
              onChange={(e) => setContactEmail(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Website (Optional)</label>
            <input className="input" placeholder="https://campus.edu.in" value={website} onChange={(e) => setWebsite(e.target.value)} />
          </div>
          <div className="field">
            <label>Verification Document Name</label>
            <input className="input" value={docName} onChange={(e) => setDocName(e.target.value)} />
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
                  ? "मैं DPDP अधिनियम 2023 के तहत संस्थान व छात्र डेटा प्रसंस्करण की सहमति देता/देती हूँ।"
                  : "I consent to institution and student data processing under DPDP Act 2023."}
              </span>
            </label>
            <button type="submit" className="btn btn-primary" disabled={busy || !isSignedIn}>
              <CheckCircle2 size={16} />
              <span>
                {busy
                  ? t(lang, "loading")
                  : institutionType === "COLLEGE"
                  ? t(lang, "registerCollege")
                  : t(lang, "registerSchool")}
              </span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
