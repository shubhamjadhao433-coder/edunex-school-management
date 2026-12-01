import React, { useMemo, useState } from "react";
import { Archive, ArrowLeft, ArrowRightLeft, FilePlus2, Printer, RotateCcw, ShieldAlert } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import { QrCodeSvgCard } from "../components/QrCodeCard";
import { buildStudentQrPayload } from "../lib/qrMatrix";
import {
  effectivePaidAmountInr,
  netPayableInr,
  pendingAmountInr,
  Phase3Permissions,
  Phase4Validator,
  type AttendanceRecord,
  type ClassSection,
  type FeeRecord,
  type ParentStudentLink,
  type PersonDocument,
  type School,
  type SchoolClass,
  type Student,
  type StudentMedicalNote,
  type StudentPromotionRecord,
  type StudentTransferRecord,
  type UserRole,
} from "../types/edunex";

type ProfileTab =
  | "OVERVIEW"
  | "PERSONAL"
  | "PARENTS"
  | "ACADEMIC"
  | "ATTENDANCE"
  | "FEES"
  | "EXAMS"
  | "DOCUMENTS"
  | "ACTIVITY";

const TABS: { id: ProfileTab; labelEn: string; labelHi: string }[] = [
  { id: "OVERVIEW", labelEn: "Overview", labelHi: "सारांश" },
  { id: "PERSONAL", labelEn: "Personal Info", labelHi: "व्यक्तिगत" },
  { id: "PARENTS", labelEn: "Parents", labelHi: "अभिभावक" },
  { id: "ACADEMIC", labelEn: "Academic", labelHi: "अकादमिक" },
  { id: "ATTENDANCE", labelEn: "Attendance", labelHi: "उपस्थिति" },
  { id: "FEES", labelEn: "Fees", labelHi: "फीस" },
  { id: "EXAMS", labelEn: "Exams", labelHi: "परीक्षा" },
  { id: "DOCUMENTS", labelEn: "Documents", labelHi: "दस्तावेज़" },
  { id: "ACTIVITY", labelEn: "Activity", labelHi: "गतिविधि" },
];

interface StudentProfilePageProps {
  lang: AppLang;
  navigate: (to: string) => void;
  studentId: string;
  school: School | null;
  activeRole: UserRole;
  students: Student[];
  classes: SchoolClass[];
  sections: ClassSection[];
  parentLinks: ParentStudentLink[];
  medicalNotes: StudentMedicalNote[];
  documents: PersonDocument[];
  attendance: AttendanceRecord[];
  fees: FeeRecord[];
  transfers: StudentTransferRecord[];
  promotions: StudentPromotionRecord[];
  onSaveMedicalNote: (
    student: Student,
    note: { allergies: string; conditions: string; emergencyInstructions: string; doctorContact: string }
  ) => Promise<void>;
  onUploadDocument: (input: {
    isStudentDocument: boolean;
    ownerEntityId: string;
    ownerName: string;
    category: string;
    fileName: string;
    restrictedAccess: boolean;
    extraAccessibleUids?: string[];
  }) => Promise<void>;
  onTransferStudent: (
    student: Student,
    input: {
      newClassId: string;
      newClassName: string;
      newSectionId: string;
      newSectionName: string;
      newRollNumber: number;
      transferType: string;
      reason: string;
      markTransferredOut: boolean;
    }
  ) => Promise<void>;
  onArchiveStudent: (student: Student, archive: boolean) => Promise<void>;
}

