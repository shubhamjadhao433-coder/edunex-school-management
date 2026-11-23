import React, { useMemo, useState } from "react";
import { BellPlus, CheckCircle2, Database, IndianRupee, Save } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import {
  computeSchoolAdminKpis,
  netPayableInr,
  USER_ROLES,
  type AttendanceRecord,
  type AttendanceStatus,
  type FeeRecord,
  type MembershipStatus,
  type NotificationCategory,
  type School,
  type SchoolClass,
  type SchoolMembership,
  type SchoolNotification,
  type StaffMember,
  type Student,
  type SupportTicket,
  type Teacher,
  type UserRole,
} from "../types/edunex";

interface SchoolDashboardPageProps {
  section:
    | "DASHBOARD"
    | "ATTENDANCE"
    | "FEES"
    | "NOTIFICATIONS"
    | "SETTINGS"
    | "SUBSCRIPTION"
    | "PROFILE"
    | "SUPPORT";
  lang: AppLang;
  navigate: (to: string) => void;
  school: School | null;
  activeRole: UserRole;
  students: Student[];
  teachers: Teacher[];
  staff: StaffMember[];
  classes: SchoolClass[];
  attendance: AttendanceRecord[];
  fees: FeeRecord[];
  notifications: SchoolNotification[];
  members: SchoolMembership[];
  tickets: SupportTicket[];
  onSeedSampleData: () => Promise<void>;
  onMarkAttendance: (student: Student, dateKey: string, status: AttendanceStatus) => Promise<void>;
  onCreateInvoice: (
    student: Student,
    input: { title: string; amountInr: number; discountInr: number; lateFeeInr: number; dueDate: string }
  ) => Promise<void>;
  onSubmitParentPaymentRef: (fee: FeeRecord, method: string, ref: string) => Promise<void>;
  onVerifyFeePaid: (fee: FeeRecord, method: string) => Promise<void>;
  onPublishNotification: (input: {
    title: string;
    message: string;
    category: NotificationCategory;
    targetRole: string;
  }) => Promise<void>;
  onUpdateMember: (memberUid: string, role: UserRole, status: MembershipStatus) => Promise<void>;
  onUpdateSettings: (patch: {
    schoolName: string;
    schoolType: string;
    studentStrength: number;
    address: string;
    district: string;
    city: string;
    state: string;
    pinCode: string;
    principalName: string;
    contactPhone: string;
    contactEmail: string;
    academicYear: string;
    workingDays: string;
    timeZone: string;
    notificationsEnabled: boolean;
  }) => Promise<void>;
  onCreateTicket: (subject: string, description: string) => Promise<void>;
}

