import React, { useEffect, useMemo, useState } from "react";
import { CalendarCheck, CheckCheck, Download, QrCode, Save, Users } from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import { QrPassVerifyModal } from "../components/QrCodeCard";
import {
  Phase4Analytics,
  Phase4Permissions,
  type AcademicYear,
  type AttendanceRecord,
  type AttendanceSession,
  type AttendanceStatus,
  type ClassSection,
  type School,
  type SchoolClass,
  type Student,
  type Teacher,
  type TeacherAttendanceRecord,
  type UserRole,
} from "../types/edunex";

type AttendanceTab = "STUDENT_MARK" | "REPORTS" | "TEACHER";

interface AttendancePageProps {
  lang: AppLang;
  school: School | null;
  activeRole: UserRole;
  actorUid: string;
  students: Student[];
  teachers: Teacher[];
  classes: SchoolClass[];
  sections: ClassSection[];
  academicYears: AcademicYear[];
  attendance: AttendanceRecord[];
  teacherAttendance: TeacherAttendanceRecord[];
  searchQuery: string;
  onSaveBatchStudentAttendance: (
    entries: Array<{ student: Student; status: AttendanceStatus; remarks?: string | null }>,
    input: {
      dateKey: string;
      session: AttendanceSession;
      academicYearId: string;
      academicYearName: string;
      markedByRole: UserRole;
    }
  ) => Promise<number>;
  onMarkOrCorrectTeacherAttendance: (
    teacher: Teacher,
    input: {
      dateKey: string;
      status: AttendanceStatus;
      checkInTime?: string | null;
      remarks?: string | null;
      academicYearId: string;
      academicYearName: string;
    },
    existingRecord?: TeacherAttendanceRecord | null
  ) => Promise<void>;
}

