import React, { useMemo, useState } from "react";
import { Archive, BookOpenCheck, Download, KeyRound, Lock, Plus, Printer, RotateCcw, ShieldAlert, Unlock, UserCheck, Users } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import {
  Phase3Permissions,
  Phase4bHelpers,
  STAFF_CATEGORIES,
  type AccountInviteRecord,
  type School,
  type SchoolClass,
  type StaffCategory,
  type StaffMember,
  type Student,
  type SubjectItem,
  type Teacher,
  type UserRole,
} from "../types/edunex";

interface TeachersStaffPageProps {
  mode: "TEACHERS" | "STAFF";
  lang: AppLang;
  school: School | null;
  activeRole: UserRole;
  teachers: Teacher[];
  staff: StaffMember[];
  classes: SchoolClass[];
  subjects: SubjectItem[];
  searchQuery: string;
  onSaveTeacher: (
    editing: Teacher | null,
    input: {
      employeeCode: string;
      fullName: string;
      dateOfBirth: string;
      gender: string;
      phone: string;
      email: string;
      address: string;
      qualification: string;
      specialization: string;
      experienceYears: number;
      joiningDate: string;
      department: string;
      designation: string;
      assignedSubjects: string;
      assignedClasses: string;
      monthlySalaryInr: number;
      status: string;
    }
  ) => Promise<void>;
  onArchiveTeacher: (teacher: Teacher, archive: boolean) => Promise<void>;
  onAssignTeacher: (
    teacher: Teacher,
    schoolClass: SchoolClass,
    sectionName: string,
    subjects: SubjectItem[],
    isClassTeacher: boolean
  ) => Promise<void>;
  onSaveStaff: (
    editing: StaffMember | null,
    input: {
      employeeCode: string;
      fullName: string;
      category: StaffCategory;
      department: string;
      designation: string;
      phone: string;
      email: string;
      address: string;
      joiningDate: string;
      monthlySalaryInr: number;
      status: string;
    }
  ) => Promise<void>;
  onArchiveStaff: (member: StaffMember, archive: boolean) => Promise<void>;
  students?: Student[];
  accountInvites?: AccountInviteRecord[];
  onIssueTeacherInvite?: (teacher: Teacher) => Promise<{ generatedId: string; activationCode: string } | null>;
  onToggleTeacherActivation?: (teacher: Teacher, activate: boolean) => Promise<void>;
}

