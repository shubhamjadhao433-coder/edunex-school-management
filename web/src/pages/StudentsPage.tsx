import React, { useMemo, useState } from "react";
import { Download, KeyRound, Link2, Lock, Plus, ShieldAlert, Unlock, UserCheck, Users } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import {
  buildStudentsCsv,
  Phase3Permissions,
  Phase4bHelpers,
  type AcademicYear,
  type AccountInviteRecord,
  type ClassSection,
  type ParentLinkStatus,
  type ParentStudentLink,
  type School,
  type SchoolClass,
  type Student,
  type Teacher,
  type UserRole,
} from "../types/edunex";

interface StudentsPageProps {
  mode: "STUDENTS" | "PARENT_LINKING";
  lang: AppLang;
  navigate: (to: string) => void;
  school: School | null;
  activeRole: UserRole;
  students: Student[];
  classes: SchoolClass[];
  sections: ClassSection[];
  academicYears: AcademicYear[];
  parentLinks: ParentStudentLink[];
  searchQuery: string;
  onSaveStudent: (
    editing: Student | null,
    input: {
      admissionNo: string;
      fullName: string;
      dateOfBirth: string;
      gender: string;
      bloodGroup?: string;
      nationality: string;
      address: string;
      pinCode: string;
      admissionDate: string;
      academicYearId: string;
      academicYear: string;
      classId: string;
      className: string;
      sectionId: string;
      section: string;
      rollNumber: number;
      previousSchool?: string;
      previousClass?: string;
      fatherName: string;
      motherName: string;
      guardianName?: string;
      parentPhone: string;
      secondaryPhone?: string;
      parentEmail?: string;
      relationship: string;
      guardianAddress: string;
      emergencyContact: string;
      medicalAllergies?: string;
      medicalConditions?: string;
      medicalInstructions?: string;
      canWriteMedical: boolean;
    }
  ) => Promise<void>;
  onArchiveStudent: (student: Student, archive: boolean) => Promise<void>;
  onLinkParent: (
    student: Student,
    input: {
      parentFullName: string;
      parentPhone: string;
      parentEmail: string;
      parentUid?: string;
      relationship: string;
      isPrimaryGuardian: boolean;
      verifiedImmediately: boolean;
    }
  ) => Promise<void>;
  onUpdateLinkStatus: (link: ParentStudentLink, status: ParentLinkStatus) => Promise<void>;
  teachers?: Teacher[];
  accountInvites?: AccountInviteRecord[];
  onIssueInvite?: (student: Student) => Promise<{ generatedId: string; activationCode: string } | null>;
  onToggleActivation?: (student: Student, activate: boolean) => Promise<void>;
}