function downloadCsv(filename: string, csvText: string) {
  const blob = new Blob([csvText], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}

function statusBadgeClass(status?: AttendanceStatus | null): string {
  switch (status) {
    case "PRESENT":
      return "badge-success";
    case "LATE":
      return "badge-warn";
    case "LEAVE":
      return "badge-primary";
    case "ABSENT":
      return "badge-danger";
    default:
      return "";
  }
}

export const AttendancePage: React.FC<AttendancePageProps> = ({
  lang,
  school,
  activeRole,
  actorUid,
  students,
  teachers,
  classes,
  sections,
  academicYears,
  attendance,
  teacherAttendance,
  searchQuery,
  onSaveBatchStudentAttendance,
  onMarkOrCorrectTeacherAttendance,
}) => {
  const today = useMemo(() => new Date().toISOString().slice(0, 10), []);
  const currentMonth = today.slice(0, 7);

  const canMarkStudents = Phase4Permissions.canMarkStudentAttendance(activeRole);
  const canManageTeachers = Phase4Permissions.canManageTeacherAttendance(activeRole);
  const canViewTeacherTab = Phase4Permissions.canViewOwnTeacherAttendance(activeRole);
  const isParent = activeRole === "PARENT";
  const isStudent = activeRole === "STUDENT";

  const activeYears = useMemo(() => academicYears.filter((y) => !y.archived), [academicYears]);
  const defaultYear = activeYears.find((y) => y.isCurrent) || activeYears[0] || null;

  const [tab, setTab] = useState<AttendanceTab>("STUDENT_MARK");
  const [qrVerifyOpen, setQrVerifyOpen] = useState(false);
  const [selectedYearId, setSelectedYearId] = useState(defaultYear?.id || "default");
  const [selectedClassName, setSelectedClassName] = useState("ALL");
  const [selectedSection, setSelectedSection] = useState("ALL");
  const [dateKey, setDateKey] = useState(today);
  const [session, setSession] = useState<AttendanceSession>("DAILY");

  const [reportMonth, setReportMonth] = useState(currentMonth);
  const [reportClassFilter, setReportClassFilter] = useState("ALL");

  const [teacherDateKey, setTeacherDateKey] = useState(today);
  const [teacherReportMonth, setTeacherReportMonth] = useState(currentMonth);

  const [draftStatuses, setDraftStatuses] = useState<Record<string, AttendanceStatus>>({});
  const [draftRemarks, setDraftRemarks] = useState<Record<string, string>>({});
  const [teacherDrafts, setTeacherDrafts] = useState<
    Record<string, { status: AttendanceStatus; checkInTime: string; remarks: string }>
  >({});

  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [localError, setLocalError] = useState<string | null>(null);

  useEffect(() => {
    if (defaultYear && !activeYears.some((y) => y.id === selectedYearId)) {
      setSelectedYearId(defaultYear.id);
    }
  }, [defaultYear, activeYears, selectedYearId]);

  const resolvedYear = activeYears.find((y) => y.id === selectedYearId) || defaultYear;
  const resolvedYearId = resolvedYear?.id || "default";
  const resolvedYearName = resolvedYear?.name || school?.academicYear || "2026-27";

  const scopedStudents = useMemo(
    () => Phase4Permissions.filterStudentsForTeacher(activeRole, actorUid, students, teachers),
    [activeRole, actorUid, students, teachers]
  );

  const availableClassNames = useMemo(() => {
    const names = new Set<string>();
    classes.filter((c) => !c.archived).forEach((c) => names.add(c.name));
    scopedStudents.forEach((s) => {
      if (s.className) names.add(s.className);
    });
    return Array.from(names).sort();
  }, [classes, scopedStudents]);

  const availableSections = useMemo(() => {
    const secs = new Set<string>();
    sections
      .filter((s) => !s.archived && (selectedClassName === "ALL" || s.className === selectedClassName))
      .forEach((s) => secs.add(s.name));
    scopedStudents
      .filter((s) => selectedClassName === "ALL" || s.className === selectedClassName)
      .forEach((s) => {
        if (s.section) secs.add(s.section);
      });
    return Array.from(secs).sort();
  }, [sections, scopedStudents, selectedClassName]);

  const filteredStudents = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return scopedStudents.filter((s) => {
      if (selectedClassName !== "ALL" && s.className !== selectedClassName) return false;
      if (selectedSection !== "ALL" && s.section !== selectedSection) return false;
      if (
        q &&
        !s.fullName.toLowerCase().includes(q) &&
        !s.admissionNo.toLowerCase().includes(q) &&
        !s.className.toLowerCase().includes(q)
      ) {
        return false;
      }
      return true;
    });
  }, [scopedStudents, selectedClassName, selectedSection, searchQuery]);

  const existingStudentMap = useMemo(() => {
    const map = new Map<string, AttendanceRecord>();
    attendance.forEach((r) => {
      if (r.dateKey !== dateKey) return;
      const recSession = r.session || "DAILY";
      if (recSession === session || (session === "DAILY" && !r.session)) {
        map.set(r.studentId, r);
      }
    });
    return map;
  }, [attendance, dateKey, session]);

  useEffect(() => {
    const nextStatuses: Record<string, AttendanceStatus> = {};
    const nextRemarks: Record<string, string> = {};
    filteredStudents.forEach((stu) => {
      const existing = existingStudentMap.get(stu.id);
      if (existing) {
        nextStatuses[stu.id] = existing.status;
        nextRemarks[stu.id] = existing.remarks || "";
      }
    });
    setDraftStatuses(nextStatuses);
    setDraftRemarks(nextRemarks);
  }, [dateKey, session, existingStudentMap, filteredStudents]);

  const dayCounts = useMemo(() => {
    let present = 0;
    let absent = 0;
    let late = 0;
    let leave = 0;
    let unmarked = 0;
    filteredStudents.forEach((s) => {
      const st = draftStatuses[s.id];
      if (st === "PRESENT") present++;
      else if (st === "ABSENT") absent++;
      else if (st === "LATE") late++;
      else if (st === "LEAVE") leave++;
      else unmarked++;
    });
    return { present, absent, late, leave, unmarked };
  }, [filteredStudents, draftStatuses]);

  const reportRecords = useMemo(() => {
    const scopedIds = new Set(scopedStudents.map((s) => s.id));
    return attendance.filter((r) => {
      if (activeRole === "TEACHER" && !scopedIds.has(r.studentId)) return false;
      if (reportClassFilter !== "ALL" && r.className !== reportClassFilter) return false;
      return true;
    });
  }, [attendance, scopedStudents, activeRole, reportClassFilter]);

  const reportStudents = useMemo(
    () =>
      scopedStudents.filter((s) => reportClassFilter === "ALL" || s.className === reportClassFilter),
    [scopedStudents, reportClassFilter]
  );

  const studentReportRows = useMemo(
    () => Phase4Analytics.buildStudentAttendanceReport(reportStudents, reportRecords, reportMonth || undefined),
    [reportStudents, reportRecords, reportMonth]
  );

  const classReportRows = useMemo(
    () => Phase4Analytics.buildClassAttendanceReport(reportRecords, reportMonth || undefined),
    [reportRecords, reportMonth]
  );

  const activeTeachers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return teachers.filter((tc) => {
      if (tc.archived) return false;
      if (!canManageTeachers && tc.teacherUid !== actorUid) return false;
      if (
        q &&
        !tc.fullName.toLowerCase().includes(q) &&
        !tc.employeeCode.toLowerCase().includes(q) &&
        !tc.department.toLowerCase().includes(q)
      ) {
        return false;
      }
      return true;
    });
  }, [teachers, searchQuery, canManageTeachers, actorUid]);

  const teacherDayMap = useMemo(() => {
    const map = new Map<string, TeacherAttendanceRecord>();
    teacherAttendance.forEach((r) => {
      if (r.dateKey === teacherDateKey) map.set(r.teacherId, r);
    });
    return map;
  }, [teacherAttendance, teacherDateKey]);

  const teacherReportRows = useMemo(
    () => Phase4Analytics.buildTeacherAttendanceReport(activeTeachers, teacherAttendance, teacherReportMonth || undefined),
    [activeTeachers, teacherAttendance, teacherReportMonth]
  );

  if (!school) {
    return (
      <div className="card">
        <h2>{t(lang, "attendance")}</h2>
        <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
          {lang === "hi" ? "कृपया पहले एक स्कूल चुनें।" : "Select or join a campus first to view attendance."}
        </p>
      </div>
    );
  }

  if (isParent || isStudent) {
    const childStats = Phase4Analytics.computeStatsFromStatuses(attendance.map((a) => a.status));
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <div>
            <h2 style={{ margin: 0 }}>
              {isStudent
                ? lang === "hi"
                  ? "मेरी उपस्थिति रिकॉर्ड (केवल पढ़ने योग्य)"
                  : "My Attendance Record (Read-Only)"
                : lang === "hi"
                ? "बच्चे की उपस्थिति (केवल पढ़ने योग्य)"
                : "Linked Child Attendance (Read-Only)"}
            </h2>
            <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
              {school.schoolName} • {students.map((s) => `${s.fullName} (${s.className}-${s.section})`).join(", ") || (isStudent ? "My Profile" : "Linked Student")}
            </p>
          </div>
          <button type="button" className="btn btn-sm" onClick={() => setQrVerifyOpen(true)}>
            <QrCode size={14} /> {t(lang, "verifyQrPass")}
          </button>
        </div>
        <QrPassVerifyModal
          open={qrVerifyOpen}
          onClose={() => setQrVerifyOpen(false)}
          school={school}
          students={students}
          receipts={[]}
        />
        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">Attendance %</span>
            <span className="kpi-value">{childStats.percentage}%</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Present + Late</span>
            <span className="kpi-value">{childStats.presentCount + childStats.lateCount}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Absent / Leave</span>
            <span className="kpi-value">
              {childStats.absentCount} / {childStats.leaveCount}
            </span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Total Sessions Marked</span>
            <span className="kpi-value">{childStats.totalDays}</span>
          </div>
        </div>
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Attendance History</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Session</th>
                  <th>Student</th>
                  <th>Status</th>
                  <th>Remarks</th>
                  <th>Marked By</th>
                </tr>
              </thead>
              <tbody>
                {attendance.length === 0 ? (
                  <tr>
                    <td colSpan={6} style={{ color: "var(--text-muted)" }}>
                      No attendance records available yet.
                    </td>
                  </tr>
                ) : (
                  [...attendance]
                    .sort((a, b) => b.dateKey.localeCompare(a.dateKey))
                    .map((rec) => (
                      <tr key={rec.id}>
                        <td>{rec.dateKey}</td>
                        <td>{rec.session || "DAILY"}</td>
                        <td>
                          <strong>{rec.studentName}</strong>
                          <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                            {rec.className}-{rec.section}
                          </div>
                        </td>
                        <td>
                          <span className={`badge ${statusBadgeClass(rec.status)}`}>{rec.status}</span>
                        </td>
                        <td>{rec.remarks || "—"}</td>
                        <td>{rec.markedByName}</td>
                      </tr>
                    ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    );
  }

  if (!canMarkStudents && !canViewTeacherTab) {
    return (
      <div className="card">
        <h2 style={{ marginTop: 0 }}>Access restricted: Attendance Operations</h2>
        <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
          Attendance marking and reporting are restricted to Teachers, Principals, and School Admins.
        </p>
      </div>
    );
  }

  const handleMarkAllPresent = () => {
    const updated = { ...draftStatuses };
    filteredStudents.forEach((s) => {
      updated[s.id] = "PRESENT";
    });
    setDraftStatuses(updated);
    setFeedback(`Marked ${filteredStudents.length} student(s) as PRESENT in draft. Click Save Batch Attendance to persist.`);
  };

  const handleSaveBatch = async () => {
    setLocalError(null);
    setFeedback(null);
    const entries = filteredStudents
      .filter((s) => Boolean(draftStatuses[s.id]))
      .map((s) => ({
        student: s,
        status: draftStatuses[s.id],
        remarks: draftRemarks[s.id] || null,
      }));
    if (entries.length === 0) {
      setLocalError("Please mark status for at least one student before saving.");
      return;
    }
    setSaving(true);
    try {
      const saved = await onSaveBatchStudentAttendance(entries, {
        dateKey,
        session,
        academicYearId: resolvedYearId,
        academicYearName: resolvedYearName,
        markedByRole: activeRole,
      });
      setFeedback(`Saved attendance for ${saved} student(s) on ${dateKey} (${session}).`);
    } catch (e) {
      setLocalError((e as Error).message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 12 }}>
        <div>
          <h2 style={{ margin: 0 }}>{t(lang, "attendance")}</h2>
          <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
            {school.schoolName} • {resolvedYearName} • Role: {activeRole}
          </div>
        </div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
          <button type="button" className="btn btn-sm" onClick={() => setQrVerifyOpen(true)}>
            <QrCode size={14} /> {t(lang, "verifyQrPass")}
          </button>
          <div className="tabs" role="tablist" aria-label="Attendance Workspace Tabs" style={{ borderBottom: "none", paddingBottom: 0 }}>
          {canMarkStudents && (
            <button
              type="button"
              role="tab"
              aria-selected={tab === "STUDENT_MARK"}
              className={`tab-btn ${tab === "STUDENT_MARK" ? "active" : ""}`}
              onClick={() => setTab("STUDENT_MARK")}
            >
              <CalendarCheck size={14} style={{ marginRight: 5 }} />
              {t(lang, "studentAttendance")}
            </button>
          )}
          {Phase4Permissions.canViewStudentAttendanceReports(activeRole) && (
            <button
              type="button"
              role="tab"
              aria-selected={tab === "REPORTS"}
              className={`tab-btn ${tab === "REPORTS" ? "active" : ""}`}
              onClick={() => setTab("REPORTS")}
            >
              {t(lang, "attendanceReports")}
            </button>
          )}
          {canViewTeacherTab && (
            <button
              type="button"
              role="tab"
              aria-selected={tab === "TEACHER"}
              className={`tab-btn ${tab === "TEACHER" ? "active" : ""}`}
              onClick={() => setTab("TEACHER")}
            >
              <Users size={14} style={{ marginRight: 5 }} />
              {t(lang, "teacherAttendance")}
            </button>
          )}
          </div>
        </div>
      </div>

      {feedback && (
        <div className="banner banner-info" role="status">
          <span>{feedback}</span>
          <button type="button" className="btn btn-sm" onClick={() => setFeedback(null)}>
            Dismiss
          </button>
        </div>
      )}
      {localError && (
        <div className="banner banner-error" role="alert">
          <span>{localError}</span>
          <button type="button" className="btn btn-sm" onClick={() => setLocalError(null)}>
            Dismiss
          </button>
        </div>
      )}

      {tab === "STUDENT_MARK" && canMarkStudents && (
        <>
          <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            <div className="grid-3">
              <div className="field">
                <label>Academic Year</label>
                <select
                  className="select"
                  value={resolvedYearId}
                  onChange={(e) => setSelectedYearId(e.target.value)}
                >
                  {activeYears.length === 0 ? (
                    <option value="default">{school.academicYear}</option>
                  ) : (
                    activeYears.map((y) => (
                      <option key={y.id} value={y.id}>
                        {y.name} {y.isCurrent ? "(Current)" : ""}
                      </option>
                    ))
                  )}
                </select>
              </div>
              <div className="field">
                <label>Class</label>
                <select
                  className="select"
                  value={selectedClassName}
                  onChange={(e) => {
                    setSelectedClassName(e.target.value);
                    setSelectedSection("ALL");
                  }}
                >
                  <option value="ALL">All Accessible Classes</option>
                  {availableClassNames.map((cn) => (
                    <option key={cn} value={cn}>
                      {cn}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Section</label>
                <select
                  className="select"
                  value={selectedSection}
                  onChange={(e) => setSelectedSection(e.target.value)}
                >
                  <option value="ALL">All Sections</option>
                  {availableSections.map((sec) => (
                    <option key={sec} value={sec}>
                      Section {sec}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Attendance Date</label>
                <input
                  type="date"
                  className="input"
                  value={dateKey}
                  onChange={(e) => setDateKey(e.target.value)}
                />
              </div>
              <div className="field">
                <label>Session</label>
                <select
                  className="select"
                  value={session}
                  onChange={(e) => setSession(e.target.value as AttendanceSession)}
                >
                  <option value="DAILY">DAILY (Full Day)</option>
                  <option value="MORNING">MORNING</option>
                  <option value="AFTERNOON">AFTERNOON</option>
                </select>
              </div>
              <div className="field" style={{ justifyContent: "flex-end" }}>
                <label>Batch Actions</label>
                <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={filteredStudents.length === 0 || saving}
                    onClick={handleMarkAllPresent}
                  >
                    <CheckCheck size={15} /> Mark All Present
                  </button>
                  <button
                    type="button"
                    className="btn btn-primary"
                    disabled={filteredStudents.length === 0 || saving}
                    onClick={handleSaveBatch}
                  >
                    <Save size={15} /> {saving ? "Saving..." : `Save Batch (${filteredStudents.length})`}
                  </button>
                </div>
              </div>
            </div>

            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              <span className="badge badge-success">Present: {dayCounts.present}</span>
              <span className="badge badge-danger">Absent: {dayCounts.absent}</span>
              <span className="badge badge-warn">Late: {dayCounts.late}</span>
              <span className="badge badge-primary">Leave: {dayCounts.leave}</span>
              <span className="badge">Unmarked: {dayCounts.unmarked}</span>
            </div>
          </div>

          <div className="card">
            {activeRole === "TEACHER" && scopedStudents.length === 0 && (
              <div className="banner" style={{ marginBottom: 12 }}>
                No students match your assigned classes. Ask your School Admin to assign classes to your teacher profile.
              </div>
            )}
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Student</th>
                    <th>Class</th>
                    <th>Saved Status</th>
                    <th>Mark Status ({dateKey} • {session})</th>
                    <th>Remarks</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredStudents.length === 0 ? (
                    <tr>
                      <td colSpan={5} style={{ color: "var(--text-muted)" }}>
                        No active students found for the selected filters.
                      </td>
                    </tr>
                  ) : (
                    filteredStudents.map((stu) => {
                      const saved = existingStudentMap.get(stu.id);
                      const draftStatus = draftStatuses[stu.id];
                      return (
                        <tr key={stu.id}>
                          <td>
                            <strong>{stu.fullName}</strong>
                            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                              {stu.admissionNo} • Roll #{stu.rollNumber}
                            </div>
                          </td>
                          <td>
                            {stu.className}-{stu.section}
                          </td>
                          <td>
                            <span className={`badge ${statusBadgeClass(saved?.status)}`}>
                              {saved?.status || "UNMARKED"}
                            </span>
                          </td>
                          <td>
                            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                              {(["PRESENT", "ABSENT", "LATE", "LEAVE"] as const).map((st) => (
                                <button
                                  key={st}
                                  type="button"
                                  className={`btn btn-sm ${draftStatus === st ? "btn-primary" : ""}`}
                                  onClick={() =>
                                    setDraftStatuses((prev) => ({ ...prev, [stu.id]: st }))
                                  }
                                >
                                  {st}
                                </button>
                              ))}
                            </div>
                          </td>
                          <td>
                            <input
                              className="input"
                              style={{ minWidth: 150 }}
                              placeholder="Optional note"
                              value={draftRemarks[stu.id] || ""}
                              onChange={(e) =>
                                setDraftRemarks((prev) => ({ ...prev, [stu.id]: e.target.value }))
                              }
                            />
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}

      {tab === "REPORTS" && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-end", flexWrap: "wrap", gap: 12 }}>
            <div style={{ display: "flex", gap: 12, flexWrap: "wrap" }}>
              <div className="field">
                <label>Month Filter (YYYY-MM)</label>
                <input
                  type="month"
                  className="input"
                  value={reportMonth}
                  onChange={(e) => setReportMonth(e.target.value)}
                />
              </div>
              <div className="field">
                <label>Class Filter</label>
                <select
                  className="select"
                  value={reportClassFilter}
                  onChange={(e) => setReportClassFilter(e.target.value)}
                >
                  <option value="ALL">All Classes</option>
                  {availableClassNames.map((cn) => (
                    <option key={cn} value={cn}>
                      {cn}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field" style={{ justifyContent: "flex-end" }}>
                <button type="button" className="btn btn-sm" onClick={() => setReportMonth("")}>
                  All Dates
                </button>
              </div>
            </div>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() =>
                downloadCsv(
                  `attendance_report_${reportMonth || "all"}.csv`,
                  Phase4Analytics.buildAttendanceReportCsv(studentReportRows)
                )
              }
            >
              <Download size={15} /> {t(lang, "exportCsv")}
            </button>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Class & Section Attendance Summary</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Class-Section</th>
                    <th>Students Marked</th>
                    <th>Present</th>
                    <th>Absent</th>
                    <th>Late</th>
                    <th>Leave</th>
                    <th>Attendance %</th>
                  </tr>
                </thead>
                <tbody>
                  {classReportRows.length === 0 ? (
                    <tr>
                      <td colSpan={7} style={{ color: "var(--text-muted)" }}>
                        No attendance records match this period.
                      </td>
                    </tr>
                  ) : (
                    classReportRows.map((row) => (
                      <tr key={`${row.className}-${row.section}`}>
                        <td>
                          <strong>
                            {row.className}-{row.section}
                          </strong>
                        </td>
                        <td>{row.studentCount}</td>
                        <td>{row.stats.presentCount}</td>
                        <td>{row.stats.absentCount}</td>
                        <td>{row.stats.lateCount}</td>
                        <td>{row.stats.leaveCount}</td>
                        <td>
                          <span className="badge badge-primary">{row.stats.percentage}%</span>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Student-Wise Attendance Report</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Student</th>
                    <th>Class</th>
                    <th>Sessions</th>
                    <th>Present</th>
                    <th>Absent</th>
                    <th>Late</th>
                    <th>Leave</th>
                    <th>Percentage</th>
                  </tr>
                </thead>
                <tbody>
                  {studentReportRows.map((row) => (
                    <tr key={row.studentId}>
                      <td>
                        <strong>{row.studentName}</strong>
                        <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{row.admissionNo}</div>
                      </td>
                      <td>
                        {row.className}-{row.section}
                      </td>
                      <td>{row.stats.totalDays}</td>
                      <td>{row.stats.presentCount}</td>
                      <td>{row.stats.absentCount}</td>
                      <td>{row.stats.lateCount}</td>
                      <td>{row.stats.leaveCount}</td>
                      <td>
                        <span className="badge badge-success">{row.stats.percentage}%</span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {tab === "TEACHER" && canViewTeacherTab && (
        <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          {canManageTeachers ? (
            <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
                <div>
                  <h3 style={{ margin: 0 }}>Daily Teacher Attendance Register</h3>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    Only School Owner, Admin, or Principal can mark or correct teacher attendance.
                  </div>
                </div>
                <input
                  type="date"
                  className="input"
                  style={{ maxWidth: 180 }}
                  value={teacherDateKey}
                  onChange={(e) => setTeacherDateKey(e.target.value)}
                />
              </div>

              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Teacher</th>
                      <th>Current ({teacherDateKey})</th>
                      <th>Mark / Correct Status</th>
                      <th>Check-In & Remarks</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {activeTeachers.length === 0 ? (
                      <tr>
                        <td colSpan={5} style={{ color: "var(--text-muted)" }}>
                          No active teachers registered yet.
                        </td>
                      </tr>
                    ) : (
                      activeTeachers.map((tc) => {
                        const existing = teacherDayMap.get(tc.id) || null;
                        const draft = teacherDrafts[tc.id] || {
                          status: existing?.status || "PRESENT",
                          checkInTime: existing?.checkInTime || "08:30",
                          remarks: existing?.remarks || "",
                        };
                        return (
                          <tr key={tc.id}>
                            <td>
                              <strong>{tc.fullName}</strong>
                              <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                                {tc.employeeCode} • {tc.department}
                              </div>
                            </td>
                            <td>
                              <span className={`badge ${statusBadgeClass(existing?.status)}`}>
                                {existing?.status || "UNMARKED"}
                              </span>
                              {existing?.checkInTime && (
                                <div style={{ fontSize: 11, color: "var(--text-muted)" }}>
                                  In: {existing.checkInTime}
                                </div>
                              )}
                            </td>
                            <td>
                              <div style={{ display: "flex", gap: 5, flexWrap: "wrap" }}>
                                {(["PRESENT", "ABSENT", "LATE", "LEAVE"] as const).map((st) => (
                                  <button
                                    key={st}
                                    type="button"
                                    className={`btn btn-sm ${draft.status === st ? "btn-primary" : ""}`}
                                    onClick={() =>
                                      setTeacherDrafts((prev) => ({
                                        ...prev,
                                        [tc.id]: { ...draft, status: st },
                                      }))
                                    }
                                  >
                                    {st}
                                  </button>
                                ))}
                              </div>
                            </td>
                            <td>
                              <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                                <input
                                  type="time"
                                  className="input"
                                  style={{ width: 120 }}
                                  value={draft.checkInTime}
                                  onChange={(e) =>
                                    setTeacherDrafts((prev) => ({
                                      ...prev,
                                      [tc.id]: { ...draft, checkInTime: e.target.value },
                                    }))
                                  }
                                />
                                <input
                                  className="input"
                                  style={{ width: 140 }}
                                  placeholder="Remarks"
                                  value={draft.remarks}
                                  onChange={(e) =>
                                    setTeacherDrafts((prev) => ({
                                      ...prev,
                                      [tc.id]: { ...draft, remarks: e.target.value },
                                    }))
                                  }
                                />
                              </div>
                            </td>
                            <td>
                              <button
                                type="button"
                                className="btn btn-primary btn-sm"
                                onClick={async () => {
                                  setLocalError(null);
                                  setFeedback(null);
                                  try {
                                    await onMarkOrCorrectTeacherAttendance(
                                      tc,
                                      {
                                        dateKey: teacherDateKey,
                                        status: draft.status,
                                        checkInTime: draft.checkInTime,
                                        remarks: draft.remarks,
                                        academicYearId: resolvedYearId,
                                        academicYearName: resolvedYearName,
                                      },
                                      existing
                                    );
                                    setFeedback(`Saved teacher attendance for ${tc.fullName} (${teacherDateKey}).`);
                                  } catch (e) {
                                    setLocalError((e as Error).message);
                                  }
                                }}
                              >
                                {existing ? "Correct" : "Mark"}
                              </button>
                            </td>
                          </tr>
                        );
                      })
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          ) : (
            <div className="banner banner-info">
              <span>
                My Teacher Attendance (Read-Only): Teachers can view their attendance history and monthly percentage, but cannot modify or delete records.
              </span>
            </div>
          )}

          <div className="card">
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10, marginBottom: 12 }}>
              <h3 style={{ margin: 0 }}>
                {canManageTeachers ? "Teacher Monthly Attendance Summary" : "My Monthly Attendance Summary"}
              </h3>
              <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
                <input
                  type="month"
                  className="input"
                  value={teacherReportMonth}
                  onChange={(e) => setTeacherReportMonth(e.target.value)}
                />
                <button type="button" className="btn btn-sm" onClick={() => setTeacherReportMonth("")}>
                  All Dates
                </button>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Teacher</th>
                    <th>Department</th>
                    <th>Days</th>
                    <th>Present</th>
                    <th>Absent</th>
                    <th>Late</th>
                    <th>Leave</th>
                    <th>Attendance %</th>
                  </tr>
                </thead>
                <tbody>
                  {teacherReportRows.map((row) => (
                    <tr key={row.teacherId}>
                      <td>
                        <strong>{row.teacherName}</strong>
                        <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{row.employeeCode}</div>
                      </td>
                      <td>{row.department}</td>
                      <td>{row.stats.totalDays}</td>
                      <td>{row.stats.presentCount}</td>
                      <td>{row.stats.absentCount}</td>
                      <td>{row.stats.lateCount}</td>
                      <td>{row.stats.leaveCount}</td>
                      <td>
                        <span className="badge badge-primary">{row.stats.percentage}%</span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {!canManageTeachers && (
            <div className="card">
              <h3 style={{ marginTop: 0 }}>My Attendance Log</h3>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Status</th>
                      <th>Check-In</th>
                      <th>Remarks</th>
                      <th>Marked By</th>
                    </tr>
                  </thead>
                  <tbody>
                    {teacherAttendance.length === 0 ? (
                      <tr>
                        <td colSpan={5} style={{ color: "var(--text-muted)" }}>
                          No teacher attendance logs recorded yet.
                        </td>
                      </tr>
                    ) : (
                      [...teacherAttendance]
                        .sort((a, b) => b.dateKey.localeCompare(a.dateKey))
                        .map((rec) => (
                          <tr key={rec.id}>
                            <td>{rec.dateKey}</td>
                            <td>
                              <span className={`badge ${statusBadgeClass(rec.status)}`}>{rec.status}</span>
                            </td>
                            <td>{rec.checkInTime || "—"}</td>
                            <td>{rec.remarks || "—"}</td>
                            <td>{rec.correctedByName || rec.markedByName}</td>
                          </tr>
                        ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}
      <QrPassVerifyModal
        open={qrVerifyOpen}
        onClose={() => setQrVerifyOpen(false)}
        school={school}
        students={students}
        receipts={[]}
      />
    </div>
  );
};
