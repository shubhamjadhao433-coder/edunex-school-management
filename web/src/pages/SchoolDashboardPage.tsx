import React, { useMemo, useState } from "react";
import { BellPlus, Check, CheckCheck, CheckCircle2, Database, ExternalLink, IndianRupee, QrCode, Save } from "lucide-react";
import { QrCodeSvgCard } from "../components/QrCodeCard";
import { buildStudentQrPayload } from "../lib/qrMatrix";
import { t, type AppLang } from "../i18n/strings";
import {
  computeSchoolAdminKpis,
  effectivePaidAmountInr,
  netPayableInr,
  USER_ROLES,
  type AttendanceRecord,
  type AttendanceStatus,
  type FeePaymentRecord,
  type FeeRecord,
  type MembershipStatus,
  type NotificationCategory,
  type NotificationPreferences,
  type School,
  type SchoolClass,
  type SchoolMembership,
  type SchoolNotification,
  type StaffMember,
  type Student,
  type SupportTicket,
  type Teacher,
  type UserProfile,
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
  currentUid?: string | null;
  profile?: UserProfile | null;
  feePayments?: FeePaymentRecord[];
  onMarkNotificationRead?: (notificationId: string) => Promise<void>;
  onMarkAllNotificationsRead?: () => Promise<void>;
  onUpdateNotificationPrefs?: (prefs: NotificationPreferences) => Promise<void>;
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
  currentUid = null,
  profile = null,
  feePayments = [],
  onMarkNotificationRead,
  onMarkAllNotificationsRead,
  onUpdateNotificationPrefs,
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
  const [notifCategoryFilter, setNotifCategoryFilter] = useState<"ALL" | NotificationCategory>("ALL");
  const [notifUnreadOnly, setNotifUnreadOnly] = useState(false);
  const [notifBusy, setNotifBusy] = useState(false);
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

  const isLeadership = ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "COLLEGE_ADMIN", "PRINCIPAL"].includes(activeRole);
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
    const prefs: NotificationPreferences = {
      announcements: profile?.notificationPrefs?.announcements ?? true,
      feeAlerts: profile?.notificationPrefs?.feeAlerts ?? true,
      attendanceAlerts: profile?.notificationPrefs?.attendanceAlerts ?? true,
      verificationAlerts: profile?.notificationPrefs?.verificationAlerts ?? true,
    };
    const isReadByMe = (n: SchoolNotification) =>
      Boolean(currentUid && (n.readByUids || []).includes(currentUid));
    const unreadCount = currentUid ? notifications.filter((n) => !isReadByMe(n)).length : 0;
    const filteredNotifs = notifications.filter((n) => {
      if (notifCategoryFilter !== "ALL" && n.category !== notifCategoryFilter) return false;
      if (notifUnreadOnly && isReadByMe(n)) return false;
      return true;
    });

    const togglePref = async (key: keyof NotificationPreferences) => {
      if (!onUpdateNotificationPrefs) return;
      setNotifBusy(true);
      try {
        await onUpdateNotificationPrefs({ ...prefs, [key]: !prefs[key] });
      } finally {
        setNotifBusy(false);
      }
    };

    const resolveDeepLinkRoute = (deepLink?: string | null): string | null => {
      if (!deepLink) return null;
      if (deepLink === "FEES") return "/dashboard/fees";
      if (deepLink === "ATTENDANCE") return "/dashboard/attendance";
      if (deepLink === "STUDENTS") return "/dashboard/students";
      if (deepLink === "PROFILE") return "/dashboard/profile";
      if (deepLink === "HOMEWORK") return "/dashboard/homework";
      if (deepLink === "EXAMINATIONS") return "/dashboard/examinations";
      if (deepLink === "TIMETABLE") return "/dashboard/timetable";
      if (deepLink === "CALENDAR") return "/dashboard/calendar";
      if (deepLink === "MESSAGES") return "/dashboard/messages";
      return null;
    };

    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className={isLeadership ? "grid-2" : undefined}>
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
                <div className="grid-2">
                  <select
                    className="select"
                    value={notifForm.category}
                    onChange={(e) => setNotifForm({ ...notifForm, category: e.target.value as NotificationCategory })}
                  >
                    <option value="ANNOUNCEMENT">ANNOUNCEMENT</option>
                    <option value="FEE_ALERT">FEE_ALERT</option>
                    <option value="ATTENDANCE">ATTENDANCE</option>
                    <option value="VERIFICATION">VERIFICATION</option>
                  </select>
                  <select
                    className="select"
                    value={notifForm.targetRole}
                    onChange={(e) => setNotifForm({ ...notifForm, targetRole: e.target.value })}
                  >
                    <option value="ALL">All Campus Roles</option>
                    <option value="PARENT">Parents</option>
                    <option value="STUDENT">Students</option>
                    <option value="TEACHER">Teachers</option>
                    <option value="ACCOUNTANT">Accountants</option>
                  </select>
                </div>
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
            <h3 style={{ marginTop: 0 }}>{t(lang, "alertPrefs")}</h3>
            <p style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 0 }}>
              Choose which real-time alert categories appear highlighted in your campus inbox.
            </p>
            <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))", gap: 10 }}>
              {(
                [
                  { key: "announcements", label: "Announcements & Circulars" },
                  { key: "feeAlerts", label: "Fee & Receipt Alerts" },
                  { key: "attendanceAlerts", label: "Attendance Alerts" },
                  { key: "verificationAlerts", label: "Campus & Role Approvals" },
                ] as const
              ).map((item) => (
                <label
                  key={item.key}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: 8,
                    padding: 10,
                    borderRadius: 10,
                    background: "var(--surface-alt)",
                    cursor: onUpdateNotificationPrefs ? "pointer" : "default",
                    fontSize: 13,
                  }}
                >
                  <input
                    type="checkbox"
                    checked={prefs[item.key]}
                    disabled={notifBusy || !onUpdateNotificationPrefs}
                    onChange={() => togglePref(item.key)}
                  />
                  <span>{item.label}</span>
                </label>
              ))}
            </div>
          </div>
        </div>

        <div className="card">
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10, marginBottom: 12 }}>
            <div>
              <h3 style={{ margin: 0 }}>Campus Notifications</h3>
              <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                {unreadCount} {t(lang, "unreadAlerts")} • Showing {filteredNotifs.length} of {notifications.length}
              </div>
            </div>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
              <button
                type="button"
                className={`btn btn-sm ${notifUnreadOnly ? "btn-primary" : ""}`}
                onClick={() => setNotifUnreadOnly((v) => !v)}
              >
                {notifUnreadOnly ? "Showing Unread" : "Unread Only"}
              </button>
              {unreadCount > 0 && onMarkAllNotificationsRead && (
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  disabled={notifBusy}
                  onClick={async () => {
                    setNotifBusy(true);
                    try {
                      await onMarkAllNotificationsRead();
                    } finally {
                      setNotifBusy(false);
                    }
                  }}
                >
                  <CheckCheck size={14} /> {t(lang, "markAllRead")}
                </button>
              )}
            </div>
          </div>

          <div style={{ display: "flex", gap: 6, flexWrap: "wrap", marginBottom: 14 }}>
            {(["ALL", "ANNOUNCEMENT", "FEE_ALERT", "ATTENDANCE", "VERIFICATION"] as const).map((cat) => (
              <button
                key={cat}
                type="button"
                className={`btn btn-sm ${notifCategoryFilter === cat ? "btn-primary" : ""}`}
                onClick={() => setNotifCategoryFilter(cat)}
              >
                {cat}
              </button>
            ))}
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
            {filteredNotifs.length === 0 ? (
              <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
                No notifications match the selected filter.
              </p>
            ) : (
              filteredNotifs.map((n) => {
                const read = isReadByMe(n);
                const targetRoute = resolveDeepLinkRoute(n.deepLinkSection);
                return (
                  <div
                    key={n.id}
                    style={{
                      padding: 12,
                      borderRadius: 10,
                      background: read ? "var(--surface-alt)" : "var(--surface)",
                      border: read ? "1px solid var(--border)" : "1px solid var(--primary)",
                    }}
                  >
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 10, flexWrap: "wrap" }}>
                      <div>
                        <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
                          <strong>{n.title}</strong>
                          <span className="badge badge-primary">{n.category}</span>
                          {!read && currentUid && <span className="badge badge-warn">UNREAD</span>}
                        </div>
                        <p style={{ margin: "6px 0", fontSize: 13 }}>{n.message}</p>
                        <div style={{ fontSize: 11, color: "var(--text-muted)" }}>
                          By {n.senderName} • Target: {n.targetRole}
                        </div>
                      </div>
                      <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                        {targetRoute && (
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={async () => {
                              if (!read && onMarkNotificationRead) {
                                await onMarkNotificationRead(n.id).catch(() => {});
                              }
                              navigate(targetRoute);
                            }}
                          >
                            <ExternalLink size={13} /> Open Module
                          </button>
                        )}
                        {!read && currentUid && onMarkNotificationRead && (
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => onMarkNotificationRead(n.id)}
                          >
                            <Check size={13} /> Mark Read
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })
            )}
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
          <h2 style={{ marginTop: 0 }}>
            {school.schoolName} <span className="badge">{school.institutionType || "SCHOOL"}</span>
          </h2>
          <p style={{ color: "var(--text-muted)" }}>
            Code: <strong>{school.institutionCode || school.joinCode}</strong> • Join Code: <strong>{school.joinCode}</strong> • Affiliation: {school.affiliationBoard} • Reg No:{" "}
            {school.registrationNumber}
            <br />
            Admin: {school.authorizedAdminName || school.principalName} • Recognition: {school.recognitionDetails || "—"}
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

  const isStudentPortal = activeRole === "STUDENT";
  const isParentPortal = activeRole === "PARENT";
  const isStudentOrParent = isStudentPortal || isParentPortal;
  const isTeacherPortal = activeRole === "TEACHER";
  const primaryStudent = students[0] || null;
  const studentAttendanceTotal = attendance.length;
  const studentAttendancePresent = attendance.filter((a) => a.status === "PRESENT" || a.status === "LATE").length;
  const studentTotalPaid = fees.reduce((sum, f) => sum + effectivePaidAmountInr(f), 0);

  if (isStudentOrParent) {
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 12 }}>
          <div>
            <h2 style={{ margin: 0 }}>{school.schoolName}</h2>
            <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
              {isStudentPortal
                ? lang === "hi"
                  ? "मेरा छात्र पोर्टल और डिजिटल आईडी कार्ड"
                  : "Student Self-Service Portal & Digital ID"
                : lang === "hi"
                ? "अभिभावक पोर्टल — उपस्थिति, फीस और रसीदें"
                : "Parent Family Portal — Children Attendance, Fees & Receipts"}{" "}
              • {school.academicYear}
            </div>
          </div>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => navigate(`/dashboard/students/${primaryStudent?.id || "me"}`)}
            >
              <QrCode size={15} /> {isStudentPortal ? t(lang, "myIdCard") : "Child Digital ID"}
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/fees")}>
              Fees & Receipts
            </button>
          </div>
        </div>

        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">{isStudentPortal ? "My Profile" : "Linked Children"}</span>
            <span className="kpi-value">{students.length}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Attendance Recorded</span>
            <span className="kpi-value">
              {studentAttendancePresent} / {studentAttendanceTotal}
            </span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Fees Paid</span>
            <span className="kpi-value">₹{studentTotalPaid.toLocaleString("en-IN")}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Pending Fees</span>
            <span className="kpi-value">₹{kpis.pendingFeesInr.toLocaleString("en-IN")}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Issued Receipts</span>
            <span className="kpi-value">{feePayments.length}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Campus Alerts</span>
            <span className="kpi-value">{notifications.length}</span>
          </div>
        </div>

        <div className="grid-2">
          <div className="card">
            <h3 style={{ marginTop: 0 }}>{t(lang, "digitalIdCard")}</h3>
            {primaryStudent ? (
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 14, flexWrap: "wrap" }}>
                <div style={{ display: "flex", flexDirection: "column", gap: 6, flex: 1 }}>
                  <div style={{ fontSize: 16, fontWeight: 700 }}>{primaryStudent.fullName}</div>
                  <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
                    Class {primaryStudent.className}-{primaryStudent.section} • Roll #{primaryStudent.rollNumber}
                  </div>
                  <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
                    Admission No: <strong>{primaryStudent.admissionNo}</strong>
                    {primaryStudent.generatedId ? ` • ID: ${primaryStudent.generatedId}` : ""}
                  </div>
                  <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 6 }}>
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      onClick={() => navigate(`/dashboard/students/${primaryStudent.id}`)}
                    >
                      Open Full Digital ID
                    </button>
                  </div>
                </div>
                <QrCodeSvgCard
                  sizePx={116}
                  label={`ID-${school.joinCode}-${primaryStudent.admissionNo}`}
                  payload={buildStudentQrPayload({
                    schoolId: school.id,
                    schoolCode: school.joinCode,
                    studentId: primaryStudent.id,
                    admissionNo: primaryStudent.admissionNo,
                    academicYear: primaryStudent.academicYear || school.academicYear,
                    cardSerial: `ID-${school.joinCode}-${primaryStudent.admissionNo}`,
                  })}
                />
              </div>
            ) : (
              <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
                {isStudentPortal
                  ? "Your account has been activated. Ask your School Admin to ensure your Admission Number matches your join credential so your Digital ID Card links automatically."
                  : "No linked student records yet. Ask your School Admin to verify your Parent-Student link."}
              </p>
            )}
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Quick Modules</h3>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              <button
                type="button"
                className="btn"
                onClick={() => navigate(`/dashboard/students/${primaryStudent?.id || "me"}`)}
              >
                {t(lang, "myIdCard")}
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/attendance")}>
                Attendance
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/fees")}>
                Fees & Receipts
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/homework")}>
                {t(lang, "homework")}
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/examinations")}>
                {t(lang, "examinations")}
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/timetable")}>
                {t(lang, "timetable")}
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/calendar")}>
                {t(lang, "calendar")}
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/messages")}>
                {t(lang, "messages")}
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/notifications")}>
                Notifications
              </button>
              <button type="button" className="btn" onClick={() => navigate("/dashboard/support")}>
                Support
              </button>
            </div>
          </div>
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
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => navigate(isTeacherPortal ? "/dashboard/attendance" : "/dashboard/students")}
          >
            {isTeacherPortal ? "Mark Class Attendance" : "Manage Students"}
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
        {canManageFees && (
          <>
            <div className="kpi-card">
              <span className="kpi-label">Fees Collected</span>
              <span className="kpi-value">₹{kpis.feesCollectedInr.toLocaleString("en-IN")}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Pending Fees</span>
              <span className="kpi-value">₹{kpis.pendingFeesInr.toLocaleString("en-IN")}</span>
            </div>
          </>
        )}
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
            {canManageFees && (
              <button type="button" className="btn" onClick={() => navigate("/dashboard/staff")}>
                Staff
              </button>
            )}
            <button type="button" className="btn" onClick={() => navigate("/dashboard/academics")}>
              Classes & Academics
            </button>
            {isLeadership && (
              <button type="button" className="btn" onClick={() => navigate("/dashboard/parent-linking")}>
                Parent Linking
              </button>
            )}
            <button type="button" className="btn" onClick={() => navigate("/dashboard/attendance")}>
              Attendance
            </button>
            {canManageFees && (
              <button type="button" className="btn" onClick={() => navigate("/dashboard/fees")}>
                Fees
              </button>
            )}
            <button type="button" className="btn" onClick={() => navigate("/dashboard/homework")}>
              {t(lang, "homework")}
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/examinations")}>
              {t(lang, "examinations")}
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/timetable")}>
              {t(lang, "timetable")}
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/calendar")}>
              {t(lang, "calendar")}
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/messages")}>
              {t(lang, "messages")}
            </button>
            <button type="button" className="btn" onClick={() => navigate("/dashboard/notifications")}>
              Notifications
            </button>
          </div>
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Campus Verification</h3>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <CheckCircle2 size={18} color="var(--teal)" />
            <span>
              {school.institutionType || "SCHOOL"} ({school.institutionCode || school.joinCode}) • Verification: <strong>{school.verificationStatus}</strong> • Join Code: <strong>{school.joinCode}</strong>
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};