export const SchoolDashboardPage: React.FC<SchoolDashboardPageProps> = ({
  section,
  lang,
  navigate,
  school,
  activeRole,
  students,
  teachers,
  staff,
  classes,
  attendance,
  fees,
  notifications,
  members,
  tickets,
  onSeedSampleData,
  onMarkAttendance,
  onCreateInvoice,
  onSubmitParentPaymentRef,
  onVerifyFeePaid,
  onPublishNotification,
  onUpdateMember,
  onUpdateSettings,
  onCreateTicket,
}) => {
  const today = new Date().toISOString().slice(0, 10);
  const [dateKey, setDateKey] = useState(today);
  const [invoiceForm, setInvoiceForm] = useState({
    studentId: students[0]?.id || "",
    title: "Term Tuition Fee",
    amountInr: "12000",
    discountInr: "0",
    lateFeeInr: "0",
    dueDate: today,
  });
  const [payRefs, setPayRefs] = useState<Record<string, string>>({});
  const [notifForm, setNotifForm] = useState({
    title: "",
    message: "",
    category: "ANNOUNCEMENT" as NotificationCategory,
    targetRole: "ALL",
  });
  const [ticketForm, setTicketForm] = useState({ subject: "", description: "" });
  const [settingsForm, setSettingsForm] = useState(() => ({
    schoolName: school?.schoolName || "",
    schoolType: school?.schoolType || "K-12",
    studentStrength: String(school?.studentStrength || 500),
    address: school?.address || "",
    district: school?.district || "",
    city: school?.city || "",
    state: school?.state || "",
    pinCode: school?.pinCode || "",
    principalName: school?.principalName || "",
    contactPhone: school?.contactPhone || "",
    contactEmail: school?.contactEmail || "",
    academicYear: school?.academicYear || "2026-27",
    workingDays: school?.workingDays || "Mon-Sat",
    timeZone: school?.timeZone || "Asia/Kolkata",
    notificationsEnabled: school?.notificationsEnabled ?? true,
  }));

  const kpis = useMemo(
    () => computeSchoolAdminKpis(students, teachers, staff, classes, attendance, fees, today),
    [students, teachers, staff, classes, attendance, fees, today]
  );

  if (!school) {
    return (
      <div className="card">
        <h2>{lang === "hi" ? "कोई सक्रिय स्कूल चयनित नहीं है" : "No Active School Workspace Selected"}</h2>
        <p style={{ color: "var(--text-muted)" }}>
          {lang === "hi"
            ? "नया स्कूल पंजीकृत करें या स्कूल कोड से जुड़ें।"
            : "Register a new school or join an existing campus with a School Join Code."}
        </p>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
          <button type="button" className="btn btn-primary" onClick={() => navigate("/register")}>
            {t(lang, "registerSchool")}
          </button>
          <button type="button" className="btn" onClick={() => navigate("/login")}>
            {lang === "hi" ? "स्कूल कोड से जुड़ें" : "Join with Code"}
          </button>
        </div>
      </div>
    );
  }

  const isLeadership = ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "PRINCIPAL"].includes(activeRole);
  const canManageFees = isLeadership || activeRole === "ACCOUNTANT";

  if (section === "ATTENDANCE") {
    return (
      <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <h2 style={{ margin: 0 }}>{t(lang, "attendance")}</h2>
          <input type="date" className="input" style={{ maxWidth: 180 }} value={dateKey} onChange={(e) => setDateKey(e.target.value)} />
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Student</th>
                <th>Class</th>
                <th>Status ({dateKey})</th>
                {activeRole !== "PARENT" && activeRole !== "STUDENT" && <th>Mark</th>}
              </tr>
            </thead>
            <tbody>
              {students.filter((s) => !s.archived).map((stu) => {
                const rec = attendance.find((a) => a.studentId === stu.id && a.dateKey === dateKey);
                return (
                  <tr key={stu.id}>
                    <td>
                      <strong>{stu.fullName}</strong>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{stu.admissionNo}</div>
                    </td>
                    <td>
                      {stu.className}-{stu.section}
                    </td>
                    <td>
                      <span className="badge badge-primary">{rec?.status || "UNMARKED"}</span>
                    </td>
                    {activeRole !== "PARENT" && activeRole !== "STUDENT" && (
                      <td>
                        <div style={{ display: "flex", gap: 6 }}>
                          {(["PRESENT", "ABSENT", "LATE"] as const).map((st) => (
                            <button
                              key={st}
                              type="button"
                              className={`btn btn-sm ${rec?.status === st ? "btn-primary" : ""}`}
                              onClick={() => onMarkAttendance(stu, dateKey, st)}
                            >
                              {st}
                            </button>
                          ))}
                        </div>
                      </td>
                    )}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
    );
  }

  if (section === "FEES") {
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        {canManageFees && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Create Fee Invoice</h3>
            <form
              className="grid-3"
              onSubmit={async (e) => {
                e.preventDefault();
                const stu = students.find((s) => s.id === (invoiceForm.studentId || students[0]?.id));
                if (!stu) return;
                await onCreateInvoice(stu, {
                  title: invoiceForm.title,
                  amountInr: Number(invoiceForm.amountInr) || 1000,
                  discountInr: Number(invoiceForm.discountInr) || 0,
                  lateFeeInr: Number(invoiceForm.lateFeeInr) || 0,
                  dueDate: invoiceForm.dueDate,
                });
              }}
            >
              <select
                className="select"
                value={invoiceForm.studentId || students[0]?.id || ""}
                onChange={(e) => setInvoiceForm({ ...invoiceForm, studentId: e.target.value })}
              >
                {students.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.fullName} ({s.admissionNo})
                  </option>
                ))}
              </select>
              <input
                className="input"
                placeholder="Fee Title"
                value={invoiceForm.title}
                onChange={(e) => setInvoiceForm({ ...invoiceForm, title: e.target.value })}
              />
              <input
                type="number"
                className="input"
                placeholder="Amount INR"
                value={invoiceForm.amountInr}
                onChange={(e) => setInvoiceForm({ ...invoiceForm, amountInr: e.target.value })}
              />
              <input
                type="number"
                className="input"
                placeholder="Discount INR"
                value={invoiceForm.discountInr}
                onChange={(e) => setInvoiceForm({ ...invoiceForm, discountInr: e.target.value })}
              />
              <input
                type="date"
                className="input"
                value={invoiceForm.dueDate}
                onChange={(e) => setInvoiceForm({ ...invoiceForm, dueDate: e.target.value })}
              />
              <button type="submit" className="btn btn-primary">
                <IndianRupee size={15} /> Issue Invoice
              </button>
            </form>
          </div>
        )}

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Fee Ledger</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Student</th>
                  <th>Title</th>
                  <th>Net Payable</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {fees.map((f) => (
                  <tr key={f.id}>
                    <td>
                      <strong>{f.studentName}</strong>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{f.className}</div>
                    </td>
                    <td>{f.title}</td>
                    <td>₹{netPayableInr(f).toLocaleString("en-IN")}</td>
                    <td>
                      <span className={`badge ${f.status === "PAID" ? "badge-success" : "badge-warn"}`}>{f.status}</span>
                      {f.receiptNumber && <div style={{ fontSize: 11 }}>{f.receiptNumber}</div>}
                    </td>
                    <td>
                      {f.status !== "PAID" && activeRole === "PARENT" && (
                        <div style={{ display: "flex", gap: 6 }}>
                          <input
                            className="input"
                            style={{ maxWidth: 160 }}
                            placeholder="UPI / UTR Ref"
                            value={payRefs[f.id] || ""}
                            onChange={(e) => setPayRefs((p) => ({ ...p, [f.id]: e.target.value }))}
                          />
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => onSubmitParentPaymentRef(f, "UPI", payRefs[f.id] || "UTR12345")}
                          >
                            Submit Ref
                          </button>
                        </div>
                      )}
                      {f.status !== "PAID" && canManageFees && (
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => onVerifyFeePaid(f, "Cash/UPI")}>
                          Verify & Issue Receipt
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    );
  }

  if (section === "NOTIFICATIONS") {
    return (
      <div className="grid-2">
        {isLeadership && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Publish Announcement</h3>
            <form
              style={{ display: "flex", flexDirection: "column", gap: 10 }}
              onSubmit={async (e) => {
                e.preventDefault();
                await onPublishNotification(notifForm);
                setNotifForm({ ...notifForm, title: "", message: "" });
              }}
            >
              <input
                className="input"
                required
                placeholder="Title"
                value={notifForm.title}
                onChange={(e) => setNotifForm({ ...notifForm, title: e.target.value })}
              />
              <textarea
                className="textarea"
                required
                rows={4}
                placeholder="Announcement message"
                value={notifForm.message}
                onChange={(e) => setNotifForm({ ...notifForm, message: e.target.value })}
              />
              <button type="submit" className="btn btn-primary">
                <BellPlus size={15} /> Publish
              </button>
            </form>
          </div>
        )}
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Campus Notifications</h3>
          <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
            {notifications.map((n) => (
              <div key={n.id} style={{ padding: 12, borderRadius: 10, background: "var(--surface-alt)" }}>
                <strong>{n.title}</strong>
                <p style={{ margin: "4px 0", fontSize: 13 }}>{n.message}</p>
                <div style={{ fontSize: 11, color: "var(--text-muted)" }}>
                  {n.category} • By {n.senderName}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    );
  }

  if (section === "SETTINGS") {
    return (
      <div className="card">
        <h2 style={{ marginTop: 0 }}>{t(lang, "settings")}</h2>
        <form
          className="grid-2"
          onSubmit={async (e) => {
            e.preventDefault();
            await onUpdateSettings({
              ...settingsForm,
              studentStrength: Number(settingsForm.studentStrength) || 100,
            });
          }}
        >
          <div className="field">
            <label>School Name</label>
            <input
              className="input"
              value={settingsForm.schoolName}
              onChange={(e) => setSettingsForm({ ...settingsForm, schoolName: e.target.value })}
            />
          </div>
          <div className="field">
            <label>Principal Name</label>
            <input
              className="input"
              value={settingsForm.principalName}
              onChange={(e) => setSettingsForm({ ...settingsForm, principalName: e.target.value })}
            />
          </div>
          <div className="field">
            <label>Academic Year</label>
            <input
              className="input"
              value={settingsForm.academicYear}
              onChange={(e) => setSettingsForm({ ...settingsForm, academicYear: e.target.value })}
            />
          </div>
          <div className="field">
            <label>Working Days</label>
            <input
              className="input"
              value={settingsForm.workingDays}
              onChange={(e) => setSettingsForm({ ...settingsForm, workingDays: e.target.value })}
            />
          </div>
          <div className="field">
            <label>Contact Phone</label>
            <input
              className="input"
              value={settingsForm.contactPhone}
              onChange={(e) => setSettingsForm({ ...settingsForm, contactPhone: e.target.value })}
            />
          </div>
          <div className="field">
            <label>Contact Email</label>
            <input
              className="input"
              value={settingsForm.contactEmail}
              onChange={(e) => setSettingsForm({ ...settingsForm, contactEmail: e.target.value })}
            />
          </div>
          <div style={{ gridColumn: "1 / -1" }}>
            <button type="submit" className="btn btn-primary" disabled={!isLeadership}>
              <Save size={15} /> {t(lang, "save")}
            </button>
          </div>
        </form>
      </div>
    );
  }

  if (section === "SUBSCRIPTION") {
    return (
      <div className="card">
        <h2 style={{ marginTop: 0 }}>{t(lang, "subscription")}</h2>
        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">Plan Code</span>
            <span className="kpi-value">{school.subscriptionPlan || "TRIAL"}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Status</span>
            <span className="kpi-value">{school.subscriptionStatus}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Billing Cycle</span>
            <span className="kpi-value">{school.billingCycle}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Monthly Rate</span>
            <span className="kpi-value">₹{school.monthlyPriceInr}</span>
          </div>
        </div>
      </div>
    );
  }

  if (section === "PROFILE") {
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className="card">
          <h2 style={{ marginTop: 0 }}>{school.schoolName}</h2>
          <p style={{ color: "var(--text-muted)" }}>
            Join Code: <strong>{school.joinCode}</strong> • Affiliation: {school.affiliationBoard} • Reg No:{" "}
            {school.registrationNumber}
            <br />
            {school.address}, {school.district}, {school.state} - {school.pinCode}
          </p>
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Campus Members & Pending Approvals</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Role</th>
                  <th>Status</th>
                  {isLeadership && <th>Approve / Manage</th>}
                </tr>
              </thead>
              <tbody>
                {members.map((m) => (
                  <tr key={m.id}>
                    <td>
                      <strong>{m.displayName}</strong>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{m.email}</div>
                    </td>
                    <td>{m.role}</td>
                    <td>
                      <span className={`badge ${m.status === "ACTIVE" ? "badge-success" : "badge-warn"}`}>{m.status}</span>
                    </td>
                    {isLeadership && (
                      <td>
                        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                          <select
                            className="select"
                            style={{ maxWidth: 160 }}
                            value={m.role}
                            onChange={(e) => onUpdateMember(m.memberUid, e.target.value as UserRole, m.status)}
                          >
                            {USER_ROLES.filter((r) => r.value !== "SUPER_ADMIN").map((r) => (
                              <option key={r.value} value={r.value}>
                                {r.labelEn}
                              </option>
                            ))}
                          </select>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => onUpdateMember(m.memberUid, m.role, "ACTIVE")}
                          >
                            Activate
                          </button>
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    );
  }

  if (section === "SUPPORT") {
    return (
      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Create Support Ticket</h3>
          <form
            style={{ display: "flex", flexDirection: "column", gap: 10 }}
            onSubmit={async (e) => {
              e.preventDefault();
              await onCreateTicket(ticketForm.subject, ticketForm.description);
              setTicketForm({ subject: "", description: "" });
            }}
          >
            <input
              className="input"
              required
              placeholder="Subject"
              value={ticketForm.subject}
              onChange={(e) => setTicketForm({ ...ticketForm, subject: e.target.value })}
            />
            <textarea
              className="textarea"
              required
              rows={4}
              placeholder="Describe issue"
              value={ticketForm.description}
              onChange={(e) => setTicketForm({ ...ticketForm, description: e.target.value })}
            />
            <button type="submit" className="btn btn-primary">
              Submit Ticket
            </button>
          </form>
        </div>
        <div className="card">
          <h3 style={{ marginTop: 0 }}>My Support Tickets</h3>
          {tickets.map((tk) => (
            <div key={tk.id} style={{ padding: 10, borderBottom: "1px solid var(--border)" }}>
              <strong>{tk.subject}</strong> <span className="badge badge-primary">{tk.status}</span>
              <div style={{ fontSize: 13, color: "var(--text-muted)" }}>{tk.description}</div>
            </div>
          ))}
        </div>
      </div>
    );
  }

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 12 }}>
        <div>
          <h2 style={{ margin: 0 }}>{school.schoolName}</h2>
          <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
            {school.district}, {school.state} • Academic Year {school.academicYear} • Role: {activeRole}
          </div>
        </div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          {isLeadership && students.length === 0 && (
            <button type="button" className="btn btn-secondary" onClick={onSeedSampleData}>
              <Database size={15} /> Initialize Starter Campus Data
            </button>
          )}
          <button type="button" className="btn btn-primary" onClick={() => navigate("/dashboard/students")}>
            Manage Students
          </button>
        </div>
      </div>

      <div className="kpi-grid">
        <div className="kpi-card">
          <span className="kpi-label">Active Students</span>
          <span className="kpi-value">{kpis.totalStudents}</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Teachers / Total Staff</span>
          <span className="kpi-value">
            {kpis.totalTeachers} / {kpis.totalStaff}
          </span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Active Classes</span>
          <span className="kpi-value">{kpis.totalClasses}</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Today's Present / Absent</span>
          <span className="kpi-value">
            {kpis.todaysPresent} / {kpis.todaysAbsent}
          </span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Fees Collected</span>
          <span className="kpi-value">₹{kpis.feesCollectedInr.toLocaleString("en-IN")}</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Pending Fees</span>
          <span className="kpi-value">₹{kpis.pendingFeesInr.toLocaleString("en-IN")}</span>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Quick Modules</h3>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/students")}>
              Students
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/teachers")}>
              Teachers
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/staff")}>
              Staff
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/academics")}>
              Classes & Academics
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/parent-linking")}>
              Parent Linking
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/attendance")}>
              Attendance
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/fees")}>
              Fees
            </button>
          </div>
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Campus Verification</h3>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <CheckCircle2 size={18} color="var(--teal)" />
            <span>
              Verification: <strong>{school.verificationStatus}</strong> • Join Code: <strong>{school.joinCode}</strong>
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};
