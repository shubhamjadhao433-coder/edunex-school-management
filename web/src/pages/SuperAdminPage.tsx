import React, { useMemo, useState } from "react";
import { ShieldCheck, Sparkles } from "lucide-react";
import { type AppLang } from "../i18n/strings";
import {
  computeSuperAdminKpis,
  type AuditLog,
  type FeeRecord,
  type School,
  type Student,
  type SubscriptionPlanConfig,
  type SubscriptionStatus,
  type SupportTicket,
  type Teacher,
  type TicketStatus,
  type VerificationStatus,
} from "../types/edunex";

interface SuperAdminPageProps {
  lang: AppLang;
  isSuperAdmin: boolean;
  schools: School[];
  students: Student[];
  teachers: Teacher[];
  fees: FeeRecord[];
  plans: SubscriptionPlanConfig[];
  tickets: SupportTicket[];
  auditLogs: AuditLog[];
  searchQuery: string;
  onUpdateSchoolStatus: (
    school: School,
    verification: VerificationStatus,
    subscription: SubscriptionStatus,
    opts?: { rejectionReason?: string; reviewNotes?: string; infoRequestMessage?: string; actionLabel?: string }
  ) => Promise<void>;
  onSeedPlans: () => Promise<void>;
  onSavePlan: (plan: Omit<SubscriptionPlanConfig, "id"> & { id?: string }) => Promise<void>;
  onUpdateTicket: (id: string, status: TicketStatus, assignedTo?: string, notes?: string) => Promise<void>;
}