export const StudentsPage: React.FC<StudentsPageProps> = ({
  mode,
  lang,
  navigate,
  school,
  activeRole,
  students,
  classes,
  sections,
  academicYears,
  parentLinks,
  searchQuery,
  onSaveStudent,
  onArchiveStudent,
  onLinkParent,
  onUpdateLinkStatus,
  teachers = [],
  accountInvites = [],
  onIssueInvite,
  onToggleActivation,
}) => {
  const [classFilter, setClassFilter] = useState("ALL");
  const [statusFilter, setStatusFilter] = useState<"ACTIVE_ONLY" | "ARCHIVED" | "ALL">("ACTIVE_ONLY");
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Student | null>(null);
  const [formErr, setFormErr] = useState<string | null>(null);
  const [issuedCred, setIssuedCred] = useState<{ name: string; generatedId: string; activationCode: string } | null>(null);

  const today = new Date().toISOString().slice(0, 10);
  const [form, setForm] = useState({
    admissionNo: "",
    fullName: "",
    dateOfBirth: "2012-05-14",
    gender: "Female",
    bloodGroup: "O+",
    nationality: "Indian",
    address: "",
    pinCode: "",
    admissionDate: today,
    academicYear: school?.academicYear || "2026-27",
    className: classes[0]?.name || "Class 8",
    section: "A",
    rollNumber: "1",
    fatherName: "",
    motherName: "",
    parentPhone: "",
    parentEmail: "",
    relationship: "Parent",
    emergencyContact: "",
    medicalAllergies: "",
  });

  const [linkForm, setLinkForm] = useState({
    studentId: students[0]?.id || "",
    parentFullName: "",
    parentPhone: "",
    parentEmail: "",
    parentUid: "",
    relationship: "Father",
    isPrimaryGuardian: true,
    verifiedImmediately: true,
  });

  const canManage = Phase3Permissions.canManageStudents(activeRole);
  const canExport = Phase3Permissions.canExportAuthorizedRecords(activeRole);
  const canWriteMedical = Phase3Permissions.canEditMedicalNotes(activeRole);
  const isInstitutionApproved = !school || school.verificationStatus === "APPROVED";

  const filtered = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return students.filter((s) => {
      const matchQ =
        !q ||
        s.fullName.toLowerCase().includes(q) ||
        s.admissionNo.toLowerCase().includes(q) ||
        s.parentName.toLowerCase().includes(q);
      const matchCls = classFilter === "ALL" || s.className === classFilter;
      const matchStatus =
        statusFilter === "ALL" ? true : statusFilter === "ARCHIVED" ? s.archived : !s.archived && s.status === "ACTIVE";
      return matchQ && matchCls && matchStatus;
    });
  }, [students, searchQuery, classFilter, statusFilter]);

  const activeCount = students.filter((s) => !s.archived && s.status === "ACTIVE").length;
  const archivedCount = students.filter((s) => s.archived || s.status !== "ACTIVE").length;

  const openNew = () => {
    setEditing(null);
    setFormErr(null);
    setForm({
      admissionNo: `ADM-${Math.floor(1000 + Math.random() * 9000)}`,
      fullName: "",
      dateOfBirth: "2012-05-14",
      gender: "Female",
      bloodGroup: "O+",
      nationality: "Indian",
      address: "",
      pinCode: "440001",
      admissionDate: today,
      academicYear: academicYears.find((y) => y.isCurrent)?.name || school?.academicYear || "2026-27",
      className: classes[0]?.name || "Class 8",
      section: sections[0]?.name || "A",
      rollNumber: "1",
      fatherName: "",
      motherName: "",
      parentPhone: "",
      parentEmail: "",
      relationship: "Parent",
      emergencyContact: "",
      medicalAllergies: "",
    });
    setModalOpen(true);
  };

  const openEdit = (s: Student) => {
    setEditing(s);
    setFormErr(null);
    setForm({
      admissionNo: s.admissionNo,
      fullName: s.fullName,
      dateOfBirth: s.dateOfBirth,
      gender: s.gender,
      bloodGroup: s.bloodGroup || "",
      nationality: s.nationality || "Indian",
      address: s.address,
      pinCode: s.pinCode,
      admissionDate: s.admissionDate || today,
      academicYear: s.academicYear || "2026-27",
      className: s.className,
      section: s.section,
      rollNumber: String(s.rollNumber),
      fatherName: s.fatherName || s.parentName,
      motherName: s.motherName || "",
      parentPhone: s.parentPhone,
      parentEmail: s.parentEmail || "",
      relationship: s.relationship || "Parent",
      emergencyContact: s.emergencyContact || s.parentPhone,
      medicalAllergies: "",
    });
    setModalOpen(true);
  };

  const handleDownloadCsv = () => {
    const csv = buildStudentsCsv(filtered);
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `edunex_students_${today}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleDownloadGeneratedIdsCsv = () => {
    const csv = Phase4bHelpers.buildGeneratedIdsCsv(students, teachers, accountInvites);
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `edunex_generated_ids_${today}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  if (mode === "PARENT_LINKING") {
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <Link2 size={20} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{t(lang, "parentLinking")}</h2>
          </div>
          <button type="button" className="btn btn-sm" onClick={() => navigate("/dashboard/students")}>
            Back to Students
          </button>
        </div>

        {Phase3Permissions.canManageParentLinks(activeRole) && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Link Verified Guardian to Student</h3>
            <form
              className="grid-3"
              onSubmit={async (e) => {
                e.preventDefault();
                const stu = students.find((s) => s.id === (linkForm.studentId || students[0]?.id));
                if (!stu) return;
                await onLinkParent(stu, {
                  parentFullName: linkForm.parentFullName,
                  parentPhone: linkForm.parentPhone,
                  parentEmail: linkForm.parentEmail,
                  parentUid: linkForm.parentUid || undefined,
                  relationship: linkForm.relationship,
                  isPrimaryGuardian: linkForm.isPrimaryGuardian,
                  verifiedImmediately: linkForm.verifiedImmediately,
                });
                setLinkForm({ ...linkForm, parentFullName: "", parentPhone: "", parentEmail: "", parentUid: "" });
              }}
            >
              <select
                className="select"
                value={linkForm.studentId || students[0]?.id || ""}
                onChange={(e) => setLinkForm({ ...linkForm, studentId: e.target.value })}
              >
                {students.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.fullName} ({s.admissionNo})
                  </option>
                ))}
              </select>
              <input
                className="input"
                required
                placeholder="Parent Full Name"
                value={linkForm.parentFullName}
                onChange={(e) => setLinkForm({ ...linkForm, parentFullName: e.target.value })}
              />
              <input
                className="input"
                required
                placeholder="Parent Phone"
                value={linkForm.parentPhone}
                onChange={(e) => setLinkForm({ ...linkForm, parentPhone: e.target.value })}
              />
              <input
                className="input"
                placeholder="Parent Email"
                value={linkForm.parentEmail}
                onChange={(e) => setLinkForm({ ...linkForm, parentEmail: e.target.value })}
              />
              <input
                className="input"
                placeholder="Parent Firebase UID (optional)"
                value={linkForm.parentUid}
                onChange={(e) => setLinkForm({ ...linkForm, parentUid: e.target.value })}
              />
              <button type="submit" className="btn btn-primary">
                <UserCheck size={15} /> Link Guardian
              </button>
            </form>
          </div>
        )}

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Guardian Links</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Student</th>
                  <th>Guardian</th>
                  <th>Relationship</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {parentLinks.map((lnk) => (
                  <tr key={lnk.id}>
                    <td>
                      <strong>{lnk.studentName}</strong> ({lnk.admissionNo})
                    </td>
                    <td>
                      {lnk.parentName} • {lnk.parentPhone}
                    </td>
                    <td>{lnk.relationship}</td>
                    <td>
                      <span className={`badge ${lnk.status === "VERIFIED" ? "badge-success" : "badge-warn"}`}>
                        {lnk.status}
                      </span>
                    </td>
                    <td>
                      <div style={{ display: "flex", gap: 6 }}>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          onClick={() => onUpdateLinkStatus(lnk, "VERIFIED")}
                        >
                          Verify
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => onUpdateLinkStatus(lnk, "REVOKED")}
                        >
                          Revoke
                        </button>
                      </div>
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

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      {!isInstitutionApproved && school && (
        <div className="banner banner-error" role="status">
          <ShieldAlert size={16} />
          <span>
            Institution registration is <strong>{school.verificationStatus}</strong>. Super Admin approval is required before admitting students or issuing Generated IDs.
          </span>
        </div>
      )}

      {issuedCred && (
        <div className="banner banner-info" role="status">
          <span>
            One-time code issued for <strong>{issuedCred.name}</strong>: ID <code>{issuedCred.generatedId}</code> • Code{" "}
            <code>{issuedCred.activationCode}</code>
          </span>
          <button type="button" className="btn btn-sm" onClick={() => setIssuedCred(null)}>
            Dismiss
          </button>
        </div>
      )}

      <div className="kpi-grid">
        <div className="kpi-card">
          <span className="kpi-label">Total Students</span>
          <span className="kpi-value">{students.filter((s) => !s.archived).length}</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Active Students</span>
          <span className="kpi-value">{activeCount}</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Inactive / Archived</span>
          <span className="kpi-value">{archivedCount}</span>
        </div>
      </div>

      <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <Users size={20} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{t(lang, "students")}</h2>
          </div>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
            <select className="select" style={{ maxWidth: 160 }} value={classFilter} onChange={(e) => setClassFilter(e.target.value)}>
              <option value="ALL">All Classes</option>
              {Array.from(new Set(students.map((s) => s.className))).map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
            <select
              className="select"
              style={{ maxWidth: 160 }}
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value as "ACTIVE_ONLY" | "ARCHIVED" | "ALL")}
            >
              <option value="ACTIVE_ONLY">Active Only</option>
              <option value="ARCHIVED">Archived</option>
              <option value="ALL">All</option>
            </select>
            {canExport && (
              <>
                <button type="button" className="btn btn-sm" onClick={handleDownloadCsv}>
                  <Download size={14} /> {t(lang, "exportCsv")}
                </button>
                <button type="button" className="btn btn-sm" onClick={handleDownloadGeneratedIdsCsv}>
                  <Download size={14} /> Export IDs CSV
                </button>
              </>
            )}
            {canManage && (
              <button
                type="button"
                className="btn btn-primary btn-sm"
                disabled={!isInstitutionApproved}
                onClick={openNew}
              >
                <Plus size={14} /> Admit Student
              </button>
            )}
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Admission / Generated ID</th>
                <th>Name</th>
                <th>Class / Section</th>
                <th>Guardian</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((s) => (
                <tr key={s.id}>
                  <td>
                    <div>{s.admissionNo}</div>
                    {s.generatedId && (
                      <div style={{ fontSize: 11, color: "var(--primary)", fontWeight: 700 }}>{s.generatedId}</div>
                    )}
                  </td>
                  <td>
                    <button
                      type="button"
                      className="btn btn-sm"
                      style={{ border: "none", padding: 0, background: "transparent", color: "var(--primary)" }}
                      onClick={() => navigate(`/dashboard/students/${s.id}`)}
                    >
                      {s.fullName}
                    </button>
                  </td>
                  <td>
                    {s.className} - {s.section} (Roll #{s.rollNumber})
                  </td>
                  <td>
                    {s.parentName} • {s.parentPhone}
                  </td>
                  <td>
                    <div style={{ display: "flex", gap: 4, flexWrap: "wrap" }}>
                      <span className={`badge ${s.archived ? "badge-warn" : "badge-success"}`}>
                        {s.archived ? "ARCHIVED" : s.status}
                      </span>
                      {s.activationStatus && (
                        <span className={`badge ${s.activationStatus === "ACTIVE" ? "badge-success" : "badge-primary"}`}>
                          {s.activationStatus}
                        </span>
                      )}
                    </div>
                  </td>
                  <td>
                    <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                      <button type="button" className="btn btn-sm" onClick={() => navigate(`/dashboard/students/${s.id}`)}>
                        Profile
                      </button>
                      {canManage && (
                        <>
                          {onIssueInvite && (
                            <button
                              type="button"
                              className="btn btn-sm"
                              disabled={!isInstitutionApproved}
                              onClick={async () => {
                                const res = await onIssueInvite(s);
                                if (res) {
                                  setIssuedCred({
                                    name: s.fullName,
                                    generatedId: res.generatedId,
                                    activationCode: res.activationCode,
                                  });
                                }
                              }}
                            >
                              <KeyRound size={13} /> {s.generatedId ? "Reissue Code" : "Issue ID"}
                            </button>
                          )}
                          {onToggleActivation && s.generatedId && (
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() => onToggleActivation(s, s.activationStatus === "DEACTIVATED")}
                            >
                              {s.activationStatus === "DEACTIVATED" ? <Unlock size={13} /> : <Lock size={13} />}
                              <span>{s.activationStatus === "DEACTIVATED" ? "Activate" : "Deactivate"}</span>
                            </button>
                          )}
                          <button type="button" className="btn btn-sm" onClick={() => openEdit(s)}>
                            Edit
                          </button>
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => onArchiveStudent(s, !s.archived)}
                          >
                            {s.archived ? t(lang, "restore") : t(lang, "archive")}
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {modalOpen && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>{editing ? "Edit Student" : "New Student Admission"}</h3>
            {formErr && <div className="banner banner-error">{formErr}</div>}
            <form
              className="grid-2"
              style={{ marginTop: 10 }}
              onSubmit={async (e) => {
                e.preventDefault();
                setFormErr(null);
                try {
                  const clsObj = classes.find((c) => c.name === form.className);
                  const secObj = sections.find((sec) => sec.className === form.className && sec.name === form.section);
                  const ayObj = academicYears.find((y) => y.name === form.academicYear);
                  await onSaveStudent(editing, {
                    admissionNo: form.admissionNo,
                    fullName: form.fullName,
                    dateOfBirth: form.dateOfBirth,
                    gender: form.gender,
                    bloodGroup: form.bloodGroup,
                    nationality: form.nationality,
                    address: form.address,
                    pinCode: form.pinCode,
                    admissionDate: form.admissionDate,
                    academicYearId: ayObj?.id || "ay_2026_27",
                    academicYear: form.academicYear,
                    classId: clsObj?.id || "",
                    className: form.className,
                    sectionId: secObj?.id || "",
                    section: form.section,
                    rollNumber: Number(form.rollNumber) || 1,
                    fatherName: form.fatherName,
                    motherName: form.motherName,
                    parentPhone: form.parentPhone,
                    parentEmail: form.parentEmail,
                    relationship: form.relationship,
                    guardianAddress: form.address,
                    emergencyContact: form.emergencyContact || form.parentPhone,
                    medicalAllergies: form.medicalAllergies,
                    canWriteMedical,
                  });
                  setModalOpen(false);
                } catch (err) {
                  setFormErr((err as Error).message);
                }
              }}
            >
              <div className="field">
                <label>Admission Number *</label>
                <input className="input" required value={form.admissionNo} onChange={(e) => setForm({ ...form, admissionNo: e.target.value })} />
              </div>
              <div className="field">
                <label>Student Full Name *</label>
                <input className="input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
              </div>
              <div className="field">
                <label>Class *</label>
                <input className="input" required value={form.className} onChange={(e) => setForm({ ...form, className: e.target.value })} />
              </div>
              <div className="field">
                <label>Section *</label>
                <input className="input" required value={form.section} onChange={(e) => setForm({ ...form, section: e.target.value })} />
              </div>
              <div className="field">
                <label>Roll Number *</label>
                <input type="number" className="input" required value={form.rollNumber} onChange={(e) => setForm({ ...form, rollNumber: e.target.value })} />
              </div>
              <div className="field">
                <label>Academic Year</label>
                <input className="input" value={form.academicYear} onChange={(e) => setForm({ ...form, academicYear: e.target.value })} />
              </div>
              <div className="field">
                <label>Father / Primary Guardian *</label>
                <input className="input" required value={form.fatherName} onChange={(e) => setForm({ ...form, fatherName: e.target.value })} />
              </div>
              <div className="field">
                <label>Mother Name</label>
                <input className="input" value={form.motherName} onChange={(e) => setForm({ ...form, motherName: e.target.value })} />
              </div>
              <div className="field">
                <label>Parent Phone *</label>
                <input className="input" required value={form.parentPhone} onChange={(e) => setForm({ ...form, parentPhone: e.target.value })} />
              </div>
              <div className="field">
                <label>PIN Code</label>
                <input className="input" value={form.pinCode} onChange={(e) => setForm({ ...form, pinCode: e.target.value })} />
              </div>
              <div className="field" style={{ gridColumn: "1 / -1" }}>
                <label>Address</label>
                <input className="input" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
              </div>
              {canWriteMedical && (
                <div className="field" style={{ gridColumn: "1 / -1" }}>
                  <label>Restricted Medical Allergies / Notes</label>
                  <input
                    className="input"
                    value={form.medicalAllergies}
                    onChange={(e) => setForm({ ...form, medicalAllergies: e.target.value })}
                  />
                </div>
              )}
              <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8 }}>
                <button type="submit" className="btn btn-primary">
                  {t(lang, "save")}
                </button>
                <button type="button" className="btn" onClick={() => setModalOpen(false)}>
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
