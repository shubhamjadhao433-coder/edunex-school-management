import React, { useMemo, useState } from "react";
import {
  Award,
  BookOpenCheck,
  CalendarDays,
  CheckCircle2,
  Clock,
  MessageSquare,
  Plus,
  Send,
  Upload,
} from "lucide-react";
import { t, type AppLang } from "../i18n/strings";
import {
  Phase4bHelpers,
  type AcademicCalendarEvent,
  type AssignmentSubmission,
  type ExamResult,
  type ExamSchedule,
  type HomeworkAssignment,
  type School,
  type SchoolMembership,
  type Student,
  type TeacherMessage,
  type TimetableEntry,
  type UserRole,
} from "../types/edunex";

export type Phase4bPortalSection =
  | "HOMEWORK"
  | "EXAMINATIONS"
  | "TIMETABLE"
  | "CALENDAR"
  | "MESSAGES";

interface Phase4bPortalsPageProps {
  section: Phase4bPortalSection;
  lang: AppLang;
  school: School | null;
  activeRole: UserRole;
  currentUid: string;
  students: Student[];
  members: SchoolMembership[];
  homeworkAssignments: HomeworkAssignment[];
  assignmentSubmissions: AssignmentSubmission[];
  exams: ExamSchedule[];
  examResults: ExamResult[];
  timetable: TimetableEntry[];
  calendarEvents: AcademicCalendarEvent[];
  messages: TeacherMessage[];
  onSaveHomework: (input: {
    title: string;
    description: string;
    className: string;
    section: string;
    subject: string;
    dueDate: string;
    maxMarks: number;
  }) => Promise<void>;
  onSubmitHomework: (
    assignment: HomeworkAssignment,
    student: Student,
    submissionNote: string,
    attachmentName?: string
  ) => Promise<void>;
  onGradeSubmission: (submissionId: string, marksObtained: number, feedback: string) => Promise<void>;
  onSaveExamSchedule: (input: {
    examName: string;
    className: string;
    section: string;
    subject: string;
    examDate: string;
    startTime: string;
    endTime: string;
    room: string;
    maxMarks: number;
    passingMarks: number;
  }) => Promise<void>;
  onSaveExamResult: (
    exam: ExamSchedule,
    student: Student,
    marksObtained: number,
    remarks: string
  ) => Promise<void>;
  onSaveTimetableEntry: (
    input: Omit<TimetableEntry, "id" | "schoolId" | "schoolOwnerId" | "accessibleUids">
  ) => Promise<void>;
  onSaveCalendarEvent: (
    input: Omit<AcademicCalendarEvent, "id" | "schoolId" | "schoolOwnerId" | "accessibleUids">
  ) => Promise<void>;
  onSendMessage: (input: {
    recipientUid: string;
    recipientName: string;
    student?: Student | null;
    body: string;
  }) => Promise<void>;
}

const LEADERSHIP_ROLES: Set<UserRole> = new Set([
  "SUPER_ADMIN",
  "SCHOOL_OWNER",
  "SCHOOL_ADMIN",
  "COLLEGE_ADMIN",
  "PRINCIPAL",
]);

const DAYS = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];

