import React, { useMemo, useState } from "react";
import { AlertTriangle, BookOpen, Plus } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import {
  Phase3Permissions,
  type AcademicYear,
  type ClassSection,
  type CourseProgram,
  type DepartmentItem,
  type School,
  type SchoolClass,
  type SemesterTerm,
  type Student,
  type StudentEnrollment,
  type StudentPromotionRecord,
  type StudentTransferRecord,
  type SubjectItem,
  type Teacher,
  type UserRole,
} from "../types/edunex";

type AcademicsTab = "CLASSES" | "SECTIONS" | "ACADEMIC_YEARS" | "SUBJECTS" | "PROMOTIONS" | "COLLEGE_STRUCTURE";

interface AcademicsPageProps {
  lang: AppLang;
  school?: School | null;
  activeRole: UserRole;
  classes: SchoolClass[];
  sections: ClassSection[];
  academicYears: AcademicYear[];
  subjects: SubjectItem[];
  teachers: Teacher[];
  students: Student[];
  enrollments: StudentEnrollment[];
  transfers: StudentTransferRecord[];
  promotions: StudentPromotionRecord[];
  onSaveAcademicYear: (
    editing: AcademicYear | null,
    input: { name: string; startDate: string; endDate: string; isCurrent: boolean }
  ) => Promise<void>;
  onArchiveAcademicYear: (year: AcademicYear) => Promise<void>;
  onSaveSubject: (
    editing: SubjectItem | null,
    input: { name: string; code: string; department: string; description: string }
  ) => Promise<void>;
  onSaveClass: (
    editing: SchoolClass | null,
    input: {
      academicYearId: string;
      academicYearName: string;
      name: string;
      code: string;
      classTeacher: Teacher | null;
      capacity: number;
      subjects: SubjectItem[];
    }
  ) => Promise<void>;
  onArchiveClass: (cls: SchoolClass) => Promise<void>;
  onSaveSection: (
    editing: ClassSection | null,
    schoolClass: SchoolClass,
    input: { sectionName: string; classTeacher: Teacher | null; capacity: number }
  ) => Promise<void>;
  onArchiveSection: (sec: ClassSection) => Promise<void>;
  onPromoteStudents: (
    selectedStudents: Student[],
    targetYear: AcademicYear,
    targetClassId: string,
    targetClassName: string,
    targetSectionId: string,
    targetSectionName: string
  ) => Promise<number>;
  departments?: DepartmentItem[];
  courses?: CourseProgram[];
  semesters?: SemesterTerm[];
  onSaveDepartment?: (name: string, code: string, hodName: string) => Promise<void>;
  onSaveCourse?: (dept: DepartmentItem, name: string, code: string, durationSemesters: number) => Promise<void>;
  onSaveSemester?: (course: CourseProgram, name: string, semesterNumber: number, academicYear: string) => Promise<void>;
}