export const TeachersStaffPage: React.FC<TeachersStaffPageProps> = ({
  mode,
  lang,
  school,
  activeRole,
  teachers,
  staff,
  classes,
  subjects,
  searchQuery,
  onSaveTeacher,
  onArchiveTeacher,
  onAssignTeacher,
  onSaveStaff,
  onArchiveStaff,
  students = [],
  accountInvites = [],
  onIssueTeacherInvite,
  onToggleTeacherActivation,
}) => {
  const today = new Date().toISOString().slice(0, 10);
  const canManageTeachers = Phase3Permissions.canManageTeachers(activeRole);
  const canManageStaff = Phase3Permissions.canManageStaff(activeRole);
  const canViewSalary = Phase3Permissions.canViewSensitiveSalaryData(activeRole);
  const isInstitutionApproved = !school || school.verificationStatus === "APPROVED";

  const [teacherModal, setTeacherModal] = useState(false);
  const [editingTeacher, setEditingTeacher] = useState<Teacher | null>(null);
  const [assignTeacher, setAssignTeacher] = useState<Teacher | null>(null);
  const [assignClassId, setAssignClassId] = useState(classes[0]?.id || "");
  const [assignSection, setAssignSection] = useState("A");
  const [assignSubIds, setAssignSubIds] = useState<string[]>([]);
  const [isClassTeacher, setIsClassTeacher] = useState(false);

  const [staffModal, setStaffModal] = useState(false);
  const [editingStaff, setEditingStaff] = useState<StaffMember | null>(null);
  const [catFilter, setCatFilter] = useState<StaffCategory | "ALL">("ALL");
  const [err, setErr] = useState<string | null>(null);
  const [issuedCred, setIssuedCred] = useState<{ name: string; generatedId: string; activationCode: string } | null>(null);

  const [tForm, setTForm] = useState({
    employeeCode: "",
    fullName: "",
    dateOfBirth: "1990-04-12",
    gender: "Female",
    phone: "",
    email: "",
    address: "",
    qualification: "M.Sc., B.Ed.",
    specialization: "Mathematics",
    experienceYears: "5",
    joiningDate: today,
    department: "Academics",
    designation: "PGT Teacher",
    assignedSubjects: "Mathematics",
    assignedClasses: "Unassigned",
    monthlySalaryInr: "35000",
  });

  const [sForm, setSForm] = useState({
    employeeCode: "",
    fullName: "",
    category: "ACCOUNTANT" as StaffCategory,
    department: "Administration",
    designation: "Accountant",
    phone: "",
    email: "",
    address: "",
    joiningDate: today,
    monthlySalaryInr: "25000",
  });

  const filteredTeachers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return teachers.filter(
      (tc) =>
        !q ||
        tc.fullName.toLowerCase().includes(q) ||
        tc.employeeCode.toLowerCase().includes(q) ||
        tc.assignedSubjects.toLowerCase().includes(q)
    );
  }, [teachers, searchQuery]);

  const filteredStaff = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return staff.filter((st) => {
      const matchQ =
        !q ||
        st.fullName.toLowerCase().includes(q) ||
        st.employeeCode.toLowerCase().includes(q) ||
        st.designation.toLowerCase().includes(q);
      const matchCat = catFilter === "ALL" || st.category === catFilter;
      return matchQ && matchCat;
    });
  }, [staff, searchQuery, catFilter]);

  if (mode === "STAFF" && !Phase3Permissions.canViewStaffDirectory(activeRole)) {
    return (
      <div className="banner banner-error">
        <span>Access restricted: Staff HR Directory is restricted to School Leadership and Accountants.</span>
      </div>
    );
  }

  if (mode === "STAFF") {
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        {!isInstitutionApproved && school && (
          <div className="banner banner-error" role="status">
            <ShieldAlert size={16} />
            <span>
              Institution registration is <strong>{school.verificationStatus}</strong>. Super Admin approval is required before adding staff records.
            </span>
          </div>
        )}
        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">Total Staff Members</span>
            <span className="kpi-value">{staff.filter((s) => !s.archived).length}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Staff Categories</span>
            <span className="kpi-value">{STAFF_CATEGORIES.length}</span>
          </div>
          {canViewSalary && (
            <div className="kpi-card">
              <span className="kpi-label">Monthly Non-Teaching Payroll</span>
              <span className="kpi-value">
                ₹
                {staff
                  .filter((s) => !s.archived)
                  .reduce((acc, s) => acc + (s.monthlySalaryInr || 0), 0)
                  .toLocaleString("en-IN")}
              </span>
            </div>
          )}
        </div>

        <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: 10 }}>
            <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
              <Users size={20} color="var(--primary)" />
              <h2 style={{ margin: 0 }}>{t(lang, "staff")} Directory</h2>
            </div>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              <select
                className="select"
                style={{ maxWidth: 200 }}
                value={catFilter}
                onChange={(e) => setCatFilter(e.target.value as StaffCategory | "ALL")}
              >
                <option value="ALL">All 7 Categories</option>
                {STAFF_CATEGORIES.map((c) => (
                  <option key={c.value} value={c.value}>
                    {lang === "hi" ? c.labelHi : c.labelEn}
                  </option>
                ))}
              </select>
              <button type="button" className="btn btn-sm" onClick={() => window.print()}>
                <Printer size={14} /> {t(lang, "printCard")}
              </button>
              {canManageStaff && (
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  disabled={!isInstitutionApproved}
                  onClick={() => {
                    setEditingStaff(null);
                    setErr(null);
                    setSForm({
                      employeeCode: `STF-${Math.floor(200 + Math.random() * 800)}`,
                      fullName: "",
                      category: "ACCOUNTANT",
                      department: "Administration",
                      designation: "Accountant",
                      phone: "",
                      email: "",
                      address: "",
                      joiningDate: today,
                      monthlySalaryInr: "25000",
                    });
                    setStaffModal(true);
                  }}
                >
                  <Plus size={14} /> Add Staff
                </button>
              )}
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Emp Code</th>
                  <th>Name</th>
                  <th>Category</th>
                  <th>Designation</th>
                  {canViewSalary && <th>Salary / mo</th>}
                  <th>Status</th>
                  {canManageStaff && <th>Actions</th>}
                </tr>
              </thead>
              <tbody>
                {filteredStaff.map((st) => (
                  <tr key={st.id}>
                    <td>{st.employeeCode}</td>
                    <td>
                      <strong>{st.fullName}</strong>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{st.phone}</div>
                    </td>
                    <td>
                      <span className="badge badge-primary">{st.category}</span>
                    </td>
                    <td>{st.designation}</td>
                    {canViewSalary && <td>₹{(st.monthlySalaryInr || 0).toLocaleString("en-IN")}</td>}
                    <td>
                      <span className={`badge ${st.archived ? "badge-warn" : "badge-success"}`}>
                        {st.archived ? "ARCHIVED" : st.status}
                      </span>
                    </td>
                    {canManageStaff && (
                      <td>
                        <div style={{ display: "flex", gap: 6 }}>
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => {
                              setEditingStaff(st);
                              setErr(null);
                              setSForm({
                                employeeCode: st.employeeCode,
                                fullName: st.fullName,
                                category: st.category,
                                department: st.department,
                                designation: st.designation,
                                phone: st.phone,
                                email: st.email,
                                address: st.address,
                                joiningDate: st.joiningDate || today,
                                monthlySalaryInr: String(st.monthlySalaryInr || 0),
                              });
                              setStaffModal(true);
                            }}
                          >
                            Edit
                          </button>
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => onArchiveStaff(st, !st.archived)}
                          >
                            {st.archived ? <RotateCcw size={13} /> : <Archive size={13} />}
                            <span>{st.archived ? t(lang, "restore") : t(lang, "archive")}</span>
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

        {staffModal && (
          <div className="modal-backdrop">
            <div className="modal-card">
              <h3 style={{ marginTop: 0 }}>{editingStaff ? "Edit Staff Member" : "Register Staff Member"}</h3>
              {err && <div className="banner banner-error">{err}</div>}
              <form
                className="grid-2"
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    await onSaveStaff(editingStaff, {
                      ...sForm,
                      monthlySalaryInr: Number(sForm.monthlySalaryInr) || 0,
                      status: editingStaff?.status || "ACTIVE",
                    });
                    setStaffModal(false);
                  } catch (e2) {
                    setErr((e2 as Error).message);
                  }
                }}
              >
                <div className="field">
                  <label>Employee Code *</label>
                  <input className="input" required value={sForm.employeeCode} onChange={(e) => setSForm({ ...sForm, employeeCode: e.target.value })} />
                </div>
                <div className="field">
                  <label>Full Name *</label>
                  <input className="input" required value={sForm.fullName} onChange={(e) => setSForm({ ...sForm, fullName: e.target.value })} />
                </div>
                <div className="field">
                  <label>Category *</label>
                  <select className="select" value={sForm.category} onChange={(e) => setSForm({ ...sForm, category: e.target.value as StaffCategory })}>
                    {STAFF_CATEGORIES.map((c) => (
                      <option key={c.value} value={c.value}>
                        {c.labelEn}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Designation</label>
                  <input className="input" value={sForm.designation} onChange={(e) => setSForm({ ...sForm, designation: e.target.value })} />
                </div>
                <div className="field">
                  <label>Phone *</label>
                  <input className="input" required value={sForm.phone} onChange={(e) => setSForm({ ...sForm, phone: e.target.value })} />
                </div>
                <div className="field">
                  <label>Email</label>
                  <input className="input" value={sForm.email} onChange={(e) => setSForm({ ...sForm, email: e.target.value })} />
                </div>
                {canViewSalary && (
                  <div className="field">
                    <label>Monthly Salary (INR)</label>
                    <input
                      type="number"
                      className="input"
                      value={sForm.monthlySalaryInr}
                      onChange={(e) => setSForm({ ...sForm, monthlySalaryInr: e.target.value })}
                    />
                  </div>
                )}
                <div className="field">
                  <label>Joining Date</label>
                  <input type="date" className="input" value={sForm.joiningDate} onChange={(e) => setSForm({ ...sForm, joiningDate: e.target.value })} />
                </div>
                <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8 }}>
                  <button type="submit" className="btn btn-primary">
                    {t(lang, "save")}
                  </button>
                  <button type="button" className="btn" onClick={() => setStaffModal(false)}>
                    {t(lang, "cancel")}
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </div>
    );
  }

  const handleExportTeacherIdsCsv = () => {
    const csv = Phase4bHelpers.buildGeneratedIdsCsv(students, teachers, accountInvites);
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `edunex_generated_ids_${today}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      {!isInstitutionApproved && school && (
        <div className="banner banner-error" role="status">
          <ShieldAlert size={16} />
          <span>
            Institution registration is <strong>{school.verificationStatus}</strong>. Super Admin approval is required before onboarding faculty or issuing Generated IDs.
          </span>
        </div>
      )}

      {issuedCred && (
        <div className="banner banner-info" role="status">
          <span>
            One-time activation code for <strong>{issuedCred.name}</strong>: ID <code>{issuedCred.generatedId}</code> • Code{" "}
            <code>{issuedCred.activationCode}</code>
          </span>
          <button type="button" className="btn btn-sm" onClick={() => setIssuedCred(null)}>
            Dismiss
          </button>
        </div>
      )}

      <div className="kpi-grid">
        <div className="kpi-card">
          <span className="kpi-label">Active Teachers</span>
          <span className="kpi-value">{teachers.filter((tc) => !tc.archived).length}</span>
        </div>
        <div className="kpi-card">
          <span className="kpi-label">Classes Covered</span>
          <span className="kpi-value">{classes.filter((c) => !c.archived).length}</span>
        </div>
        {canViewSalary && (
          <div className="kpi-card">
            <span className="kpi-label">Monthly Faculty Payroll</span>
            <span className="kpi-value">
              ₹
              {teachers
                .filter((tc) => !tc.archived)
                .reduce((acc, tc) => acc + (tc.monthlySalaryInr || 0), 0)
                .toLocaleString("en-IN")}
            </span>
          </div>
        )}
      </div>

      <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
        <div style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: 10 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <UserCheck size={20} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{t(lang, "teachers")}</h2>
            {school && <span className="badge badge-primary">{school.schoolName}</span>}
          </div>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
            {canManageTeachers && (
              <button type="button" className="btn btn-sm" onClick={handleExportTeacherIdsCsv}>
                <Download size={14} /> Export IDs CSV
              </button>
            )}
            <button type="button" className="btn btn-sm" onClick={() => window.print()}>
              <Printer size={14} /> {t(lang, "printCard")}
            </button>
            {canManageTeachers && (
              <button
                type="button"
                className="btn btn-primary btn-sm"
                disabled={!isInstitutionApproved}
                onClick={() => {
                  setEditingTeacher(null);
                  setErr(null);
                  setTForm({
                    employeeCode: `TCH-${Math.floor(100 + Math.random() * 899)}`,
                    fullName: "",
                    dateOfBirth: "1990-04-12",
                    gender: "Female",
                    phone: "",
                    email: "",
                    address: "",
                    qualification: "M.Sc., B.Ed.",
                    specialization: "Mathematics",
                    experienceYears: "5",
                    joiningDate: today,
                    department: "Academics",
                    designation: "PGT Teacher",
                    assignedSubjects: "Mathematics",
                    assignedClasses: "Unassigned",
                    monthlySalaryInr: "35000",
                  });
                  setTeacherModal(true);
                }}
              >
                <Plus size={14} /> Add Teacher
              </button>
            )}
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Emp / Generated ID</th>
                <th>Name</th>
                <th>Qualification & Subjects</th>
                <th>Assigned Classes</th>
                {canViewSalary && <th>Salary / mo</th>}
                <th>Status</th>
                {canManageTeachers && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {filteredTeachers.map((tc) => (
                <tr key={tc.id}>
                  <td>
                    <div>{tc.employeeCode}</div>
                    {tc.generatedId && (
                      <div style={{ fontSize: 11, color: "var(--primary)", fontWeight: 700 }}>{tc.generatedId}</div>
                    )}
                  </td>
                  <td>
                    <strong>{tc.fullName}</strong>
                    <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                      {tc.designation} • {tc.phone}
                    </div>
                  </td>
                  <td>
                    {tc.qualification}
                    <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{tc.assignedSubjects || tc.subject}</div>
                  </td>
                  <td>{tc.assignedClasses}</td>
                  {canViewSalary && <td>₹{(tc.monthlySalaryInr || 0).toLocaleString("en-IN")}</td>}
                  <td>
                    <div style={{ display: "flex", gap: 4, flexWrap: "wrap" }}>
                      <span className={`badge ${tc.archived ? "badge-warn" : "badge-success"}`}>
                        {tc.archived ? "ARCHIVED" : tc.status}
                      </span>
                      {tc.activationStatus && (
                        <span className={`badge ${tc.activationStatus === "ACTIVE" ? "badge-success" : "badge-primary"}`}>
                          {tc.activationStatus}
                        </span>
                      )}
                    </div>
                  </td>
                  {canManageTeachers && (
                    <td>
                      <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                        {onIssueTeacherInvite && (
                          <button
                            type="button"
                            className="btn btn-sm"
                            disabled={!isInstitutionApproved}
                            onClick={async () => {
                              const res = await onIssueTeacherInvite(tc);
                              if (res) {
                                setIssuedCred({
                                  name: tc.fullName,
                                  generatedId: res.generatedId,
                                  activationCode: res.activationCode,
                                });
                              }
                            }}
                          >
                            <KeyRound size={13} /> {tc.generatedId ? "Reissue Code" : "Issue ID"}
                          </button>
                        )}
                        {onToggleTeacherActivation && tc.generatedId && (
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => onToggleTeacherActivation(tc, tc.activationStatus === "DEACTIVATED")}
                          >
                            {tc.activationStatus === "DEACTIVATED" ? <Unlock size={13} /> : <Lock size={13} />}
                            <span>{tc.activationStatus === "DEACTIVATED" ? "Activate" : "Deactivate"}</span>
                          </button>
                        )}
                        <button
                          type="button"
                          className="btn btn-sm"
                          onClick={() => {
                            setAssignTeacher(tc);
                            setAssignClassId(classes[0]?.id || "");
                            setAssignSection("A");
                            setAssignSubIds(subjects.slice(0, 1).map((s) => s.id));
                          }}
                        >
                          <BookOpenCheck size={13} /> Assign
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm"
                          onClick={() => {
                            setEditingTeacher(tc);
                            setErr(null);
                            setTForm({
                              employeeCode: tc.employeeCode,
                              fullName: tc.fullName,
                              dateOfBirth: tc.dateOfBirth || "1990-04-12",
                              gender: tc.gender || "Female",
                              phone: tc.phone,
                              email: tc.email,
                              address: tc.address || "",
                              qualification: tc.qualification,
                              specialization: tc.specialization || tc.subject,
                              experienceYears: String(tc.experienceYears || 1),
                              joiningDate: tc.joiningDate || today,
                              department: tc.department || "Academics",
                              designation: tc.designation || "Teacher",
                              assignedSubjects: tc.assignedSubjects || tc.subject,
                              assignedClasses: tc.assignedClasses || "Unassigned",
                              monthlySalaryInr: String(tc.monthlySalaryInr || 0),
                            });
                            setTeacherModal(true);
                          }}
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm"
                          onClick={() => onArchiveTeacher(tc, !tc.archived)}
                        >
                          {tc.archived ? t(lang, "restore") : t(lang, "archive")}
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

      {teacherModal && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>{editingTeacher ? "Edit Teacher" : "Register Teacher"}</h3>
            {err && <div className="banner banner-error">{err}</div>}
            <form
              className="grid-2"
              onSubmit={async (e) => {
                e.preventDefault();
                setErr(null);
                try {
                  await onSaveTeacher(editingTeacher, {
                    ...tForm,
                    experienceYears: Number(tForm.experienceYears) || 0,
                    monthlySalaryInr: Number(tForm.monthlySalaryInr) || 0,
                    status: editingTeacher?.status || "ACTIVE",
                  });
                  setTeacherModal(false);
                } catch (e2) {
                  setErr((e2 as Error).message);
                }
              }}
            >
              <div className="field">
                <label>Employee Code *</label>
                <input className="input" required value={tForm.employeeCode} onChange={(e) => setTForm({ ...tForm, employeeCode: e.target.value })} />
              </div>
              <div className="field">
                <label>Full Name *</label>
                <input className="input" required value={tForm.fullName} onChange={(e) => setTForm({ ...tForm, fullName: e.target.value })} />
              </div>
              <div className="field">
                <label>Qualification</label>
                <input className="input" value={tForm.qualification} onChange={(e) => setTForm({ ...tForm, qualification: e.target.value })} />
              </div>
              <div className="field">
                <label>Assigned Subjects *</label>
                <input className="input" required value={tForm.assignedSubjects} onChange={(e) => setTForm({ ...tForm, assignedSubjects: e.target.value })} />
              </div>
              <div className="field">
                <label>Phone *</label>
                <input className="input" required value={tForm.phone} onChange={(e) => setTForm({ ...tForm, phone: e.target.value })} />
              </div>
              <div className="field">
                <label>Email</label>
                <input className="input" value={tForm.email} onChange={(e) => setTForm({ ...tForm, email: e.target.value })} />
              </div>
              {canViewSalary && (
                <div className="field">
                  <label>Monthly Salary (INR)</label>
                  <input
                    type="number"
                    className="input"
                    value={tForm.monthlySalaryInr}
                    onChange={(e) => setTForm({ ...tForm, monthlySalaryInr: e.target.value })}
                  />
                </div>
              )}
              <div className="field">
                <label>Designation</label>
                <input className="input" value={tForm.designation} onChange={(e) => setTForm({ ...tForm, designation: e.target.value })} />
              </div>
              <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8 }}>
                <button type="submit" className="btn btn-primary">
                  {t(lang, "save")}
                </button>
                <button type="button" className="btn" onClick={() => setTeacherModal(false)}>
                  {t(lang, "cancel")}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {assignTeacher && (
        <div className="modal-backdrop">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>Assign Class & Subjects: {assignTeacher.fullName}</h3>
            <form
              className="grid-2"
              onSubmit={async (e) => {
                e.preventDefault();
                const cls = classes.find((c) => c.id === (assignClassId || classes[0]?.id));
                if (!cls) return;
                const pickedSubjects = subjects.filter((s) => assignSubIds.includes(s.id));
                await onAssignTeacher(assignTeacher, cls, assignSection, pickedSubjects, isClassTeacher);
                setAssignTeacher(null);
              }}
            >
              <div className="field">
                <label>Class</label>
                <select className="select" value={assignClassId || classes[0]?.id || ""} onChange={(e) => setAssignClassId(e.target.value)}>
                  {classes.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name} ({c.academicYearName})
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Section</label>
                <input className="input" required value={assignSection} onChange={(e) => setAssignSection(e.target.value.toUpperCase())} />
              </div>
              <div className="field" style={{ gridColumn: "1 / -1" }}>
                <label>Subjects</label>
                <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                  {subjects.map((sub) => {
                    const checked = assignSubIds.includes(sub.id);
                    return (
                      <label key={sub.id} style={{ display: "flex", alignItems: "center", gap: 5, fontSize: 13 }}>
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={(e) =>
                            setAssignSubIds((prev) =>
                              e.target.checked ? [...prev, sub.id] : prev.filter((id) => id !== sub.id)
                            )
                          }
                        />
                        {sub.name}
                      </label>
                    );
                  })}
                </div>
              </div>
              <label style={{ gridColumn: "1 / -1", display: "flex", alignItems: "center", gap: 8, fontSize: 13 }}>
                <input type="checkbox" checked={isClassTeacher} onChange={(e) => setIsClassTeacher(e.target.checked)} />
                Assign as Primary Class Teacher
              </label>
              <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8 }}>
                <button type="submit" className="btn btn-primary">
                  Save Assignment
                </button>
                <button type="button" className="btn" onClick={() => setAssignTeacher(null)}>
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