export const Phase4bPortalsPage: React.FC<Phase4bPortalsPageProps> = ({
  section,
  lang,
  school,
  activeRole,
  currentUid,
  students,
  members,
  homeworkAssignments,
  assignmentSubmissions,
  exams,
  examResults,
  timetable,
  calendarEvents,
  messages,
  onSaveHomework,
  onSubmitHomework,
  onGradeSubmission,
  onSaveExamSchedule,
  onSaveExamResult,
  onSaveTimetableEntry,
  onSaveCalendarEvent,
  onSendMessage,
}) => {
  const isLeadership = LEADERSHIP_ROLES.has(activeRole);
  const canTeachOrAdmin = isLeadership || activeRole === "TEACHER";
  const isStudent = activeRole === "STUDENT";
  const isParent = activeRole === "PARENT";
  const today = new Date().toISOString().slice(0, 10);

  const [err, setErr] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  // Homework state
  const [hwForm, setHwForm] = useState({
    title: "",
    description: "",
    className: students[0]?.className || "Class 8",
    section: students[0]?.section || "A",
    subject: "Mathematics",
    dueDate: today,
    maxMarks: "20",
  });
  const [submittingHw, setSubmittingHw] = useState<HomeworkAssignment | null>(null);
  const [submitNote, setSubmitNote] = useState("");
  const [submitFile, setSubmitFile] = useState("");
  const [gradingSub, setGradingSub] = useState<AssignmentSubmission | null>(null);
  const [gradeMarks, setGradeMarks] = useState("18");
  const [gradeFeedback, setGradeFeedback] = useState("");

  // Exams state
  const [examTab, setExamTab] = useState<"SCHEDULE" | "RESULTS">("SCHEDULE");
  const [examForm, setExamForm] = useState({
    examName: "Unit Test 1",
    className: students[0]?.className || "Class 8",
    section: "A",
    subject: "Mathematics",
    examDate: today,
    startTime: "09:00",
    endTime: "12:00",
    room: "Hall A",
    maxMarks: "100",
    passingMarks: "35",
  });
  const [marksTargetExam, setMarksTargetExam] = useState<ExamSchedule | null>(null);
  const [marksStudentId, setMarksStudentId] = useState(students[0]?.id || "");
  const [marksValue, setMarksValue] = useState("85");
  const [marksRemarks, setMarksRemarks] = useState("Good performance");

  // Timetable state
  const [selectedDay, setSelectedDay] = useState("MONDAY");
  const [ttClassFilter, setTtClassFilter] = useState("ALL");
  const [ttForm, setTtForm] = useState({
    dayOfWeek: "MONDAY",
    periodLabel: "Period 1",
    startTime: "09:00",
    endTime: "09:45",
    className: students[0]?.className || "Class 8",
    section: "A",
    subject: "Mathematics",
    teacherName: "",
    room: "101",
  });

  // Calendar state
  const [calFilter, setCalFilter] = useState<"ALL" | "EVENT" | "HOLIDAY" | "EXAM" | "MEETING">("ALL");
  const [calForm, setCalForm] = useState({
    title: "",
    eventDate: today,
    category: "EVENT" as AcademicCalendarEvent["category"],
    description: "",
  });

  // Messages state
  const verifiedRecipients = useMemo(() => {
    const activeMembers = members.filter((m) => m.status === "ACTIVE" && m.memberUid !== currentUid);
    if (isParent || isStudent) {
      return activeMembers.filter((m) =>
        ["TEACHER", "PRINCIPAL", "SCHOOL_ADMIN", "COLLEGE_ADMIN", "SCHOOL_OWNER"].includes(m.role)
      );
    }
    return activeMembers;
  }, [members, currentUid, isParent, isStudent]);

  const [msgRecipientUid, setMsgRecipientUid] = useState("");
  const [msgStudentId, setMsgStudentId] = useState("");
  const [msgBody, setMsgBody] = useState("");

  const visibleStudents = useMemo(() => {
    if (isStudent) return students.filter((s) => !s.studentUid || s.studentUid === currentUid);
    return students.filter((s) => !s.archived);
  }, [students, isStudent, currentUid]);

  const myStudent = visibleStudents[0] || null;

  if (!school) {
    return (
      <div className="card">
        <p style={{ margin: 0, color: "var(--text-muted)" }}>
          Select or join a verified school or college workspace first.
        </p>
      </div>
    );
  }

  const runAction = async (fn: () => Promise<void>, successText?: string) => {
    setErr(null);
    setInfo(null);
    try {
      await fn();
      if (successText) setInfo(successText);
    } catch (e) {
      setErr((e as Error).message);
    }
  };

  if (section === "HOMEWORK") {
    const visibleHw = homeworkAssignments.filter((hw) => {
      if (canTeachOrAdmin) return true;
      return visibleStudents.some(
        (s) =>
          s.className.trim().toLowerCase() === hw.className.trim().toLowerCase() &&
          (!hw.section || s.section.trim().toLowerCase() === hw.section.trim().toLowerCase())
      );
    });

    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        {err && <div className="banner banner-error">{err}</div>}
        {info && <div className="banner banner-info">{info}</div>}

        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <BookOpenCheck size={20} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{t(lang, "homework")}</h2>
          </div>
          <span className="badge badge-primary">
            {visibleHw.length} Assignments • {assignmentSubmissions.length} Submissions
          </span>
        </div>

        {canTeachOrAdmin && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Assign Homework</h3>
            <form
              className="grid-3"
              onSubmit={(e) => {
                e.preventDefault();
                runAction(async () => {
                  await onSaveHomework({
                    ...hwForm,
                    maxMarks: Number(hwForm.maxMarks) || 20,
                  });
                  setHwForm({ ...hwForm, title: "", description: "" });
                }, "Homework assignment published.");
              }}
            >
              <input
                className="input"
                required
                placeholder="Assignment Title *"
                value={hwForm.title}
                onChange={(e) => setHwForm({ ...hwForm, title: e.target.value })}
              />
              <input
                className="input"
                required
                placeholder="Subject *"
                value={hwForm.subject}
                onChange={(e) => setHwForm({ ...hwForm, subject: e.target.value })}
              />
              <input
                className="input"
                required
                placeholder="Class / Course *"
                value={hwForm.className}
                onChange={(e) => setHwForm({ ...hwForm, className: e.target.value })}
              />
              <input
                className="input"
                placeholder="Section"
                value={hwForm.section}
                onChange={(e) => setHwForm({ ...hwForm, section: e.target.value.toUpperCase() })}
              />
              <input
                type="date"
                className="input"
                required
                value={hwForm.dueDate}
                onChange={(e) => setHwForm({ ...hwForm, dueDate: e.target.value })}
              />
              <input
                type="number"
                className="input"
                placeholder="Max Marks"
                value={hwForm.maxMarks}
                onChange={(e) => setHwForm({ ...hwForm, maxMarks: e.target.value })}
              />
              <input
                className="input"
                style={{ gridColumn: "1 / -1" }}
                placeholder="Instructions & syllabus reference"
                value={hwForm.description}
                onChange={(e) => setHwForm({ ...hwForm, description: e.target.value })}
              />
              <button type="submit" className="btn btn-primary">
                <Plus size={14} /> Publish Assignment
              </button>
            </form>
          </div>
        )}

        <div className="card" style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <h3 style={{ margin: 0 }}>Homework Feed</h3>
          {visibleHw.length === 0 ? (
            <p style={{ margin: 0, color: "var(--text-muted)" }}>No homework assignments published yet.</p>
          ) : (
            visibleHw.map((hw) => {
              const subs = assignmentSubmissions.filter((s) => s.assignmentId === hw.id);
              const mySub = myStudent ? subs.find((s) => s.studentId === myStudent.id) : undefined;
              return (
                <div
                  key={hw.id}
                  style={{
                    padding: 14,
                    borderRadius: 12,
                    border: "1px solid var(--border)",
                    display: "flex",
                    flexDirection: "column",
                    gap: 8,
                  }}
                >
                  <div style={{ display: "flex", justifyContent: "space-between", flexWrap: "wrap", gap: 8 }}>
                    <div>
                      <strong>{hw.title}</strong>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                        {hw.subject} • {hw.className}-{hw.section} • By {hw.teacherName} • Due {hw.dueDate}
                      </div>
                    </div>
                    <div style={{ display: "flex", gap: 6, alignItems: "center" }}>
                      <span className="badge badge-primary">Max {hw.maxMarks} marks</span>
                      {mySub && (
                        <span className={`badge ${mySub.status === "GRADED" ? "badge-success" : "badge-warn"}`}>
                          {mySub.status}
                          {mySub.marksObtained != null ? ` (${mySub.marksObtained}/${hw.maxMarks})` : ""}
                        </span>
                      )}
                    </div>
                  </div>
                  {hw.description && <p style={{ margin: 0, fontSize: 13 }}>{hw.description}</p>}

                  {isStudent && myStudent && (
                    <div>
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        onClick={() => {
                          setSubmittingHw(hw);
                          setSubmitNote(mySub?.submissionNote || "");
                          setSubmitFile(mySub?.attachmentName || "");
                        }}
                      >
                        <Upload size={13} /> {mySub ? "Resubmit Work" : "Submit Work"}
                      </button>
                      {mySub?.teacherFeedback && (
                        <div style={{ fontSize: 12, color: "var(--teal)", marginTop: 4 }}>
                          Feedback: {mySub.teacherFeedback}
                        </div>
                      )}
                    </div>
                  )}

                  {canTeachOrAdmin && subs.length > 0 && (
                    <div style={{ display: "flex", flexDirection: "column", gap: 6, marginTop: 4 }}>
                      <strong style={{ fontSize: 12 }}>Submissions ({subs.length})</strong>
                      {subs.map((sub) => (
                        <div
                          key={sub.id}
                          style={{
                            padding: 8,
                            borderRadius: 8,
                            background: "var(--surface-alt)",
                            display: "flex",
                            justifyContent: "space-between",
                            alignItems: "center",
                            flexWrap: "wrap",
                            gap: 8,
                          }}
                        >
                          <div style={{ fontSize: 13 }}>
                            <strong>{sub.studentName}</strong> — {sub.submissionNote}{" "}
                            {sub.attachmentName && <span className="badge">{sub.attachmentName}</span>}
                          </div>
                          <div style={{ display: "flex", gap: 6, alignItems: "center" }}>
                            <span className={`badge ${sub.status === "GRADED" ? "badge-success" : "badge-warn"}`}>
                              {sub.status}
                              {sub.marksObtained != null ? `: ${sub.marksObtained}/${hw.maxMarks}` : ""}
                            </span>
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() => {
                                setGradingSub(sub);
                                setGradeMarks(String(sub.marksObtained ?? hw.maxMarks));
                                setGradeFeedback(sub.teacherFeedback || "");
                              }}
                            >
                              Grade
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              );
            })
          )}
        </div>

        {submittingHw && myStudent && (
          <div className="modal-backdrop">
            <div className="modal-card">
              <h3 style={{ marginTop: 0 }}>Submit Homework: {submittingHw.title}</h3>
              <form
                style={{ display: "flex", flexDirection: "column", gap: 10 }}
                onSubmit={(e) => {
                  e.preventDefault();
                  runAction(async () => {
                    await onSubmitHomework(submittingHw, myStudent, submitNote, submitFile || undefined);
                    setSubmittingHw(null);
                  }, "Homework submitted.");
                }}
              >
                <textarea
                  className="textarea"
                  required
                  rows={4}
                  placeholder="Write your answer summary or solution link"
                  value={submitNote}
                  onChange={(e) => setSubmitNote(e.target.value)}
                />
                <input
                  className="input"
                  placeholder="Attachment filename (optional, e.g. worksheet_sol.pdf)"
                  value={submitFile}
                  onChange={(e) => setSubmitFile(e.target.value)}
                />
                <div style={{ display: "flex", gap: 8 }}>
                  <button type="submit" className="btn btn-primary">
                    Submit Work
                  </button>
                  <button type="button" className="btn" onClick={() => setSubmittingHw(null)}>
                    {t(lang, "cancel")}
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}

        {gradingSub && (
          <div className="modal-backdrop">
            <div className="modal-card">
              <h3 style={{ marginTop: 0 }}>Grade Submission: {gradingSub.studentName}</h3>
              <form
                style={{ display: "flex", flexDirection: "column", gap: 10 }}
                onSubmit={(e) => {
                  e.preventDefault();
                  runAction(async () => {
                    await onGradeSubmission(gradingSub.id, Number(gradeMarks) || 0, gradeFeedback);
                    setGradingSub(null);
                  }, "Submission graded.");
                }}
              >
                <input
                  type="number"
                  className="input"
                  required
                  placeholder="Marks Obtained"
                  value={gradeMarks}
                  onChange={(e) => setGradeMarks(e.target.value)}
                />
                <textarea
                  className="textarea"
                  rows={3}
                  placeholder="Teacher Feedback"
                  value={gradeFeedback}
                  onChange={(e) => setGradeFeedback(e.target.value)}
                />
                <div style={{ display: "flex", gap: 8 }}>
                  <button type="submit" className="btn btn-primary">
                    Save Grade
                  </button>
                  <button type="button" className="btn" onClick={() => setGradingSub(null)}>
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

  if (section === "EXAMINATIONS") {
    const gradePreview = marksTargetExam
      ? Phase4bHelpers.computeResultGrade(Number(marksValue) || 0, marksTargetExam.maxMarks)
      : { percentage: 0, grade: "N/A" };

    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        {err && <div className="banner banner-error">{err}</div>}
        {info && <div className="banner banner-info">{info}</div>}

        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <Award size={20} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{t(lang, "examinations")}</h2>
          </div>
          <div className="tabs" style={{ borderBottom: "none", paddingBottom: 0 }}>
            <button
              type="button"
              role="tab"
              aria-selected={examTab === "SCHEDULE"}
              className={`tab-btn ${examTab === "SCHEDULE" ? "active" : ""}`}
              onClick={() => setExamTab("SCHEDULE")}
            >
              Exam Schedule ({exams.length})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={examTab === "RESULTS"}
              className={`tab-btn ${examTab === "RESULTS" ? "active" : ""}`}
              onClick={() => setExamTab("RESULTS")}
            >
              Results & Report Cards ({examResults.length})
            </button>
          </div>
        </div>

        {examTab === "SCHEDULE" && (
          <>
            {canTeachOrAdmin && (
              <div className="card">
                <h3 style={{ marginTop: 0 }}>Schedule Exam</h3>
                <form
                  className="grid-3"
                  onSubmit={(e) => {
                    e.preventDefault();
                    runAction(async () => {
                      await onSaveExamSchedule({
                        ...examForm,
                        maxMarks: Number(examForm.maxMarks) || 100,
                        passingMarks: Number(examForm.passingMarks) || 35,
                      });
                    }, "Exam scheduled and notified.");
                  }}
                >
                  <input
                    className="input"
                    required
                    placeholder="Exam Name (e.g. Mid-Term)"
                    value={examForm.examName}
                    onChange={(e) => setExamForm({ ...examForm, examName: e.target.value })}
                  />
                  <input
                    className="input"
                    required
                    placeholder="Subject"
                    value={examForm.subject}
                    onChange={(e) => setExamForm({ ...examForm, subject: e.target.value })}
                  />
                  <input
                    className="input"
                    required
                    placeholder="Class / Course"
                    value={examForm.className}
                    onChange={(e) => setExamForm({ ...examForm, className: e.target.value })}
                  />
                  <input
                    type="date"
                    className="input"
                    required
                    value={examForm.examDate}
                    onChange={(e) => setExamForm({ ...examForm, examDate: e.target.value })}
                  />
                  <input
                    className="input"
                    placeholder="Time (e.g. 09:00)"
                    value={examForm.startTime}
                    onChange={(e) => setExamForm({ ...examForm, startTime: e.target.value })}
                  />
                  <input
                    className="input"
                    placeholder="Room"
                    value={examForm.room}
                    onChange={(e) => setExamForm({ ...examForm, room: e.target.value })}
                  />
                  <input
                    type="number"
                    className="input"
                    placeholder="Max Marks"
                    value={examForm.maxMarks}
                    onChange={(e) => setExamForm({ ...examForm, maxMarks: e.target.value })}
                  />
                  <input
                    type="number"
                    className="input"
                    placeholder="Passing Marks"
                    value={examForm.passingMarks}
                    onChange={(e) => setExamForm({ ...examForm, passingMarks: e.target.value })}
                  />
                  <button type="submit" className="btn btn-primary">
                    <Plus size={14} /> Schedule Exam
                  </button>
                </form>
              </div>
            )}

            <div className="card">
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Exam</th>
                      <th>Subject & Class</th>
                      <th>Date & Time</th>
                      <th>Room</th>
                      <th>Marks</th>
                      {canTeachOrAdmin && <th>Actions</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {exams.map((ex) => (
                      <tr key={ex.id}>
                        <td>
                          <strong>{ex.examName}</strong>
                        </td>
                        <td>
                          {ex.subject} • {ex.className}-{ex.section}
                        </td>
                        <td>
                          {ex.examDate} ({ex.startTime}–{ex.endTime})
                        </td>
                        <td>{ex.room || "—"}</td>
                        <td>
                          Max {ex.maxMarks} (Pass {ex.passingMarks})
                        </td>
                        {canTeachOrAdmin && (
                          <td>
                            <button
                              type="button"
                              className="btn btn-primary btn-sm"
                              onClick={() => {
                                setMarksTargetExam(ex);
                                setMarksStudentId(students[0]?.id || "");
                              }}
                            >
                              Enter Marks
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </>
        )}

        {examTab === "RESULTS" && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Published Results & Report Cards</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Student</th>
                    <th>Exam & Subject</th>
                    <th>Score</th>
                    <th>Percentage & Grade</th>
                    <th>Remarks</th>
                  </tr>
                </thead>
                <tbody>
                  {examResults.map((res) => (
                    <tr key={res.id}>
                      <td>
                        <strong>{res.studentName}</strong>
                        <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{res.className}</div>
                      </td>
                      <td>
                        {res.examName} • {res.subject}
                      </td>
                      <td>
                        {res.marksObtained} / {res.maxMarks}
                      </td>
                      <td>
                        <span className={`badge ${res.grade === "F" ? "badge-danger" : "badge-success"}`}>
                          {res.percentage}% ({res.grade})
                        </span>
                      </td>
                      <td>{res.remarks || "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {marksTargetExam && (
          <div className="modal-backdrop">
            <div className="modal-card">
              <h3 style={{ marginTop: 0 }}>
                Enter Marks: {marksTargetExam.examName} ({marksTargetExam.subject})
              </h3>
              <form
                style={{ display: "flex", flexDirection: "column", gap: 10 }}
                onSubmit={(e) => {
                  e.preventDefault();
                  const stu = students.find((s) => s.id === (marksStudentId || students[0]?.id));
                  if (!stu) return;
                  runAction(async () => {
                    await onSaveExamResult(marksTargetExam, stu, Number(marksValue) || 0, marksRemarks);
                    setMarksTargetExam(null);
                  }, "Exam result published.");
                }}
              >
                <select
                  className="select"
                  value={marksStudentId || students[0]?.id || ""}
                  onChange={(e) => setMarksStudentId(e.target.value)}
                >
                  {students.filter((s) => !s.archived).map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.fullName} ({s.admissionNo}) — {s.className}
                    </option>
                  ))}
                </select>
                <input
                  type="number"
                  className="input"
                  required
                  min={0}
                  max={marksTargetExam.maxMarks}
                  value={marksValue}
                  onChange={(e) => setMarksValue(e.target.value)}
                />
                <div className="badge badge-primary">
                  Preview: {gradePreview.percentage}% • Grade {gradePreview.grade}
                </div>
                <input
                  className="input"
                  placeholder="Remarks"
                  value={marksRemarks}
                  onChange={(e) => setMarksRemarks(e.target.value)}
                />
                <div style={{ display: "flex", gap: 8 }}>
                  <button type="submit" className="btn btn-primary">
                    Publish Result
                  </button>
                  <button type="button" className="btn" onClick={() => setMarksTargetExam(null)}>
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

  if (section === "TIMETABLE") {
    const filteredTt = timetable.filter(
      (entry) =>
        entry.dayOfWeek === selectedDay &&
        (ttClassFilter === "ALL" || entry.className === ttClassFilter)
    );
    const classNames = Array.from(new Set(timetable.map((x) => x.className))).filter(Boolean);

    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        {err && <div className="banner banner-error">{err}</div>}
        {info && <div className="banner banner-info">{info}</div>}

        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <Clock size={20} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{t(lang, "timetable")}</h2>
          </div>
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
            {DAYS.map((d) => (
              <button
                key={d}
                type="button"
                className={`btn btn-sm ${selectedDay === d ? "btn-primary" : ""}`}
                onClick={() => setSelectedDay(d)}
              >
                {d.slice(0, 3)}
              </button>
            ))}
            <select className="select" style={{ maxWidth: 150 }} value={ttClassFilter} onChange={(e) => setTtClassFilter(e.target.value)}>
              <option value="ALL">All Classes</option>
              {classNames.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
          </div>
        </div>

        {canTeachOrAdmin && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Add Timetable Period</h3>
            <form
              className="grid-3"
              onSubmit={(e) => {
                e.preventDefault();
                runAction(async () => {
                  await onSaveTimetableEntry(ttForm);
                  setTtForm({ ...ttForm, subject: "", room: "" });
                }, "Timetable slot added.");
              }}
            >
              <select className="select" value={ttForm.dayOfWeek} onChange={(e) => setTtForm({ ...ttForm, dayOfWeek: e.target.value })}>
                {DAYS.map((d) => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>
              <input
                className="input"
                placeholder="Period (e.g. Period 1)"
                value={ttForm.periodLabel}
                onChange={(e) => setTtForm({ ...ttForm, periodLabel: e.target.value })}
              />
              <input
                className="input"
                required
                placeholder="Subject *"
                value={ttForm.subject}
                onChange={(e) => setTtForm({ ...ttForm, subject: e.target.value })}
              />
              <input
                className="input"
                required
                placeholder="Class"
                value={ttForm.className}
                onChange={(e) => setTtForm({ ...ttForm, className: e.target.value })}
              />
              <input
                className="input"
                placeholder="Teacher Name"
                value={ttForm.teacherName}
                onChange={(e) => setTtForm({ ...ttForm, teacherName: e.target.value })}
              />
              <input
                className="input"
                placeholder="Start (09:00)"
                value={ttForm.startTime}
                onChange={(e) => setTtForm({ ...ttForm, startTime: e.target.value })}
              />
              <input
                className="input"
                placeholder="End (09:45)"
                value={ttForm.endTime}
                onChange={(e) => setTtForm({ ...ttForm, endTime: e.target.value })}
              />
              <input
                className="input"
                placeholder="Room"
                value={ttForm.room}
                onChange={(e) => setTtForm({ ...ttForm, room: e.target.value })}
              />
              <button type="submit" className="btn btn-primary">
                <Plus size={14} /> Add Slot
              </button>
            </form>
          </div>
        )}

        <div className="card">
          <h3 style={{ marginTop: 0 }}>{selectedDay} Schedule</h3>
          {filteredTt.length === 0 ? (
            <p style={{ margin: 0, color: "var(--text-muted)" }}>No periods scheduled for {selectedDay}.</p>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Period</th>
                    <th>Time</th>
                    <th>Subject</th>
                    <th>Class</th>
                    <th>Faculty</th>
                    <th>Room</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredTt.map((slot) => (
                    <tr key={slot.id}>
                      <td>
                        <strong>{slot.periodLabel}</strong>
                      </td>
                      <td>
                        {slot.startTime}–{slot.endTime}
                      </td>
                      <td>{slot.subject}</td>
                      <td>
                        {slot.className}-{slot.section}
                      </td>
                      <td>{slot.teacherName || "—"}</td>
                      <td>{slot.room || "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    );
  }

  if (section === "CALENDAR") {
    const filteredEvents = calendarEvents.filter((ev) => calFilter === "ALL" || ev.category === calFilter);
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        {err && <div className="banner banner-error">{err}</div>}
        {info && <div className="banner banner-info">{info}</div>}

        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <CalendarDays size={20} color="var(--primary)" />
            <h2 style={{ margin: 0 }}>{t(lang, "calendar")}</h2>
          </div>
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
            {(["ALL", "EVENT", "HOLIDAY", "EXAM", "MEETING"] as const).map((cat) => (
              <button
                key={cat}
                type="button"
                className={`btn btn-sm ${calFilter === cat ? "btn-primary" : ""}`}
                onClick={() => setCalFilter(cat)}
              >
                {cat}
              </button>
            ))}
          </div>
        </div>

        {canTeachOrAdmin && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Add Calendar Event</h3>
            <form
              className="grid-3"
              onSubmit={(e) => {
                e.preventDefault();
                runAction(async () => {
                  await onSaveCalendarEvent(calForm);
                  setCalForm({ ...calForm, title: "", description: "" });
                }, "Calendar event added.");
              }}
            >
              <input
                className="input"
                required
                placeholder="Event Title *"
                value={calForm.title}
                onChange={(e) => setCalForm({ ...calForm, title: e.target.value })}
              />
              <input
                type="date"
                className="input"
                required
                value={calForm.eventDate}
                onChange={(e) => setCalForm({ ...calForm, eventDate: e.target.value })}
              />
              <select
                className="select"
                value={calForm.category}
                onChange={(e) =>
                  setCalForm({ ...calForm, category: e.target.value as AcademicCalendarEvent["category"] })
                }
              >
                <option value="EVENT">EVENT</option>
                <option value="HOLIDAY">HOLIDAY</option>
                <option value="EXAM">EXAM</option>
                <option value="MEETING">MEETING</option>
              </select>
              <input
                className="input"
                style={{ gridColumn: "1 / -1" }}
                placeholder="Description"
                value={calForm.description}
                onChange={(e) => setCalForm({ ...calForm, description: e.target.value })}
              />
              <button type="submit" className="btn btn-primary">
                <Plus size={14} /> Add Event
              </button>
            </form>
          </div>
        )}

        <div className="card" style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <h3 style={{ margin: 0 }}>Campus Calendar ({filteredEvents.length})</h3>
          {filteredEvents.length === 0 ? (
            <p style={{ margin: 0, color: "var(--text-muted)" }}>No academic calendar events found.</p>
          ) : (
            filteredEvents.map((ev) => (
              <div
                key={ev.id}
                style={{
                  padding: 12,
                  borderRadius: 10,
                  border: "1px solid var(--border)",
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  flexWrap: "wrap",
                  gap: 8,
                }}
              >
                <div>
                  <strong>{ev.title}</strong>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{ev.description || "Campus schedule"}</div>
                </div>
                <div style={{ display: "flex", gap: 6 }}>
                  <span className="badge badge-primary">{ev.eventDate}</span>
                  <span className="badge badge-warn">{ev.category}</span>
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    );
  }

  // MESSAGES
  const pickedRecipient =
    verifiedRecipients.find((r) => r.memberUid === msgRecipientUid) || verifiedRecipients[0] || null;
  const linkedStudent = visibleStudents.find((s) => s.id === msgStudentId) || null;

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      {err && <div className="banner banner-error">{err}</div>}
      {info && <div className="banner banner-info">{info}</div>}

      <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
          <MessageSquare size={20} color="var(--primary)" />
          <h2 style={{ margin: 0 }}>{t(lang, "messages")}</h2>
        </div>
        <span className="badge badge-success">
          <CheckCircle2 size={12} /> Verified Campus Members Only
        </span>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Send Verified Campus Message</h3>
          {verifiedRecipients.length === 0 ? (
            <p style={{ color: "var(--text-muted)", margin: 0 }}>
              No verified active campus members available yet to message.
            </p>
          ) : (
            <form
              style={{ display: "flex", flexDirection: "column", gap: 10 }}
              onSubmit={(e) => {
                e.preventDefault();
                if (!pickedRecipient) return;
                runAction(async () => {
                  await onSendMessage({
                    recipientUid: pickedRecipient.memberUid,
                    recipientName: pickedRecipient.displayName,
                    student: linkedStudent,
                    body: msgBody,
                  });
                  setMsgBody("");
                }, `Message sent to ${pickedRecipient.displayName}.`);
              }}
            >
              <div className="field">
                <label>Verified Recipient</label>
                <select
                  className="select"
                  value={pickedRecipient?.memberUid || ""}
                  onChange={(e) => setMsgRecipientUid(e.target.value)}
                >
                  {verifiedRecipients.map((m) => (
                    <option key={m.memberUid} value={m.memberUid}>
                      {m.displayName} ({m.role})
                    </option>
                  ))}
                </select>
              </div>
              {visibleStudents.length > 0 && (
                <div className="field">
                  <label>Student Context (optional)</label>
                  <select className="select" value={msgStudentId} onChange={(e) => setMsgStudentId(e.target.value)}>
                    <option value="">General Campus Discussion</option>
                    {visibleStudents.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.fullName} ({s.className}-{s.section})
                      </option>
                    ))}
                  </select>
                </div>
              )}
              <div className="field">
                <label>Message</label>
                <textarea
                  className="textarea"
                  required
                  rows={4}
                  placeholder="Write message to teacher/parent..."
                  value={msgBody}
                  onChange={(e) => setMsgBody(e.target.value)}
                />
              </div>
              <button type="submit" className="btn btn-primary">
                <Send size={14} /> Send Message
              </button>
            </form>
          )}
        </div>

        <div className="card" style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          <h3 style={{ margin: 0 }}>Campus Conversation Inbox ({messages.length})</h3>
          {messages.length === 0 ? (
            <p style={{ margin: 0, color: "var(--text-muted)" }}>No messages yet.</p>
          ) : (
            messages.map((m) => (
              <div
                key={m.id}
                style={{
                  padding: 12,
                  borderRadius: 10,
                  background: m.senderUid === currentUid ? "var(--surface-alt)" : "var(--surface)",
                  border: "1px solid var(--border)",
                }}
              >
                <div style={{ display: "flex", justifyContent: "space-between", fontSize: 12, marginBottom: 4 }}>
                  <strong>
                    {m.senderName} ({m.senderRole}) → {m.recipientName}
                  </strong>
                  {m.studentName && <span className="badge badge-primary">{m.studentName}</span>}
                </div>
                <div style={{ fontSize: 14 }}>{m.body}</div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