export const SuperAdminPage: React.FC<SuperAdminPageProps> = ({
  lang,
  isSuperAdmin,
  schools,
  students,
  teachers,
  fees,
  plans,
  tickets,
  auditLogs,
  searchQuery,
  onUpdateSchoolStatus,
  onSeedPlans,
  onSavePlan,
  onUpdateTicket,
}) => {
  const [tab, setTab] = useState<"OVERVIEW" | "SCHOOLS" | "VERIFICATION" | "PLANS" | "SUPPORT">("OVERVIEW");
  const [instFilter, setInstFilter] = useState<"ALL" | "SCHOOL" | "COLLEGE">("ALL");
  const [stateFilter, setStateFilter] = useState("ALL");
  const [verifFilter, setVerifFilter] = useState("ALL");
  const [subFilter, setSubFilter] = useState("ALL");
  const [selectedSchool, setSelectedSchool] = useState<School | null>(null);
  const [actionNote, setActionNote] = useState("");
  const [planForm, setPlanForm] = useState({
    code: "",
    nameEn: "",
    nameHi: "",
    monthlyPriceInr: "1999",
    annualPriceInr: "19990",
    maxStudents: "1000",
    maxStaff: "100",
    featuresSummaryEn: "",
    featuresSummaryHi: "",
    active: true,
  });

  const kpis = useMemo(
    () => computeSuperAdminKpis(schools, students, teachers, fees),
    [schools, students, teachers, fees]
  );

  const states = useMemo(
    () => Array.from(new Set(schools.map((s) => s.state).filter(Boolean))).sort(),
    [schools]
  );

  const filteredSchools = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return schools.filter((s) => {
      const instType = (s.institutionType || "SCHOOL").toUpperCase();
      const matchesInst = instFilter === "ALL" || instType === instFilter;
      const matchesQ =
        !q ||
        s.schoolName.toLowerCase().includes(q) ||
        s.registrationNumber.toLowerCase().includes(q) ||
        s.district.toLowerCase().includes(q) ||
        s.joinCode.toLowerCase().includes(q) ||
        (s.institutionCode || "").toLowerCase().includes(q);
      const matchesState = stateFilter === "ALL" || s.state === stateFilter;
      const matchesVerif = verifFilter === "ALL" || s.verificationStatus === verifFilter;
      const matchesSub = subFilter === "ALL" || s.subscriptionStatus === subFilter;
      return matchesInst && matchesQ && matchesState && matchesVerif && matchesSub;
    });
  }, [schools, searchQuery, instFilter, stateFilter, verifFilter, subFilter]);

  if (!isSuperAdmin) {
    return (
      <div className="banner banner-error">
        <span>
          {lang === "hi"
            ? "सुपर एडमिन कंट्रोल सेंटर केवल सत्यापित प्लेटफ़ॉर्म मालिक के लिए है।"
            : "Access denied: Super Admin Control Center requires verified platform owner credentials."}
        </span>
      </div>
    );
  }

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <ShieldCheck size={22} color="var(--primary)" />
          <div>
            <h2 style={{ margin: 0 }}>{lang === "hi" ? "सुपर एडमिन कंट्रोल सेंटर" : "Super Admin Control Center"}</h2>
            <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
              {lang === "hi" ? "लाइव डेटाबेस प्लेटफ़ॉर्म आँकड़े और सत्यापन" : "Database-driven platform governance & revenue"}
            </div>
          </div>
        </div>
        <div className="tabs" style={{ borderBottom: "none", paddingBottom: 0 }}>
          {(["OVERVIEW", "SCHOOLS", "VERIFICATION", "PLANS", "SUPPORT"] as const).map((tKey) => (
            <button
              key={tKey}
              type="button"
              className={`tab-btn ${tab === tKey ? "active" : ""}`}
              onClick={() => setTab(tKey)}
            >
              {tKey}
            </button>
          ))}
        </div>
      </div>

      {tab === "OVERVIEW" && (
        <>
          <div className="kpi-grid">
            <div className="kpi-card">
              <span className="kpi-label">Registered Schools</span>
              <span className="kpi-value">{kpis.totalSchools}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Pending Applications</span>
              <span className="kpi-value">{kpis.pendingApplications}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Approved / Active Schools</span>
              <span className="kpi-value">
                {kpis.approvedSchools} / {kpis.activeSchools}
              </span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Rejected / Suspended</span>
              <span className="kpi-value">
                {kpis.rejectedSchools} / {kpis.suspendedSchools}
              </span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Total Students / Teachers</span>
              <span className="kpi-value">
                {kpis.totalStudents} / {kpis.totalTeachers}
              </span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Active / Expired Subscriptions</span>
              <span className="kpi-value">
                {kpis.activeSubscriptions} / {kpis.expiredSubscriptions}
              </span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Monthly Recurring Revenue</span>
              <span className="kpi-value">₹{kpis.mrrInr.toLocaleString("en-IN")}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Total Payments</span>
              <span className="kpi-value">₹{kpis.totalPaymentsInr.toLocaleString("en-IN")}</span>
            </div>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Recent Audit Logs</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Action</th>
                    <th>School</th>
                    <th>Actor</th>
                    <th>Details</th>
                  </tr>
                </thead>
                <tbody>
                  {auditLogs.slice(0, 8).map((log) => (
                    <tr key={log.id}>
                      <td>
                        <span className="badge badge-primary">{log.action}</span>
                      </td>
                      <td>{log.schoolName}</td>
                      <td>{log.actorName}</td>
                      <td>{log.details}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {(tab === "SCHOOLS" || tab === "VERIFICATION") && (
        <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            <select
              className="select"
              style={{ maxWidth: 180 }}
              aria-label="Filter by institution type"
              value={instFilter}
              onChange={(e) => setInstFilter(e.target.value as "ALL" | "SCHOOL" | "COLLEGE")}
            >
              <option value="ALL">All Institutions</option>
              <option value="SCHOOL">Schools Only</option>
              <option value="COLLEGE">Colleges Only</option>
            </select>
            <select className="select" style={{ maxWidth: 200 }} value={stateFilter} onChange={(e) => setStateFilter(e.target.value)}>
              <option value="ALL">All States</option>
              {states.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
            <select className="select" style={{ maxWidth: 200 }} value={verifFilter} onChange={(e) => setVerifFilter(e.target.value)}>
              <option value="ALL">All Verification</option>
              <option value="PENDING">PENDING</option>
              <option value="UNDER_REVIEW">UNDER_REVIEW</option>
              <option value="MORE_INFO_REQUIRED">MORE_INFO_REQUIRED</option>
              <option value="APPROVED">APPROVED</option>
              <option value="REJECTED">REJECTED</option>
              <option value="SUSPENDED">SUSPENDED</option>
            </select>
            <select className="select" style={{ maxWidth: 200 }} value={subFilter} onChange={(e) => setSubFilter(e.target.value)}>
              <option value="ALL">All Subscriptions</option>
              <option value="TRIAL">TRIAL</option>
              <option value="ACTIVE">ACTIVE</option>
              <option value="EXPIRED">EXPIRED</option>
            </select>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Institution</th>
                  <th>Location</th>
                  <th>Plan</th>
                  <th>Verification</th>
                  <th>Subscription</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredSchools
                  .filter((s) =>
                    tab === "VERIFICATION"
                      ? ["PENDING", "UNDER_REVIEW", "MORE_INFO_REQUIRED"].includes(s.verificationStatus)
                      : true
                  )
                  .map((school) => (
                    <tr key={school.id}>
                      <td>
                        <strong>{school.schoolName}</strong>{" "}
                        <span className="badge">{school.institutionType || "SCHOOL"}</span>
                        <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                          {school.registrationNumber} • {school.institutionCode || school.joinCode}
                        </div>
                      </td>
                      <td>
                        {school.district}, {school.state}
                      </td>
                      <td>
                        {school.subscriptionPlan} (₹{school.monthlyPriceInr})
                      </td>
                      <td>
                        <span className="badge badge-warn">{school.verificationStatus}</span>
                      </td>
                      <td>
                        <span className="badge badge-primary">{school.subscriptionStatus}</span>
                      </td>
                      <td>
                        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                          <button type="button" className="btn btn-sm" onClick={() => setSelectedSchool(school)}>
                            Inspect
                          </button>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => onUpdateSchoolStatus(school, "APPROVED", "ACTIVE", { actionLabel: "SCHOOL_APPROVED" })}
                          >
                            Approve
                          </button>
                          {school.verificationStatus !== "SUSPENDED" ? (
                            <button
                              type="button"
                              className="btn btn-danger btn-sm"
                              onClick={() =>
                                onUpdateSchoolStatus(school, "SUSPENDED", school.subscriptionStatus, {
                                  actionLabel: "SCHOOL_SUSPENDED",
                                })
                              }
                            >
                              Suspend
                            </button>
                          ) : (
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() =>
                                onUpdateSchoolStatus(school, "APPROVED", "ACTIVE", { actionLabel: "SCHOOL_REACTIVATED" })
                              }
                            >
                              Reactivate
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {selectedSchool && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>
              {selectedSchool.schoolName} ({selectedSchool.institutionType || "SCHOOL"})
            </h3>
            <p style={{ fontSize: 13, color: "var(--text-muted)" }}>
              Code: {selectedSchool.institutionCode || selectedSchool.joinCode} • Owner: {selectedSchool.ownerName} ({selectedSchool.ownerEmail})
              <br />
              Principal/Admin: {selectedSchool.authorizedAdminName || selectedSchool.principalName} • Doc: {selectedSchool.verificationDocName}
              <br />
              Board/University: {selectedSchool.affiliationBoard} • Recognition: {selectedSchool.recognitionDetails || "—"} • Website: {selectedSchool.website || "—"}
            </p>
            <div className="field" style={{ marginBottom: 12 }}>
              <label>Review Notes / Rejection Reason / More Info Message</label>
              <textarea
                className="textarea"
                rows={3}
                value={actionNote}
                onChange={(e) => setActionNote(e.target.value)}
              />
            </div>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={async () => {
                  await onUpdateSchoolStatus(selectedSchool, "APPROVED", "ACTIVE", {
                    reviewNotes: actionNote,
                    actionLabel: "SCHOOL_APPROVED",
                  });
                  setSelectedSchool(null);
                  setActionNote("");
                }}
              >
                Approve & Activate
              </button>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={async () => {
                  await onUpdateSchoolStatus(selectedSchool, "UNDER_REVIEW", selectedSchool.subscriptionStatus, {
                    reviewNotes: actionNote,
                  });
                  setSelectedSchool(null);
                }}
              >
                Mark Under Review
              </button>
              <button
                type="button"
                className="btn btn-sm"
                onClick={async () => {
                  await onUpdateSchoolStatus(selectedSchool, "MORE_INFO_REQUIRED", selectedSchool.subscriptionStatus, {
                    infoRequestMessage: actionNote || "Please upload clear affiliation certificate.",
                  });
                  setSelectedSchool(null);
                }}
              >
                Request More Info
              </button>
              <button
                type="button"
                className="btn btn-danger btn-sm"
                onClick={async () => {
                  await onUpdateSchoolStatus(selectedSchool, "REJECTED", "EXPIRED", {
                    rejectionReason: actionNote || "Verification mismatch",
                  });
                  setSelectedSchool(null);
                }}
              >
                Reject
              </button>
              <button type="button" className="btn btn-sm" onClick={() => setSelectedSchool(null)}>
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {tab === "PLANS" && (
        <div className="grid-2">
          <div className="card">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12 }}>
              <h3 style={{ margin: 0 }}>Subscription Plans</h3>
              <button type="button" className="btn btn-sm" onClick={onSeedPlans}>
                <Sparkles size={14} /> Seed Starter Plans
              </button>
            </div>
            <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
              {plans.map((p) => (
                <div key={p.id} style={{ padding: 12, borderRadius: 10, border: "1px solid var(--border)" }}>
                  <div style={{ display: "flex", justifyContent: "space-between" }}>
                    <strong>
                      {p.nameEn} ({p.code})
                    </strong>
                    <span>₹{p.monthlyPriceInr}/mo</span>
                  </div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    Max {p.maxStudents} students • {p.maxStaff} staff • {p.active ? "Active" : "Inactive"}
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Create / Update Plan</h3>
            <form
              style={{ display: "flex", flexDirection: "column", gap: 10 }}
              onSubmit={async (e) => {
                e.preventDefault();
                await onSavePlan({
                  code: planForm.code,
                  nameEn: planForm.nameEn,
                  nameHi: planForm.nameHi || planForm.nameEn,
                  monthlyPriceInr: Number(planForm.monthlyPriceInr) || 0,
                  annualPriceInr: Number(planForm.annualPriceInr) || 0,
                  maxStudents: Number(planForm.maxStudents) || 500,
                  maxStaff: Number(planForm.maxStaff) || 50,
                  featuresSummaryEn: planForm.featuresSummaryEn || "Full school suite",
                  featuresSummaryHi: planForm.featuresSummaryHi || "संपूर्ण स्कूल सूट",
                  active: planForm.active,
                });
                setPlanForm({ ...planForm, code: "", nameEn: "", nameHi: "" });
              }}
            >
              <input
                className="input"
                placeholder="Code (e.g. ENTERPRISE)"
                required
                value={planForm.code}
                onChange={(e) => setPlanForm({ ...planForm, code: e.target.value })}
              />
              <input
                className="input"
                placeholder="Plan Name (English)"
                required
                value={planForm.nameEn}
                onChange={(e) => setPlanForm({ ...planForm, nameEn: e.target.value })}
              />
              <input
                className="input"
                placeholder="Plan Name (Hindi)"
                value={planForm.nameHi}
                onChange={(e) => setPlanForm({ ...planForm, nameHi: e.target.value })}
              />
              <div className="grid-2">
                <input
                  type="number"
                  className="input"
                  placeholder="Monthly INR"
                  value={planForm.monthlyPriceInr}
                  onChange={(e) => setPlanForm({ ...planForm, monthlyPriceInr: e.target.value })}
                />
                <input
                  type="number"
                  className="input"
                  placeholder="Annual INR"
                  value={planForm.annualPriceInr}
                  onChange={(e) => setPlanForm({ ...planForm, annualPriceInr: e.target.value })}
                />
              </div>
              <button type="submit" className="btn btn-primary">
                Save Plan
              </button>
            </form>
          </div>
        </div>
      )}

      {tab === "SUPPORT" && (
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Support Tickets</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Subject</th>
                  <th>School</th>
                  <th>Status</th>
                  <th>Update</th>
                </tr>
              </thead>
              <tbody>
                {tickets.map((tk) => (
                  <tr key={tk.id}>
                    <td>
                      <strong>{tk.subject}</strong>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{tk.description}</div>
                    </td>
                    <td>{tk.schoolName}</td>
                    <td>
                      <span className="badge badge-primary">{tk.status}</span>
                    </td>
                    <td>
                      <div style={{ display: "flex", gap: 6 }}>
                        <button
                          type="button"
                          className="btn btn-sm"
                          onClick={() => onUpdateTicket(tk.id, "IN_PROGRESS")}
                        >
                          In Progress
                        </button>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          onClick={() => onUpdateTicket(tk.id, "RESOLVED")}
                        >
                          Resolve
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
};