export const StudentProfilePage: React.FC<StudentProfilePageProps> = ({
  lang,
  navigate,
  studentId,
  school,
  activeRole,
  students,
  classes,
  sections,
  parentLinks,
  medicalNotes,
  documents,
  attendance,
  fees,
  transfers,
  promotions,
  onSaveMedicalNote,
  onUploadDocument,
  onTransferStudent,
  onArchiveStudent,
}) => {
  const student =
    (studentId === "me" ? students[0] : students.find((s) => s.id === studentId)) || null;
  const [tab, setTab] = useState<ProfileTab>("OVERVIEW");
  const [transferOpen, setTransferOpen] = useState(false);
  const [medicalSavedMsg, setMedicalSavedMsg] = useState<string | null>(null);
  const [docForm, setDocForm] = useState({ category: "Transfer Certificate", fileName: "", restrictedAccess: false });

  const canViewMedical = Phase3Permissions.canViewMedicalNotes(activeRole);
  const canEditMedical = Phase3Permissions.canEditMedicalNotes(activeRole);
  const canManage = Phase3Permissions.canManageStudents(activeRole);
  const canRestrictedDocs = Phase3Permissions.canAccessRestrictedDocuments(activeRole);

  const studentMed = useMemo(
    () => medicalNotes.find((m) => m.studentId === studentId) || null,
    [medicalNotes, studentId]
  );

  const [medForm, setMedForm] = useState(() => ({
    allergies: studentMed?.allergies || "",
    conditions: studentMed?.conditions || "",
    emergencyInstructions: studentMed?.emergencyInstructions || "",
    doctorContact: studentMed?.doctorContact || student?.emergencyContact || "",
  }));

  const [transferForm, setTransferForm] = useState({
    newClassName: classes[0]?.name || student?.className || "Class 8",
    newSectionName: sections[0]?.name || student?.section || "A",
    newRollNumber: String(student?.rollNumber || 1),
    transferType: "CLASS_SECTION_CHANGE",
    reason: "",
    markTransferredOut: false,
  });

  if (!student) {
    return (
      <div className="card">
        <button type="button" className="btn btn-sm" onClick={() => navigate("/dashboard/students")}>
          <ArrowLeft size={14} /> Back to Students
        </button>
        <h3 style={{ marginBottom: 4 }}>Student record not found or access restricted</h3>
        <p style={{ color: "var(--text-muted)", margin: 0 }}>
          Ensure you have selected the right campus and have permission to inspect this student profile.
        </p>
      </div>
    );
  }

  const stuAttendance = attendance.filter((a) => a.studentId === student.id);
  const presentCount = stuAttendance.filter((a) => a.status === "PRESENT" || a.status === "LATE").length;
  const stuFees = fees.filter((f) => f.studentId === student.id);
  const stuLinks = parentLinks.filter((l) => l.studentId === student.id);
  const stuDocs = documents.filter(
    (d) => d.ownerEntityId === student.id && (!d.restrictedAccess || canRestrictedDocs)
  );
  const stuTransfers = transfers.filter((tr) => tr.studentId === student.id);
  const stuPromotions = promotions.filter((pr) => pr.studentId === student.id);

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      <div className="card no-print" style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: 10 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <button
            type="button"
            className="btn btn-sm"
            onClick={() => navigate(activeRole === "STUDENT" ? "/dashboard" : "/dashboard/students")}
          >
            <ArrowLeft size={14} /> {activeRole === "STUDENT" ? t(lang, "dashboard") : t(lang, "students")}
          </button>
          <div>
            <h2 style={{ margin: 0 }}>{student.fullName}</h2>
            <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
              {student.admissionNo} • {student.className} - {student.section} (Roll #{student.rollNumber}) •{" "}
              {student.academicYear}
            </div>
          </div>
        </div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          <button type="button" className="btn btn-sm" onClick={() => window.print()}>
            <Printer size={14} /> {t(lang, "printCard")}
          </button>
          {canManage && (
            <>
              <button type="button" className="btn btn-sm" onClick={() => setTransferOpen(true)}>
                <ArrowRightLeft size={14} /> Transfer
              </button>
              <button
                type="button"
                className="btn btn-sm"
                onClick={() => onArchiveStudent(student, !student.archived)}
              >
                {student.archived ? <RotateCcw size={14} /> : <Archive size={14} />}
                <span>{student.archived ? t(lang, "restore") : t(lang, "archive")}</span>
              </button>
            </>
          )}
        </div>
      </div>

      {/* Printable Student ID Card Summary + Digital QR Pass */}
      <div className="card" style={{ borderLeft: "4px solid var(--primary)" }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 14 }}>
          <div style={{ flex: 1, minWidth: 240 }}>
            <div style={{ fontSize: 11, fontWeight: 700, color: "var(--text-muted)" }}>
              {school?.schoolName || "EDUNEXONE CAMPUS"} • STUDENT ID CARD
            </div>
            <div style={{ fontSize: 18, fontWeight: 800, marginTop: 2 }}>{student.fullName}</div>
            <div style={{ fontSize: 13 }}>
              Admission No: <strong>{student.admissionNo}</strong> • Class:{" "}
              <strong>
                {student.className}-{student.section}
              </strong>{" "}
              • Roll #{student.rollNumber}
            </div>
            <div style={{ fontSize: 12, color: "var(--text-muted)", marginBottom: 8 }}>
              Guardian: {student.parentName} ({student.parentPhone}) • Blood Group: {student.bloodGroup || "N/A"}
            </div>
            <span className={`badge ${student.archived ? "badge-warn" : "badge-success"}`}>
              {student.archived ? "ARCHIVED" : student.status}
            </span>
          </div>
          {school && (
            <QrCodeSvgCard
              sizePx={116}
              label={`ID • ${student.admissionNo}`}
              payload={buildStudentQrPayload({
                schoolId: school.id,
                schoolCode: school.joinCode,
                studentId: student.id,
                admissionNo: student.admissionNo,
                academicYear: student.academicYear || school.academicYear,
                cardSerial: `ID-${school.joinCode}-${student.admissionNo}`,
              })}
            />
          )}
        </div>
      </div>

      <div className="tabs no-print" role="tablist" aria-label="Student Profile Tabs">
        {TABS.map((tb) => (
          <button
            key={tb.id}
            type="button"
            role="tab"
            aria-selected={tab === tb.id}
            className={`tab-btn ${tab === tb.id ? "active" : ""}`}
            onClick={() => setTab(tb.id)}
          >
            {lang === "hi" ? tb.labelHi : tb.labelEn}
          </button>
        ))}
      </div>

      {tab === "OVERVIEW" && (
        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">Attendance Present Days</span>
            <span className="kpi-value">
              {presentCount} / {stuAttendance.length}
            </span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Pending Fees</span>
            <span className="kpi-value">
              ₹{stuFees.reduce((a, f) => a + pendingAmountInr(f), 0).toLocaleString("en-IN")}
            </span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Linked Guardians</span>
            <span className="kpi-value">{stuLinks.length}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Documents</span>
            <span className="kpi-value">{stuDocs.length}</span>
          </div>
        </div>
      )}

      {tab === "PERSONAL" && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <div className="card grid-2">
            <div>
              <strong>Date of Birth:</strong> {student.dateOfBirth}
            </div>
            <div>
              <strong>Gender:</strong> {student.gender}
            </div>
            <div>
              <strong>Blood Group:</strong> {student.bloodGroup || "N/A"}
            </div>
            <div>
              <strong>Nationality:</strong> {student.nationality || "Indian"}
            </div>
            <div>
              <strong>Address:</strong> {student.address || "—"} ({student.pinCode})
            </div>
            <div>
              <strong>Emergency Contact:</strong> {student.emergencyContact || student.parentPhone}
            </div>
          </div>

          {canViewMedical && (
            <div className="card">
              <div style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 10 }}>
                <ShieldAlert size={18} color="var(--secondary)" />
                <h3 style={{ margin: 0 }}>Restricted Medical & Health Notes</h3>
              </div>
              {medicalSavedMsg && <div className="banner banner-info">{medicalSavedMsg}</div>}
              <form
                className="grid-2"
                onSubmit={async (e) => {
                  e.preventDefault();
                  await onSaveMedicalNote(student, medForm);
                  setMedicalSavedMsg("Restricted medical notes saved.");
                }}
              >
                <div className="field">
                  <label>Allergies</label>
                  <input
                    className="input"
                    disabled={!canEditMedical}
                    value={medForm.allergies}
                    onChange={(e) => setMedForm({ ...medForm, allergies: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Medical Conditions</label>
                  <input
                    className="input"
                    disabled={!canEditMedical}
                    value={medForm.conditions}
                    onChange={(e) => setMedForm({ ...medForm, conditions: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Emergency Instructions</label>
                  <input
                    className="input"
                    disabled={!canEditMedical}
                    value={medForm.emergencyInstructions}
                    onChange={(e) => setMedForm({ ...medForm, emergencyInstructions: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Doctor Contact</label>
                  <input
                    className="input"
                    disabled={!canEditMedical}
                    value={medForm.doctorContact}
                    onChange={(e) => setMedForm({ ...medForm, doctorContact: e.target.value })}
                  />
                </div>
                {canEditMedical && (
                  <div style={{ gridColumn: "1 / -1" }}>
                    <button type="submit" className="btn btn-primary btn-sm">
                      Save Medical Notes
                    </button>
                  </div>
                )}
              </form>
            </div>
          )}
        </div>
      )}

      {tab === "PARENTS" && (
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Parents & Verified Guardians</h3>
          <p style={{ fontSize: 14 }}>
            Father: <strong>{student.fatherName || student.parentName}</strong> • Mother:{" "}
            <strong>{student.motherName || "—"}</strong> • Phone: <strong>{student.parentPhone}</strong>
          </p>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Guardian Name</th>
                  <th>Phone</th>
                  <th>Relationship</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {stuLinks.map((lnk) => (
                  <tr key={lnk.id}>
                    <td>{lnk.parentName}</td>
                    <td>{lnk.parentPhone}</td>
                    <td>{lnk.relationship}</td>
                    <td>
                      <span className={`badge ${lnk.status === "VERIFIED" ? "badge-success" : "badge-warn"}`}>
                        {lnk.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === "ACADEMIC" && (
        <div className="card grid-2">
          <div>
            <strong>Admission Number:</strong> {student.admissionNo}
          </div>
          <div>
            <strong>Admission Date:</strong> {student.admissionDate}
          </div>
          <div>
            <strong>Academic Year:</strong> {student.academicYear}
          </div>
          <div>
            <strong>Class & Section:</strong> {student.className} - {student.section}
          </div>
          <div>
            <strong>Roll Number:</strong> {student.rollNumber}
          </div>
          <div>
            <strong>Previous School:</strong> {student.previousSchool || "—"}
          </div>
        </div>
      )}

      {tab === "ATTENDANCE" && (
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Attendance History</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Session</th>
                  <th>Status</th>
                  <th>Remarks</th>
                  <th>Marked By</th>
                </tr>
              </thead>
              <tbody>
                {stuAttendance.map((a) => (
                  <tr key={a.id}>
                    <td>{a.dateKey}</td>
                    <td>{a.session || "DAILY"}</td>
                    <td>
                      <span className="badge badge-primary">{a.status}</span>
                    </td>
                    <td>{a.remarks || "—"}</td>
                    <td>{a.markedByName}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === "FEES" && (
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Student Fee Ledger</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Invoice</th>
                  <th>Net / Paid / Pending</th>
                  <th>Due Date</th>
                  <th>Status</th>
                  <th>Receipt</th>
                </tr>
              </thead>
              <tbody>
                {stuFees.map((f) => {
                  const todayKey = new Date().toISOString().slice(0, 10);
                  const overdue = Phase4Validator.isInvoiceOverdue(f, todayKey);
                  return (
                    <tr key={f.id}>
                      <td>{f.title}</td>
                      <td>
                        <div>₹{netPayableInr(f).toLocaleString("en-IN")}</div>
                        <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                          Paid: ₹{effectivePaidAmountInr(f).toLocaleString("en-IN")} • Bal: ₹
                          {pendingAmountInr(f).toLocaleString("en-IN")}
                        </div>
                      </td>
                      <td>{f.dueDate}</td>
                      <td>
                        <span
                          className={`badge ${
                            f.status === "PAID" ? "badge-success" : overdue ? "badge-danger" : "badge-warn"
                          }`}
                        >
                          {overdue ? `${f.status} (OVERDUE)` : f.status}
                        </span>
                      </td>
                      <td>{f.receiptNumber || "—"}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === "EXAMS" && (
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Examinations & Academic Assessments</h3>
          <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
            Enrolled in <strong>{student.className}</strong> ({student.academicYear}). Examination & report-card
            schedules will populate here once examination cycles are published by the school.
          </p>
        </div>
      )}

      {tab === "DOCUMENTS" && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          {canManage && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Upload Student Document Metadata</h3>
              <form
                className="grid-3"
                onSubmit={async (e) => {
                  e.preventDefault();
                  await onUploadDocument({
                    isStudentDocument: true,
                    ownerEntityId: student.id,
                    ownerName: student.fullName,
                    category: docForm.category,
                    fileName: docForm.fileName,
                    restrictedAccess: docForm.restrictedAccess,
                    extraAccessibleUids: student.parentUids,
                  });
                  setDocForm({ ...docForm, fileName: "" });
                }}
              >
                <input
                  className="input"
                  placeholder="Category (e.g. Birth Certificate)"
                  value={docForm.category}
                  onChange={(e) => setDocForm({ ...docForm, category: e.target.value })}
                />
                <input
                  className="input"
                  required
                  placeholder="File name (e.g. birth_cert.pdf)"
                  value={docForm.fileName}
                  onChange={(e) => setDocForm({ ...docForm, fileName: e.target.value })}
                />
                <div style={{ display: "flex", gap: 10, alignItems: "center" }}>
                  <label style={{ fontSize: 12, display: "flex", alignItems: "center", gap: 6 }}>
                    <input
                      type="checkbox"
                      checked={docForm.restrictedAccess}
                      onChange={(e) => setDocForm({ ...docForm, restrictedAccess: e.target.checked })}
                    />
                    Restricted
                  </label>
                  <button type="submit" className="btn btn-primary btn-sm">
                    <FilePlus2 size={14} /> Add Document
                  </button>
                </div>
              </form>
            </div>
          )}

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Student Documents</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Category</th>
                    <th>File Name</th>
                    <th>Access</th>
                    <th>Uploaded By</th>
                  </tr>
                </thead>
                <tbody>
                  {stuDocs.map((d) => (
                    <tr key={d.id}>
                      <td>{d.category}</td>
                      <td>{d.fileName}</td>
                      <td>
                        <span className={`badge ${d.restrictedAccess ? "badge-danger" : "badge-success"}`}>
                          {d.restrictedAccess ? "RESTRICTED" : "STANDARD"}
                        </span>
                      </td>
                      <td>{d.uploadedByName}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {tab === "ACTIVITY" && (
        <div className="grid-2">
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Transfer History</h3>
            {stuTransfers.length === 0 ? (
              <p style={{ color: "var(--text-muted)" }}>No transfers recorded.</p>
            ) : (
              stuTransfers.map((tr) => (
                <div key={tr.id} style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <strong>
                    {tr.previousClass}-{tr.previousSection} → {tr.newClass}-{tr.newSection}
                  </strong>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {tr.transferType} • {tr.transferDate} • {tr.reason}
                  </div>
                </div>
              ))
            )}
          </div>
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Promotion History</h3>
            {stuPromotions.length === 0 ? (
              <p style={{ color: "var(--text-muted)" }}>No promotions recorded.</p>
            ) : (
              stuPromotions.map((pr) => (
                <div key={pr.id} style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <strong>
                    {pr.fromAcademicYearName} → {pr.toAcademicYearName}
                  </strong>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {pr.fromClass}-{pr.fromSection} → {pr.toClass}-{pr.toSection} ({pr.promotionDate})
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {transferOpen && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>Transfer Student: {student.fullName}</h3>
            <form
              className="grid-2"
              onSubmit={async (e) => {
                e.preventDefault();
                const cls = classes.find((c) => c.name === transferForm.newClassName);
                const sec = sections.find(
                  (s) => s.className === transferForm.newClassName && s.name === transferForm.newSectionName
                );
                await onTransferStudent(student, {
                  newClassId: cls?.id || student.classId,
                  newClassName: transferForm.newClassName,
                  newSectionId: sec?.id || student.sectionId,
                  newSectionName: transferForm.newSectionName,
                  newRollNumber: Number(transferForm.newRollNumber) || student.rollNumber,
                  transferType: transferForm.transferType,
                  reason: transferForm.reason,
                  markTransferredOut: transferForm.markTransferredOut,
                });
                setTransferOpen(false);
              }}
            >
              <div className="field">
                <label>New Class</label>
                <input
                  className="input"
                  required
                  value={transferForm.newClassName}
                  onChange={(e) => setTransferForm({ ...transferForm, newClassName: e.target.value })}
                />
              </div>
              <div className="field">
                <label>New Section</label>
                <input
                  className="input"
                  required
                  value={transferForm.newSectionName}
                  onChange={(e) => setTransferForm({ ...transferForm, newSectionName: e.target.value })}
                />
              </div>
              <div className="field">
                <label>New Roll No</label>
                <input
                  type="number"
                  className="input"
                  value={transferForm.newRollNumber}
                  onChange={(e) => setTransferForm({ ...transferForm, newRollNumber: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Transfer Type</label>
                <select
                  className="select"
                  value={transferForm.transferType}
                  onChange={(e) => setTransferForm({ ...transferForm, transferType: e.target.value })}
                >
                  <option value="CLASS_SECTION_CHANGE">Class / Section Change</option>
                  <option value="CAMPUS_TRANSFER_OUT">Campus Transfer Certificate (TC Out)</option>
                </select>
              </div>
              <div className="field" style={{ gridColumn: "1 / -1" }}>
                <label>Reason *</label>
                <input
                  className="input"
                  required
                  value={transferForm.reason}
                  onChange={(e) => setTransferForm({ ...transferForm, reason: e.target.value })}
                />
              </div>
              <label style={{ gridColumn: "1 / -1", display: "flex", alignItems: "center", gap: 8, fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={transferForm.markTransferredOut}
                  onChange={(e) => setTransferForm({ ...transferForm, markTransferredOut: e.target.checked })}
                />
                Mark student as Transferred Out / Archived
              </label>
              <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8 }}>
                <button type="submit" className="btn btn-primary">
                  Confirm Transfer
                </button>
                <button type="button" className="btn" onClick={() => setTransferOpen(false)}>
                  {t(lang, "cancel")}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