export const AcademicsPage: React.FC<AcademicsPageProps> = ({
  lang,
  school = null,
  activeRole,
  classes,
  sections,
  academicYears,
  subjects,
  teachers,
  students,
  enrollments,
  transfers,
  promotions,
  onSaveAcademicYear,
  onArchiveAcademicYear,
  onSaveSubject,
  onSaveClass,
  onArchiveClass,
  onSaveSection,
  onArchiveSection,
  onPromoteStudents,
  departments = [],
  courses = [],
  semesters = [],
  onSaveDepartment,
  onSaveCourse,
  onSaveSemester,
}) => {
  const isCollege = school?.institutionType === "COLLEGE";
  const [tab, setTab] = useState<AcademicsTab>(isCollege ? "COLLEGE_STRUCTURE" : "CLASSES");
  const [err, setErr] = useState<string | null>(null);
  const [infoMsg, setInfoMsg] = useState<string | null>(null);
  const canManage = Phase3Permissions.canManageAcademicStructure(activeRole);
  const canPromote = Phase3Permissions.canPromoteStudents(activeRole);

  const [deptForm, setDeptForm] = useState({ name: "", code: "", hodName: "" });
  const [courseForm, setCourseForm] = useState({ deptId: departments[0]?.id || "", name: "", code: "", durationSemesters: "6" });
  const [semForm, setSemForm] = useState({ courseId: courses[0]?.id || "", name: "Semester 1", semesterNumber: "1", academicYear: school?.academicYear || "2026-27" });

  const [clsForm, setClsForm] = useState({
    academicYearId: academicYears[0]?.id || "",
    name: "",
    code: "",
    classTeacherId: "",
    capacity: "40",
    subjectIds: [] as string[],
  });

  const [secForm, setSecForm] = useState({
    classId: classes[0]?.id || "",
    sectionName: "A",
    classTeacherId: "",
    capacity: "40",
  });

  const [ayForm, setAyForm] = useState({
    name: "2027-28",
    startDate: "2027-04-01",
    endDate: "2028-03-31",
    isCurrent: false,
  });

  const [subForm, setSubForm] = useState({
    name: "",
    code: "",
    department: "Academics",
    description: "",
  });

  const [promoTargetYearId, setPromoTargetYearId] = useState(academicYears[0]?.id || "");
  const [promoTargetClassId, setPromoTargetClassId] = useState(classes[0]?.id || "");
  const [promoTargetSecName, setPromoTargetSecName] = useState("A");
  const [selectedStudentIds, setSelectedStudentIds] = useState<string[]>([]);

  const targetYear = academicYears.find((y) => y.id === (promoTargetYearId || academicYears[0]?.id)) || null;
  const alreadyEnrolledIds = useMemo(() => {
    if (!targetYear) return new Set<string>();
    return new Set(
      enrollments
        .filter((e) => e.academicYearId === targetYear.id && e.status === "ENROLLED")
        .map((e) => e.studentId)
    );
  }, [enrollments, targetYear]);

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
          <BookOpen size={20} color="var(--primary)" />
          <h2 style={{ margin: 0 }}>{t(lang, "academics")}</h2>
        </div>
        <div className="tabs" style={{ borderBottom: "none", paddingBottom: 0 }}>
          {(["CLASSES", "SECTIONS", "ACADEMIC_YEARS", "SUBJECTS", "PROMOTIONS", "COLLEGE_STRUCTURE"] as const).map((tKey) => (
            <button
              key={tKey}
              type="button"
              className={`tab-btn ${tab === tKey ? "active" : ""}`}
              onClick={() => setTab(tKey)}
            >
              {tKey === "COLLEGE_STRUCTURE" ? "DEPARTMENTS & COURSES" : tKey.replace("_", " ")}
            </button>
          ))}
        </div>
      </div>

      {err && <div className="banner banner-error">{err}</div>}
      {infoMsg && <div className="banner banner-info">{infoMsg}</div>}

      {tab === "CLASSES" && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          {canManage && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Create School Class</h3>
              <form
                className="grid-3"
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    const ay = academicYears.find((y) => y.id === (clsForm.academicYearId || academicYears[0]?.id));
                    const teacher = teachers.find((tc) => tc.id === clsForm.classTeacherId) || null;
                    const pickedSubs = subjects.filter((s) => clsForm.subjectIds.includes(s.id));
                    await onSaveClass(null, {
                      academicYearId: ay?.id || "ay_2026_27",
                      academicYearName: ay?.name || "2026-27",
                      name: clsForm.name,
                      code: clsForm.code,
                      classTeacher: teacher,
                      capacity: Number(clsForm.capacity) || 40,
                      subjects: pickedSubs,
                    });
                    setClsForm({ ...clsForm, name: "", code: "" });
                  } catch (e2) {
                    setErr((e2 as Error).message);
                  }
                }}
              >
                <select
                  className="select"
                  value={clsForm.academicYearId || academicYears[0]?.id || ""}
                  onChange={(e) => setClsForm({ ...clsForm, academicYearId: e.target.value })}
                >
                  {academicYears.map((y) => (
                    <option key={y.id} value={y.id}>
                      {y.name}
                    </option>
                  ))}
                </select>
                <input
                  className="input"
                  required
                  placeholder="Class Name (e.g. Class 7)"
                  value={clsForm.name}
                  onChange={(e) => setClsForm({ ...clsForm, name: e.target.value })}
                />
                <input
                  className="input"
                  placeholder="Code (e.g. C7)"
                  value={clsForm.code}
                  onChange={(e) => setClsForm({ ...clsForm, code: e.target.value })}
                />
                <select
                  className="select"
                  value={clsForm.classTeacherId}
                  onChange={(e) => setClsForm({ ...clsForm, classTeacherId: e.target.value })}
                >
                  <option value="">Select Class Teacher (optional)</option>
                  {teachers.map((tc) => (
                    <option key={tc.id} value={tc.id}>
                      {tc.fullName}
                    </option>
                  ))}
                </select>
                <input
                  type="number"
                  className="input"
                  placeholder="Capacity"
                  value={clsForm.capacity}
                  onChange={(e) => setClsForm({ ...clsForm, capacity: e.target.value })}
                />
                <button type="submit" className="btn btn-primary">
                  <Plus size={14} /> Add Class
                </button>
              </form>
            </div>
          )}

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Classes ({classes.filter((c) => !c.archived).length})</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Class</th>
                    <th>Academic Year</th>
                    <th>Class Teacher</th>
                    <th>Capacity</th>
                    <th>Subjects</th>
                    {canManage && <th>Action</th>}
                  </tr>
                </thead>
                <tbody>
                  {classes.filter((c) => !c.archived).map((c) => (
                    <tr key={c.id}>
                      <td>
                        <strong>{c.name}</strong> ({c.code})
                      </td>
                      <td>{c.academicYearName}</td>
                      <td>{c.classTeacherName || "—"}</td>
                      <td>{c.capacity}</td>
                      <td>{c.subjectNames.join(", ") || "—"}</td>
                      {canManage && (
                        <td>
                          <button type="button" className="btn btn-sm" onClick={() => onArchiveClass(c)}>
                            Archive
                          </button>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {tab === "SECTIONS" && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          {canManage && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Create Section (Unique per Class & Year)</h3>
              <form
                className="grid-3"
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  const cls = classes.find((c) => c.id === (secForm.classId || classes[0]?.id));
                  if (!cls) {
                    setErr("Create a Class before adding a Section.");
                    return;
                  }
                  try {
                    const tc = teachers.find((x) => x.id === secForm.classTeacherId) || null;
                    await onSaveSection(null, cls, {
                      sectionName: secForm.sectionName,
                      classTeacher: tc,
                      capacity: Number(secForm.capacity) || 40,
                    });
                  } catch (e2) {
                    setErr((e2 as Error).message);
                  }
                }}
              >
                <select
                  className="select"
                  value={secForm.classId || classes[0]?.id || ""}
                  onChange={(e) => setSecForm({ ...secForm, classId: e.target.value })}
                >
                  {classes.filter((c) => !c.archived).map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name} ({c.academicYearName})
                    </option>
                  ))}
                </select>
                <input
                  className="input"
                  required
                  placeholder="Section (e.g. A, B)"
                  value={secForm.sectionName}
                  onChange={(e) => setSecForm({ ...secForm, sectionName: e.target.value.toUpperCase() })}
                />
                <button type="submit" className="btn btn-primary">
                  <Plus size={14} /> Add Section
                </button>
              </form>
            </div>
          )}

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Class Sections</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Class</th>
                    <th>Section</th>
                    <th>Academic Year</th>
                    <th>Teacher</th>
                    <th>Capacity</th>
                    {canManage && <th>Action</th>}
                  </tr>
                </thead>
                <tbody>
                  {sections.filter((s) => !s.archived).map((sec) => (
                    <tr key={sec.id}>
                      <td>{sec.className}</td>
                      <td>
                        <strong>{sec.name}</strong>
                      </td>
                      <td>{sec.academicYearName}</td>
                      <td>{sec.classTeacherName || "—"}</td>
                      <td>{sec.capacity}</td>
                      {canManage && (
                        <td>
                          <button type="button" className="btn btn-sm" onClick={() => onArchiveSection(sec)}>
                            Archive
                          </button>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {tab === "ACADEMIC_YEARS" && (
        <div className="grid-2">
          {canManage && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Add Academic Year (Overlap-Checked)</h3>
              <form
                style={{ display: "flex", flexDirection: "column", gap: 10 }}
                onSubmit={async (e) => {
                  e.preventDefault();
                  setErr(null);
                  try {
                    await onSaveAcademicYear(null, ayForm);
                  } catch (e2) {
                    setErr((e2 as Error).message);
                  }
                }}
              >
                <input className="input" required value={ayForm.name} onChange={(e) => setAyForm({ ...ayForm, name: e.target.value })} placeholder="2027-28" />
                <input type="date" className="input" required value={ayForm.startDate} onChange={(e) => setAyForm({ ...ayForm, startDate: e.target.value })} />
                <input type="date" className="input" required value={ayForm.endDate} onChange={(e) => setAyForm({ ...ayForm, endDate: e.target.value })} />
                <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13 }}>
                  <input type="checkbox" checked={ayForm.isCurrent} onChange={(e) => setAyForm({ ...ayForm, isCurrent: e.target.checked })} />
                  Set as Active Academic Year
                </label>
                <button type="submit" className="btn btn-primary">
                  Save Academic Year
                </button>
              </form>
            </div>
          )}

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Academic Years</h3>
            {academicYears.map((y) => (
              <div key={y.id} style={{ padding: 10, borderBottom: "1px solid var(--border)", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <div>
                  <strong>{y.name}</strong>{" "}
                  {y.isCurrent && <span className="badge badge-success">CURRENT</span>}
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {y.startDate} → {y.endDate}
                  </div>
                </div>
                {canManage && !y.archived && (
                  <button type="button" className="btn btn-sm" onClick={() => onArchiveAcademicYear(y)}>
                    Archive
                  </button>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === "SUBJECTS" && (
        <div className="grid-2">
          {canManage && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Add Subject</h3>
              <form
                style={{ display: "flex", flexDirection: "column", gap: 10 }}
                onSubmit={async (e) => {
                  e.preventDefault();
                  await onSaveSubject(null, subForm);
                  setSubForm({ name: "", code: "", department: "Academics", description: "" });
                }}
              >
                <input className="input" required placeholder="Subject Name" value={subForm.name} onChange={(e) => setSubForm({ ...subForm, name: e.target.value })} />
                <input className="input" required placeholder="Code (e.g. PHY)" value={subForm.code} onChange={(e) => setSubForm({ ...subForm, code: e.target.value })} />
                <input className="input" placeholder="Department" value={subForm.department} onChange={(e) => setSubForm({ ...subForm, department: e.target.value })} />
                <button type="submit" className="btn btn-primary">
                  Save Subject
                </button>
              </form>
            </div>
          )}
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Curriculum Subjects</h3>
            {subjects.map((sub) => (
              <div key={sub.id} style={{ padding: 10, borderBottom: "1px solid var(--border)" }}>
                <strong>{sub.name}</strong> ({sub.code}) — <span style={{ color: "var(--text-muted)" }}>{sub.department}</span>
              </div>
            ))}
          </div>
        </div>
      )}

      {tab === "PROMOTIONS" && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          {canPromote && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Controlled Batch Promotion Wizard</h3>
              <div className="grid-3" style={{ marginBottom: 12 }}>
                <div className="field">
                  <label>Target Academic Year</label>
                  <select className="select" value={promoTargetYearId || academicYears[0]?.id || ""} onChange={(e) => setPromoTargetYearId(e.target.value)}>
                    {academicYears.filter((y) => !y.archived).map((y) => (
                      <option key={y.id} value={y.id}>
                        {y.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Target Class</label>
                  <select className="select" value={promoTargetClassId || classes[0]?.id || ""} onChange={(e) => setPromoTargetClassId(e.target.value)}>
                    {classes.filter((c) => !c.archived).map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Target Section</label>
                  <input className="input" value={promoTargetSecName} onChange={(e) => setPromoTargetSecName(e.target.value.toUpperCase())} />
                </div>
              </div>

              <div style={{ display: "flex", flexDirection: "column", gap: 6, marginBottom: 12 }}>
                {students.filter((s) => !s.archived).map((s) => {
                  const duplicate = alreadyEnrolledIds.has(s.id);
                  return (
                    <label
                      key={s.id}
                      style={{
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "space-between",
                        padding: 8,
                        borderRadius: 8,
                        background: "var(--surface-alt)",
                      }}
                    >
                      <span style={{ display: "flex", alignItems: "center", gap: 8 }}>
                        <input
                          type="checkbox"
                          disabled={duplicate}
                          checked={selectedStudentIds.includes(s.id)}
                          onChange={(e) =>
                            setSelectedStudentIds((prev) =>
                              e.target.checked ? [...prev, s.id] : prev.filter((id) => id !== s.id)
                            )
                          }
                        />
                        <span>
                          <strong>{s.fullName}</strong> ({s.admissionNo}) — {s.className}-{s.section}
                        </span>
                      </span>
                      {duplicate && (
                        <span className="badge badge-warn">
                          <AlertTriangle size={12} /> Already enrolled in {targetYear?.name}
                        </span>
                      )}
                    </label>
                  );
                })}
              </div>

              <button
                type="button"
                className="btn btn-primary"
                disabled={!targetYear || selectedStudentIds.length === 0}
                onClick={async () => {
                  setErr(null);
                  setInfoMsg(null);
                  const cls = classes.find((c) => c.id === (promoTargetClassId || classes[0]?.id));
                  if (!targetYear || !cls) return;
                  try {
                    const picked = students.filter((s) => selectedStudentIds.includes(s.id));
                    const count = await onPromoteStudents(
                      picked,
                      targetYear,
                      cls.id,
                      cls.name,
                      `${cls.id}_${promoTargetSecName.toLowerCase()}`,
                      promoTargetSecName
                    );
                    setInfoMsg(`Promoted ${count} student(s) to ${cls.name}-${promoTargetSecName} (${targetYear.name}).`);
                    setSelectedStudentIds([]);
                  } catch (e2) {
                    setErr((e2 as Error).message);
                  }
                }}
              >
                Promote Selected Students ({selectedStudentIds.length})
              </button>
            </div>
          )}

          <div className="grid-2">
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Promotion Audit Log</h3>
              {promotions.map((p) => (
                <div key={p.id} style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <strong>{p.studentName}</strong> ({p.fromAcademicYearName} → {p.toAcademicYearName})
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {p.fromClass}-{p.fromSection} → {p.toClass}-{p.toSection}
                  </div>
                </div>
              ))}
            </div>
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Transfer Audit Log</h3>
              {transfers.map((tr) => (
                <div key={tr.id} style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <strong>{tr.studentName}</strong> ({tr.transferType})
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {tr.previousClass}-{tr.previousSection} → {tr.newClass}-{tr.newSection} • {tr.reason}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {tab === "COLLEGE_STRUCTURE" && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <div className="kpi-grid">
            <div className="kpi-card">
              <span className="kpi-label">Departments</span>
              <span className="kpi-value">{departments.length}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Courses / Programs</span>
              <span className="kpi-value">{courses.length}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Semesters</span>
              <span className="kpi-value">{semesters.length}</span>
            </div>
          </div>

          {canManage && onSaveDepartment && (
            <div className="grid-3">
              <div className="card">
                <h3 style={{ marginTop: 0 }}>Add Department</h3>
                <form
                  style={{ display: "flex", flexDirection: "column", gap: 8 }}
                  onSubmit={async (e) => {
                    e.preventDefault();
                    await onSaveDepartment(deptForm.name, deptForm.code, deptForm.hodName);
                    setDeptForm({ name: "", code: "", hodName: "" });
                  }}
                >
                  <input className="input" required placeholder="Department Name (e.g. Computer Science)" value={deptForm.name} onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })} />
                  <input className="input" required placeholder="Code (e.g. CSE)" value={deptForm.code} onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value.toUpperCase() })} />
                  <input className="input" placeholder="HOD Name" value={deptForm.hodName} onChange={(e) => setDeptForm({ ...deptForm, hodName: e.target.value })} />
                  <button type="submit" className="btn btn-primary btn-sm">
                    <Plus size={14} /> Add Department
                  </button>
                </form>
              </div>

              <div className="card">
                <h3 style={{ marginTop: 0 }}>Add Course Program</h3>
                <form
                  style={{ display: "flex", flexDirection: "column", gap: 8 }}
                  onSubmit={async (e) => {
                    e.preventDefault();
                    if (!onSaveCourse) return;
                    const dept = departments.find((d) => d.id === (courseForm.deptId || departments[0]?.id));
                    if (!dept) {
                      setErr("Create a Department first.");
                      return;
                    }
                    await onSaveCourse(dept, courseForm.name, courseForm.code, Number(courseForm.durationSemesters) || 6);
                    setCourseForm({ ...courseForm, name: "", code: "" });
                  }}
                >
                  <select className="select" value={courseForm.deptId || departments[0]?.id || ""} onChange={(e) => setCourseForm({ ...courseForm, deptId: e.target.value })}>
                    {departments.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.name} ({d.code})
                      </option>
                    ))}
                  </select>
                  <input className="input" required placeholder="Course Name (e.g. B.Sc. Computer Science)" value={courseForm.name} onChange={(e) => setCourseForm({ ...courseForm, name: e.target.value })} />
                  <input className="input" required placeholder="Code (e.g. BSC-CS)" value={courseForm.code} onChange={(e) => setCourseForm({ ...courseForm, code: e.target.value.toUpperCase() })} />
                  <input type="number" className="input" placeholder="Semesters" value={courseForm.durationSemesters} onChange={(e) => setCourseForm({ ...courseForm, durationSemesters: e.target.value })} />
                  <button type="submit" className="btn btn-primary btn-sm" disabled={departments.length === 0}>
                    <Plus size={14} /> Add Course
                  </button>
                </form>
              </div>

              <div className="card">
                <h3 style={{ marginTop: 0 }}>Add Semester</h3>
                <form
                  style={{ display: "flex", flexDirection: "column", gap: 8 }}
                  onSubmit={async (e) => {
                    e.preventDefault();
                    if (!onSaveSemester) return;
                    const course = courses.find((c) => c.id === (semForm.courseId || courses[0]?.id));
                    if (!course) {
                      setErr("Create a Course first.");
                      return;
                    }
                    await onSaveSemester(course, semForm.name, Number(semForm.semesterNumber) || 1, semForm.academicYear);
                  }}
                >
                  <select className="select" value={semForm.courseId || courses[0]?.id || ""} onChange={(e) => setSemForm({ ...semForm, courseId: e.target.value })}>
                    {courses.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name} ({c.code})
                      </option>
                    ))}
                  </select>
                  <input className="input" required placeholder="Semester Name (e.g. Semester 1)" value={semForm.name} onChange={(e) => setSemForm({ ...semForm, name: e.target.value })} />
                  <input type="number" className="input" placeholder="Semester No" value={semForm.semesterNumber} onChange={(e) => setSemForm({ ...semForm, semesterNumber: e.target.value })} />
                  <input className="input" placeholder="Academic Year" value={semForm.academicYear} onChange={(e) => setSemForm({ ...semForm, academicYear: e.target.value })} />
                  <button type="submit" className="btn btn-primary btn-sm" disabled={courses.length === 0}>
                    <Plus size={14} /> Add Semester
                  </button>
                </form>
              </div>
            </div>
          )}

          <div className="grid-3">
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Departments</h3>
              {departments.map((d) => (
                <div key={d.id} style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <strong>{d.name}</strong> ({d.code})
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>HOD: {d.hodName || "—"}</div>
                </div>
              ))}
            </div>
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Courses & Programs</h3>
              {courses.map((c) => (
                <div key={c.id} style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <strong>{c.name}</strong> ({c.code})
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {c.departmentName} • {c.durationSemesters} semesters
                  </div>
                </div>
              ))}
            </div>
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Semesters</h3>
              {semesters.map((s) => (
                <div key={s.id} style={{ padding: "8px 0", borderBottom: "1px solid var(--border)" }}>
                  <strong>{s.name}</strong> (#{s.semesterNumber})
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {s.courseName} • {s.academicYear}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
