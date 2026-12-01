import React, { useMemo, useState } from "react";
import { Download, FileText, IndianRupee, Plus, Printer, QrCode, Receipt } from "lucide-react";
import { QrCodeSvgCard, QrPassVerifyModal } from "../components/QrCodeCard";
import { buildReceiptQrPayload } from "../lib/qrMatrix";
import { t, type AppLang } from "../i18n/strings";
import {
  effectivePaidAmountInr,
  netPayableInr,
  pendingAmountInr,
  Phase4Analytics,
  Phase4Permissions,
  Phase4Validator,
  type AcademicYear,
  type FeeCategory,
  type FeeFrequency,
  type FeePaymentRecord,
  type FeeRecord,
  type FeeStructure,
  type PaymentMethodType,
  type School,
  type SchoolClass,
  type Student,
  type UserRole,
} from "../types/edunex";

type FeesTab = "INVOICES" | "STRUCTURES" | "RECEIPTS" | "REPORTS";

interface FeesPageProps {
  lang: AppLang;
  school: School | null;
  activeRole: UserRole;
  students: Student[];
  classes: SchoolClass[];
  academicYears: AcademicYear[];
  feeStructures: FeeStructure[];
  fees: FeeRecord[];
  feePayments: FeePaymentRecord[];
  searchQuery: string;
  onSaveFeeStructure: (
    editing: FeeStructure | null,
    input: {
      name: string;
      category: FeeCategory;
      customCategoryName?: string | null;
      amountInr: number;
      frequency: FeeFrequency;
      applicableClassId: string;
      applicableClassName: string;
      academicYearId: string;
      academicYearName: string;
      dueDate?: string | null;
      description?: string | null;
      active: boolean;
    }
  ) => Promise<void>;
  onAssignFeesToStudents: (
    targetStudents: Student[],
    input: {
      title: string;
      category: FeeCategory;
      customCategory?: string | null;
      amountInr: number;
      discountInr: number;
      lateFeeInr: number;
      dueDate: string;
      academicYearId: string;
      academicYearName: string;
      feeStructureId?: string | null;
    }
  ) => Promise<{ createdCount: number; skippedDuplicateCount: number }>;
  onRecordFeePayment: (
    fee: FeeRecord,
    student: Student | undefined,
    input: {
      amountPaidInr: number;
      paymentDate: string;
      paymentMethod: PaymentMethodType;
      customMethodName?: string | null;
      referenceNumber?: string | null;
      remarks?: string | null;
      clientRequestId?: string | null;
    }
  ) => Promise<FeePaymentRecord | undefined>;
  onSubmitParentPaymentRef: (fee: FeeRecord, method: string, ref: string) => Promise<void>;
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

function feeBadgeClass(status: FeeRecord["status"], overdue: boolean): string {
  if (status === "PAID") return "badge-success";
  if (overdue) return "badge-danger";
  if (status === "PARTIAL" || status === "AWAITING_VERIFICATION") return "badge-primary";
  return "badge-warn";
}

export const FeesPage: React.FC<FeesPageProps> = ({
  lang,
  school,
  activeRole,
  students,
  classes,
  academicYears,
  feeStructures,
  fees,
  feePayments,
  searchQuery,
  onSaveFeeStructure,
  onAssignFeesToStudents,
  onRecordFeePayment,
  onSubmitParentPaymentRef,
}) => {
  const today = useMemo(() => new Date().toISOString().slice(0, 10), []);
  const canManageFees = Phase4Permissions.canManageFees(activeRole);
  const isParent = activeRole === "PARENT";
  const isStudent = activeRole === "STUDENT";

  const activeYears = useMemo(() => academicYears.filter((y) => !y.archived), [academicYears]);
  const defaultYear = activeYears.find((y) => y.isCurrent) || activeYears[0] || null;
  const activeStudents = useMemo(() => students.filter((s) => !s.archived && s.status === "ACTIVE"), [students]);
  const activeClasses = useMemo(() => classes.filter((c) => !c.archived), [classes]);

  const [tab, setTab] = useState<FeesTab>("INVOICES");
  const [statusFilter, setStatusFilter] = useState<string>("ALL");
  const [classFilter, setClassFilter] = useState<string>("ALL");

  const [assignModalOpen, setAssignModalOpen] = useState(false);
  const [assignScope, setAssignScope] = useState<"INDIVIDUAL" | "CLASS">("INDIVIDUAL");
  const [assignForm, setAssignForm] = useState({
    feeStructureId: "",
    studentId: activeStudents[0]?.id || "",
    className: activeClasses[0]?.name || activeStudents[0]?.className || "",
    title: "Term Tuition Fee",
    category: "TUITION" as FeeCategory,
    customCategory: "",
    amountInr: "5000",
    discountInr: "0",
    lateFeeInr: "0",
    dueDate: today,
    academicYearId: defaultYear?.id || "default",
  });

  const [structureModalOpen, setStructureModalOpen] = useState(false);
  const [editingStructure, setEditingStructure] = useState<FeeStructure | null>(null);
  const [structureForm, setStructureForm] = useState({
    name: "",
    category: "TUITION" as FeeCategory,
    customCategoryName: "",
    amountInr: "5000",
    frequency: "TERM" as FeeFrequency,
    applicableClassId: "ALL",
    applicableClassName: "All Classes",
    academicYearId: defaultYear?.id || "default",
    dueDate: today,
    description: "",
    active: true,
  });

  const [paymentModalFee, setPaymentModalFee] = useState<FeeRecord | null>(null);
  const [paymentForm, setPaymentForm] = useState({
    amountPaidInr: "",
    paymentDate: today,
    paymentMethod: "UPI" as PaymentMethodType,
    customMethodName: "",
    referenceNumber: "",
    remarks: "",
  });

  const [paymentClientReqId, setPaymentClientReqId] = useState<string | null>(null);
  const [selectedReceipt, setSelectedReceipt] = useState<FeePaymentRecord | null>(null);
  const [verifyModalOpen, setVerifyModalOpen] = useState(false);
  const [parentRefs, setParentRefs] = useState<Record<string, { method: string; ref: string }>>({});
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [localError, setLocalError] = useState<string | null>(null);

  const kpis = useMemo(() => {
    const totalBilled = fees.reduce((a, f) => a + netPayableInr(f), 0);
    const totalCollected = fees.reduce((a, f) => a + effectivePaidAmountInr(f), 0);
    const totalPending = fees.reduce((a, f) => a + pendingAmountInr(f), 0);
    const overdueCount = fees.filter((f) => Phase4Validator.isInvoiceOverdue(f, today)).length;
    return { totalBilled, totalCollected, totalPending, overdueCount, receiptsCount: feePayments.length };
  }, [fees, feePayments, today]);

  const classOptions = useMemo(() => {
    const set = new Set<string>();
    activeClasses.forEach((c) => set.add(c.name));
    fees.forEach((f) => {
      if (f.className) set.add(f.className);
    });
    return Array.from(set).sort();
  }, [activeClasses, fees]);

  const filteredFees = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return fees.filter((f) => {
      const overdue = Phase4Validator.isInvoiceOverdue(f, today);
      if (statusFilter === "OVERDUE" && !overdue) return false;
      if (statusFilter !== "ALL" && statusFilter !== "OVERDUE" && f.status !== statusFilter) return false;
      if (classFilter !== "ALL" && f.className !== classFilter) return false;
      if (
        q &&
        !f.studentName.toLowerCase().includes(q) &&
        !f.title.toLowerCase().includes(q) &&
        !(f.receiptNumber || "").toLowerCase().includes(q)
      ) {
        return false;
      }
      return true;
    });
  }, [fees, statusFilter, classFilter, searchQuery, today]);

  const studentSummaryRows = useMemo(
    () => Phase4Analytics.buildStudentFeeSummary(fees, today),
    [fees, today]
  );
  const classSummaryRows = useMemo(
    () => Phase4Analytics.buildClassFeeSummary(fees, today),
    [fees, today]
  );

  if (!school) {
    return (
      <div className="card">
        <h2>{t(lang, "fees")}</h2>
        <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
          {lang === "hi" ? "कृपया पहले एक स्कूल चुनें।" : "Select or join a campus first to manage fees."}
        </p>
      </div>
    );
  }

  if (!canManageFees && !isParent && !isStudent) {
    return (
      <div className="card">
        <h2 style={{ marginTop: 0 }}>Access restricted: Fees & Financial Ledger</h2>
        <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
          Fee collection, structures, and financial reports are limited to School Leadership, Accountants, linked Parents, and Students.
        </p>
      </div>
    );
  }

  const openPaymentModal = (fee: FeeRecord) => {
    const rem = pendingAmountInr(fee);
    setPaymentModalFee(fee);
    setPaymentClientReqId(`pay_${fee.id}_${Date.now()}`);
    setPaymentForm({
      amountPaidInr: String(rem),
      paymentDate: today,
      paymentMethod: fee.paymentMethod?.toUpperCase().includes("BANK")
        ? "BANK_TRANSFER"
        : fee.paymentMethod?.toUpperCase().includes("CASH")
        ? "CASH"
        : fee.paymentMethod?.toUpperCase().includes("CHEQUE")
        ? "CHEQUE"
        : "UPI",
      customMethodName: "",
      referenceNumber: fee.paymentReference || "",
      remarks: "",
    });
    setLocalError(null);
  };

  const receiptModal = selectedReceipt && (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="Official Fee Payment Receipt">
      <div className="modal-card receipt-print-sheet">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", borderBottom: "2px solid var(--border)", paddingBottom: 12, marginBottom: 14 }}>
          <div>
            <div style={{ fontSize: 11, fontWeight: 700, color: "var(--text-muted)", letterSpacing: "0.06em" }}>
              OFFICIAL FEE PAYMENT RECEIPT
            </div>
            <h2 style={{ margin: "2px 0" }}>{selectedReceipt.schoolName || school.schoolName}</h2>
            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
              {school.address}, {school.district}, {school.state} • {school.contactPhone}
            </div>
          </div>
          <div style={{ textAlign: "right" }}>
            <div className="badge badge-success">{selectedReceipt.receiptNumber}</div>
            <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
              Date: {selectedReceipt.paymentDate}
            </div>
          </div>
        </div>

        <div className="grid-2" style={{ fontSize: 14, marginBottom: 14 }}>
          <div>
            <strong>Student:</strong> {selectedReceipt.studentName}
          </div>
          <div>
            <strong>Class & Section:</strong> {selectedReceipt.className}
            {selectedReceipt.section ? `-${selectedReceipt.section}` : ""}
          </div>
          <div>
            <strong>Admission No:</strong> {selectedReceipt.admissionNo || "—"}
          </div>
          <div>
            <strong>Academic Year:</strong> {selectedReceipt.academicYear}
          </div>
          <div>
            <strong>Fee Title:</strong> {selectedReceipt.feeTitle} ({selectedReceipt.category})
          </div>
          <div>
            <strong>Payment Method:</strong>{" "}
            {selectedReceipt.paymentMethod === "OTHER" && selectedReceipt.customMethodName
              ? selectedReceipt.customMethodName
              : selectedReceipt.paymentMethod}
            {selectedReceipt.referenceNumber ? ` • Ref: ${selectedReceipt.referenceNumber}` : ""}
          </div>
        </div>

        <div className="card" style={{ background: "var(--surface-alt)", boxShadow: "none", marginBottom: 14 }}>
          <div className="grid-3">
            <div>
              <div style={{ fontSize: 12, color: "var(--text-muted)" }}>Total Invoice Net</div>
              <div style={{ fontSize: 18, fontWeight: 700 }}>
                ₹{selectedReceipt.totalInvoiceAmountInr.toLocaleString("en-IN")}
              </div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: "var(--text-muted)" }}>Amount Paid Now</div>
              <div style={{ fontSize: 18, fontWeight: 800, color: "var(--success)" }}>
                ₹{selectedReceipt.amountPaidInr.toLocaleString("en-IN")}
              </div>
            </div>
            <div>
              <div style={{ fontSize: 12, color: "var(--text-muted)" }}>Remaining Balance</div>
              <div style={{ fontSize: 18, fontWeight: 700 }}>
                ₹{selectedReceipt.remainingBalanceInr.toLocaleString("en-IN")}
              </div>
            </div>
          </div>
        </div>

        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 16, flexWrap: "wrap", marginBottom: 14 }}>
          <div style={{ fontSize: 12, color: "var(--text-muted)", flex: 1 }}>
            Collected By: <strong>{selectedReceipt.recordedByName}</strong>
            {selectedReceipt.remarks ? ` • Remarks: ${selectedReceipt.remarks}` : ""}
          </div>
          <QrCodeSvgCard
            sizePx={110}
            label={selectedReceipt.receiptNumber}
            payload={buildReceiptQrPayload({
              schoolId: school.id,
              schoolCode: school.joinCode,
              receiptNumber: selectedReceipt.receiptNumber,
              studentId: selectedReceipt.studentId,
              amountPaidInr: selectedReceipt.amountPaidInr,
              paymentDate: selectedReceipt.paymentDate,
            })}
          />
        </div>

        <div className="no-print" style={{ display: "flex", gap: 8, justifyContent: "flex-end" }}>
          <button type="button" className="btn btn-primary" onClick={() => window.print()}>
            <Printer size={15} /> {t(lang, "printCard")}
          </button>
          <button type="button" className="btn" onClick={() => setSelectedReceipt(null)}>
            Close
          </button>
        </div>
      </div>
    </div>
  );

  if (isParent || isStudent) {
    return (
      <>
        <div className={selectedReceipt || verifyModalOpen ? "no-print" : ""} style={{ display: "flex", flexDirection: "column", gap: 16 }}>
          <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 12 }}>
            <div>
              <h2 style={{ margin: 0 }}>
                {isStudent
                  ? lang === "hi"
                    ? "मेरी फीस और आधिकारिक रसीदें"
                    : "My Fee Ledger & Official Receipts"
                  : lang === "hi"
                  ? "अभिभावक फीस और रसीद पोर्टल"
                  : "Parent Fee Ledger & Payment Receipts"}
              </h2>
              <p style={{ color: "var(--text-muted)", marginBottom: 0 }}>
                {school.schoolName} •{" "}
                {isStudent
                  ? "View your own assigned fee invoices, balances, and verified payment receipts."
                  : "Submit payment reference numbers and view official fee receipts for your linked children."}
              </p>
            </div>
            <button type="button" className="btn" onClick={() => setVerifyModalOpen(true)}>
              <QrCode size={15} /> {t(lang, "verifyQrPass")}
            </button>
          </div>

          {feedback && <div className="banner banner-info">{feedback}</div>}
          {localError && <div className="banner banner-error">{localError}</div>}

          <div className="kpi-grid">
            <div className="kpi-card">
              <span className="kpi-label">Total Billed</span>
              <span className="kpi-value">₹{kpis.totalBilled.toLocaleString("en-IN")}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Total Paid</span>
              <span className="kpi-value">₹{kpis.totalCollected.toLocaleString("en-IN")}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Pending Balance</span>
              <span className="kpi-value">₹{kpis.totalPending.toLocaleString("en-IN")}</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Overdue Invoices</span>
              <span className="kpi-value">{kpis.overdueCount}</span>
            </div>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Child Fee Invoices</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Student</th>
                    <th>Invoice</th>
                    <th>Due Date</th>
                    <th>Net / Paid / Balance</th>
                    <th>Status</th>
                    <th>{isStudent ? "Payment Ref / Receipt" : "Submit Payment Reference"}</th>
                  </tr>
                </thead>
                <tbody>
                  {fees.length === 0 ? (
                    <tr>
                      <td colSpan={6} style={{ color: "var(--text-muted)" }}>
                        No fee invoices assigned yet.
                      </td>
                    </tr>
                  ) : (
                    fees.map((f) => {
                      const overdue = Phase4Validator.isInvoiceOverdue(f, today);
                      const pending = pendingAmountInr(f);
                      const paid = effectivePaidAmountInr(f);
                      const net = netPayableInr(f);
                      const refState = parentRefs[f.id] || { method: "UPI", ref: f.paymentReference || "" };
                      return (
                        <tr key={f.id}>
                          <td>
                            <strong>{f.studentName}</strong>
                            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{f.className}</div>
                          </td>
                          <td>{f.title}</td>
                          <td>{f.dueDate}</td>
                          <td>
                            <div>Net: ₹{net.toLocaleString("en-IN")}</div>
                            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                              Paid: ₹{paid.toLocaleString("en-IN")} • Bal: ₹{pending.toLocaleString("en-IN")}
                            </div>
                          </td>
                          <td>
                            <span className={`badge ${feeBadgeClass(f.status, overdue)}`}>
                              {overdue ? "OVERDUE" : f.status}
                            </span>
                          </td>
                          <td>
                            {isStudent ? (
                              <span style={{ fontSize: 12, color: "var(--text-muted)" }}>
                                {f.receiptNumber || f.paymentReference || (pending > 0 ? "Due via School / Parent" : "Settled")}
                              </span>
                            ) : pending > 0 ? (
                              <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                                <select
                                  className="select"
                                  style={{ width: 110 }}
                                  value={refState.method}
                                  onChange={(e) =>
                                    setParentRefs((p) => ({
                                      ...p,
                                      [f.id]: { ...refState, method: e.target.value },
                                    }))
                                  }
                                >
                                  <option value="UPI">UPI</option>
                                  <option value="BANK_TRANSFER">Bank Transfer</option>
                                </select>
                                <input
                                  className="input"
                                  style={{ width: 150 }}
                                  placeholder="UTR / Txn Ref"
                                  value={refState.ref}
                                  onChange={(e) =>
                                    setParentRefs((p) => ({
                                      ...p,
                                      [f.id]: { ...refState, ref: e.target.value },
                                    }))
                                  }
                                />
                                <button
                                  type="button"
                                  className="btn btn-primary btn-sm"
                                  onClick={async () => {
                                    if (!refState.ref.trim()) {
                                      setLocalError("Enter a valid UPI / UTR reference number.");
                                      return;
                                    }
                                    setLocalError(null);
                                    await onSubmitParentPaymentRef(f, refState.method, refState.ref);
                                    setFeedback(`Submitted payment reference for ${f.title}. Awaiting school verification.`);
                                  }}
                                >
                                  Submit Ref
                                </button>
                              </div>
                            ) : (
                              <span>{f.receiptNumber || "Paid"}</span>
                            )}
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>{t(lang, "receipts")}</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Receipt #</th>
                    <th>Date</th>
                    <th>Invoice</th>
                    <th>Paid</th>
                    <th>Balance</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {feePayments.length === 0 ? (
                    <tr>
                      <td colSpan={6} style={{ color: "var(--text-muted)" }}>
                        No verified receipts issued yet.
                      </td>
                    </tr>
                  ) : (
                    feePayments.map((rcp) => (
                      <tr key={rcp.id}>
                        <td>
                          <strong>{rcp.receiptNumber}</strong>
                        </td>
                        <td>{rcp.paymentDate}</td>
                        <td>{rcp.feeTitle}</td>
                        <td>₹{rcp.amountPaidInr.toLocaleString("en-IN")}</td>
                        <td>₹{rcp.remainingBalanceInr.toLocaleString("en-IN")}</td>
                        <td>
                          <button type="button" className="btn btn-sm" onClick={() => setSelectedReceipt(rcp)}>
                            <Receipt size={14} /> View / Print
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
        {receiptModal}
        {verifyModalOpen && (
          <QrPassVerifyModal
            open={verifyModalOpen}
            school={school}
            students={students}
            receipts={feePayments}
            onClose={() => setVerifyModalOpen(false)}
          />
        )}
      </>
    );
  }

  return (
    <>
      <div className={selectedReceipt || verifyModalOpen ? "no-print" : ""} style={{ display: "flex", flexDirection: "column", gap: 16 }}>
        <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 12 }}>
          <div>
            <h2 style={{ margin: 0 }}>{t(lang, "fees")}</h2>
            <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
              {school.schoolName} • Role: {activeRole}
            </div>
          </div>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
            <button type="button" className="btn" onClick={() => setVerifyModalOpen(true)}>
              <QrCode size={15} /> {t(lang, "verifyQrPass")}
            </button>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => {
                setAssignForm((prev) => ({
                  ...prev,
                  studentId: prev.studentId || activeStudents[0]?.id || "",
                  className: prev.className || activeClasses[0]?.name || activeStudents[0]?.className || "",
                  academicYearId: prev.academicYearId || defaultYear?.id || "default",
                }));
                setAssignModalOpen(true);
              }}
            >
              <Plus size={15} /> {t(lang, "assignFees")}
            </button>
          </div>
        </div>

        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">Total Billed</span>
            <span className="kpi-value">₹{kpis.totalBilled.toLocaleString("en-IN")}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Fees Collected</span>
            <span className="kpi-value">₹{kpis.totalCollected.toLocaleString("en-IN")}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Pending Balance</span>
            <span className="kpi-value">₹{kpis.totalPending.toLocaleString("en-IN")}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Overdue Invoices</span>
            <span className="kpi-value">{kpis.overdueCount}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Issued Receipts</span>
            <span className="kpi-value">{kpis.receiptsCount}</span>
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

        <div className="tabs" role="tablist" aria-label="Fees Operations Tabs">
          <button
            type="button"
            role="tab"
            aria-selected={tab === "INVOICES"}
            className={`tab-btn ${tab === "INVOICES" ? "active" : ""}`}
            onClick={() => setTab("INVOICES")}
          >
            <IndianRupee size={14} style={{ marginRight: 5 }} /> Fee Invoices
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === "STRUCTURES"}
            className={`tab-btn ${tab === "STRUCTURES" ? "active" : ""}`}
            onClick={() => setTab("STRUCTURES")}
          >
            <FileText size={14} style={{ marginRight: 5 }} /> {t(lang, "feeStructures")}
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === "RECEIPTS"}
            className={`tab-btn ${tab === "RECEIPTS" ? "active" : ""}`}
            onClick={() => setTab("RECEIPTS")}
          >
            <Receipt size={14} style={{ marginRight: 5 }} /> {t(lang, "receipts")}
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === "REPORTS"}
            className={`tab-btn ${tab === "REPORTS" ? "active" : ""}`}
            onClick={() => setTab("REPORTS")}
          >
            {t(lang, "feeReports")}
          </button>
        </div>

        {tab === "INVOICES" && (
          <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            <div style={{ display: "flex", gap: 10, flexWrap: "wrap", alignItems: "center", justifyContent: "space-between" }}>
              <h3 style={{ margin: 0 }}>Fee Ledger</h3>
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                <select
                  className="select"
                  style={{ width: 180 }}
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                >
                  <option value="ALL">All Statuses</option>
                  <option value="PENDING">PENDING</option>
                  <option value="PARTIAL">PARTIAL</option>
                  <option value="AWAITING_VERIFICATION">AWAITING VERIFICATION</option>
                  <option value="OVERDUE">OVERDUE</option>
                  <option value="PAID">PAID</option>
                </select>
                <select
                  className="select"
                  style={{ width: 170 }}
                  value={classFilter}
                  onChange={(e) => setClassFilter(e.target.value)}
                >
                  <option value="ALL">All Classes</option>
                  {classOptions.map((c) => (
                    <option key={c} value={c}>
                      {c}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Student</th>
                    <th>Invoice & Category</th>
                    <th>Due Date</th>
                    <th>Net / Paid / Pending</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredFees.length === 0 ? (
                    <tr>
                      <td colSpan={6} style={{ color: "var(--text-muted)" }}>
                        No invoices match the current filter.
                      </td>
                    </tr>
                  ) : (
                    filteredFees.map((f) => {
                      const overdue = Phase4Validator.isInvoiceOverdue(f, today);
                      const net = netPayableInr(f);
                      const paid = effectivePaidAmountInr(f);
                      const pending = pendingAmountInr(f);
                      const latestRcp = feePayments.find((p) => p.feeId === f.id);
                      return (
                        <tr key={f.id}>
                          <td>
                            <strong>{f.studentName}</strong>
                            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                              {f.className}
                              {f.section ? `-${f.section}` : ""}
                            </div>
                          </td>
                          <td>
                            <strong>{f.title}</strong>
                            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                              {f.category || "TUITION"} {f.paymentReference ? `• Ref: ${f.paymentReference}` : ""}
                            </div>
                          </td>
                          <td>{f.dueDate}</td>
                          <td>
                            <div>Net: ₹{net.toLocaleString("en-IN")}</div>
                            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                              Paid: ₹{paid.toLocaleString("en-IN")} • Bal: ₹{pending.toLocaleString("en-IN")}
                            </div>
                          </td>
                          <td>
                            <span className={`badge ${feeBadgeClass(f.status, overdue)}`}>
                              {overdue ? `${f.status} (OVERDUE)` : f.status}
                            </span>
                            {f.receiptNumber && <div style={{ fontSize: 11 }}>{f.receiptNumber}</div>}
                          </td>
                          <td>
                            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                              {pending > 0 && (
                                <button
                                  type="button"
                                  className="btn btn-primary btn-sm"
                                  onClick={() => openPaymentModal(f)}
                                >
                                  {t(lang, "recordPayment")}
                                </button>
                              )}
                              {latestRcp && (
                                <button
                                  type="button"
                                  className="btn btn-sm"
                                  onClick={() => setSelectedReceipt(latestRcp)}
                                >
                                  <Receipt size={13} /> Receipt
                                </button>
                              )}
                            </div>
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {tab === "STRUCTURES" && (
          <div className="card" style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
              <h3 style={{ margin: 0 }}>Reusable Fee Structure Templates</h3>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={() => {
                  setEditingStructure(null);
                  setStructureForm({
                    name: "",
                    category: "TUITION",
                    customCategoryName: "",
                    amountInr: "5000",
                    frequency: "TERM",
                    applicableClassId: "ALL",
                    applicableClassName: "All Classes",
                    academicYearId: defaultYear?.id || "default",
                    dueDate: today,
                    description: "",
                    active: true,
                  });
                  setStructureModalOpen(true);
                }}
              >
                <Plus size={14} /> New Fee Structure
              </button>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Template Name</th>
                    <th>Category</th>
                    <th>Frequency</th>
                    <th>Applicable Class</th>
                    <th>Amount</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {feeStructures.length === 0 ? (
                    <tr>
                      <td colSpan={7} style={{ color: "var(--text-muted)" }}>
                        No fee structures created yet. Create templates for quick class-wide billing.
                      </td>
                    </tr>
                  ) : (
                    feeStructures.map((fs) => (
                      <tr key={fs.id}>
                        <td>
                          <strong>{fs.name}</strong>
                          {fs.description && (
                            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{fs.description}</div>
                          )}
                        </td>
                        <td>
                          {fs.category === "OTHER" && fs.customCategoryName ? fs.customCategoryName : fs.category}
                        </td>
                        <td>{fs.frequency}</td>
                        <td>{fs.applicableClassName}</td>
                        <td>₹{fs.amountInr.toLocaleString("en-IN")}</td>
                        <td>
                          <span className={`badge ${fs.active ? "badge-success" : "badge-warn"}`}>
                            {fs.active ? "ACTIVE" : "INACTIVE"}
                          </span>
                        </td>
                        <td>
                          <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() => {
                                setEditingStructure(fs);
                                setStructureForm({
                                  name: fs.name,
                                  category: fs.category,
                                  customCategoryName: fs.customCategoryName || "",
                                  amountInr: String(fs.amountInr),
                                  frequency: fs.frequency,
                                  applicableClassId: fs.applicableClassId,
                                  applicableClassName: fs.applicableClassName,
                                  academicYearId: fs.academicYearId,
                                  dueDate: fs.dueDate || today,
                                  description: fs.description || "",
                                  active: fs.active,
                                });
                                setStructureModalOpen(true);
                              }}
                            >
                              Edit
                            </button>
                            <button
                              type="button"
                              className="btn btn-primary btn-sm"
                              onClick={() => {
                                setAssignScope("CLASS");
                                setAssignForm({
                                  feeStructureId: fs.id,
                                  studentId: activeStudents[0]?.id || "",
                                  className:
                                    fs.applicableClassName !== "All Classes"
                                      ? fs.applicableClassName
                                      : activeClasses[0]?.name || activeStudents[0]?.className || "",
                                  title: fs.name,
                                  category: fs.category,
                                  customCategory: fs.customCategoryName || "",
                                  amountInr: String(fs.amountInr),
                                  discountInr: "0",
                                  lateFeeInr: "0",
                                  dueDate: fs.dueDate || today,
                                  academicYearId: fs.academicYearId || defaultYear?.id || "default",
                                });
                                setAssignModalOpen(true);
                              }}
                            >
                              Apply to Class
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {tab === "RECEIPTS" && (
          <div className="card">
            <h3 style={{ marginTop: 0 }}>Immutable Payment Receipts Ledger</h3>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Receipt #</th>
                    <th>Date</th>
                    <th>Student</th>
                    <th>Invoice</th>
                    <th>Method</th>
                    <th>Paid</th>
                    <th>Balance After</th>
                    <th>Collector</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {feePayments.length === 0 ? (
                    <tr>
                      <td colSpan={9} style={{ color: "var(--text-muted)" }}>
                        No payment receipts recorded yet.
                      </td>
                    </tr>
                  ) : (
                    feePayments.map((rcp) => (
                      <tr key={rcp.id}>
                        <td>
                          <strong>{rcp.receiptNumber}</strong>
                        </td>
                        <td>{rcp.paymentDate}</td>
                        <td>
                          <strong>{rcp.studentName}</strong>
                          <div style={{ fontSize: 12, color: "var(--text-muted)" }}>{rcp.className}</div>
                        </td>
                        <td>{rcp.feeTitle}</td>
                        <td>
                          {rcp.paymentMethod === "OTHER" && rcp.customMethodName
                            ? rcp.customMethodName
                            : rcp.paymentMethod}
                          {rcp.referenceNumber && (
                            <div style={{ fontSize: 11, color: "var(--text-muted)" }}>{rcp.referenceNumber}</div>
                          )}
                        </td>
                        <td>₹{rcp.amountPaidInr.toLocaleString("en-IN")}</td>
                        <td>₹{rcp.remainingBalanceInr.toLocaleString("en-IN")}</td>
                        <td>{rcp.recordedByName}</td>
                        <td>
                          <button type="button" className="btn btn-sm" onClick={() => setSelectedReceipt(rcp)}>
                            <Printer size={13} /> Print Receipt
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {tab === "REPORTS" && (
          <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
            <div className="card" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
              <div>
                <h3 style={{ margin: 0 }}>Academic Fee Collection & Dues Reports</h3>
                <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                  Live class-wise and student-wise reconciliation computed from fee invoices and payments.
                </div>
              </div>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() =>
                  downloadCsv(`fee_collection_report_${today}.csv`, Phase4Analytics.buildFeeReportCsv(classSummaryRows))
                }
              >
                <Download size={15} /> {t(lang, "exportCsv")}
              </button>
            </div>

            <div className="card">
              <h3 style={{ marginTop: 0 }}>Class-Wise Fee Collection Summary</h3>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Class</th>
                      <th>Invoices</th>
                      <th>Net Billed</th>
                      <th>Collected</th>
                      <th>Pending</th>
                      <th>Overdue</th>
                    </tr>
                  </thead>
                  <tbody>
                    {classSummaryRows.map((row) => (
                      <tr key={row.className}>
                        <td>
                          <strong>{row.className}</strong>
                        </td>
                        <td>{row.invoiceCount}</td>
                        <td>₹{row.totalBilledInr.toLocaleString("en-IN")}</td>
                        <td>₹{row.totalPaidInr.toLocaleString("en-IN")}</td>
                        <td>₹{row.totalPendingInr.toLocaleString("en-IN")}</td>
                        <td>{row.overdueCount}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="card">
              <h3 style={{ marginTop: 0 }}>Student-Wise Fee Balance Report</h3>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Class</th>
                      <th>Invoices</th>
                      <th>Net Billed</th>
                      <th>Paid</th>
                      <th>Pending</th>
                      <th>Overdue</th>
                    </tr>
                  </thead>
                  <tbody>
                    {studentSummaryRows.map((row) => (
                      <tr key={row.studentId}>
                        <td>
                          <strong>{row.studentName}</strong>
                        </td>
                        <td>{row.className}</td>
                        <td>{row.invoiceCount}</td>
                        <td>₹{row.totalBilledInr.toLocaleString("en-IN")}</td>
                        <td>₹{row.totalPaidInr.toLocaleString("en-IN")}</td>
                        <td>₹{row.totalPendingInr.toLocaleString("en-IN")}</td>
                        <td>{row.overdueCount}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Assign Fees Modal */}
      {assignModalOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="Assign Fees Modal">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>{t(lang, "assignFees")}</h3>
            <form
              className="grid-2"
              onSubmit={async (e) => {
                e.preventDefault();
                setLocalError(null);
                setFeedback(null);
                const targets =
                  assignScope === "INDIVIDUAL"
                    ? activeStudents.filter((s) => s.id === (assignForm.studentId || activeStudents[0]?.id))
                    : activeStudents.filter(
                        (s) => assignForm.className === "ALL" || s.className === assignForm.className
                      );
                const yr = activeYears.find((y) => y.id === assignForm.academicYearId) || defaultYear;
                setBusy(true);
                try {
                  const res = await onAssignFeesToStudents(targets, {
                    title: assignForm.title,
                    category: assignForm.category,
                    customCategory: assignForm.category === "OTHER" ? assignForm.customCategory : null,
                    amountInr: Number(assignForm.amountInr) || 0,
                    discountInr: Number(assignForm.discountInr) || 0,
                    lateFeeInr: Number(assignForm.lateFeeInr) || 0,
                    dueDate: assignForm.dueDate,
                    academicYearId: yr?.id || "default",
                    academicYearName: yr?.name || school.academicYear,
                    feeStructureId: assignForm.feeStructureId || null,
                  });
                  setFeedback(
                    `Created ${res.createdCount} invoice(s). Skipped ${res.skippedDuplicateCount} duplicate(s).`
                  );
                  setAssignModalOpen(false);
                } catch (err) {
                  setLocalError((err as Error).message);
                } finally {
                  setBusy(false);
                }
              }}
            >
              <div className="field" style={{ gridColumn: "1 / -1" }}>
                <label>Optional Fee Structure Template</label>
                <select
                  className="select"
                  value={assignForm.feeStructureId}
                  onChange={(e) => {
                    const fs = feeStructures.find((item) => item.id === e.target.value);
                    setAssignForm((prev) =>
                      fs
                        ? {
                            ...prev,
                            feeStructureId: fs.id,
                            title: fs.name,
                            category: fs.category,
                            customCategory: fs.customCategoryName || "",
                            amountInr: String(fs.amountInr),
                            dueDate: fs.dueDate || prev.dueDate,
                            academicYearId: fs.academicYearId || prev.academicYearId,
                            className:
                              fs.applicableClassName !== "All Classes" ? fs.applicableClassName : prev.className,
                          }
                        : { ...prev, feeStructureId: "" }
                    );
                  }}
                >
                  <option value="">Custom Fee Invoice (No Template)</option>
                  {feeStructures
                    .filter((fs) => fs.active)
                    .map((fs) => (
                      <option key={fs.id} value={fs.id}>
                        {fs.name} (₹{fs.amountInr} • {fs.applicableClassName})
                      </option>
                    ))}
                </select>
              </div>

              <div className="field">
                <label>Assignment Target</label>
                <select
                  className="select"
                  value={assignScope}
                  onChange={(e) => setAssignScope(e.target.value as "INDIVIDUAL" | "CLASS")}
                >
                  <option value="INDIVIDUAL">Individual Student</option>
                  <option value="CLASS">Whole Class / Campus</option>
                </select>
              </div>

              {assignScope === "INDIVIDUAL" ? (
                <div className="field">
                  <label>Student *</label>
                  <select
                    className="select"
                    value={assignForm.studentId}
                    onChange={(e) => setAssignForm({ ...assignForm, studentId: e.target.value })}
                  >
                    {activeStudents.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.fullName} ({s.admissionNo} • {s.className}-{s.section})
                      </option>
                    ))}
                  </select>
                </div>
              ) : (
                <div className="field">
                  <label>Target Class *</label>
                  <select
                    className="select"
                    value={assignForm.className}
                    onChange={(e) => setAssignForm({ ...assignForm, className: e.target.value })}
                  >
                    <option value="ALL">All Active Students ({activeStudents.length})</option>
                    {classOptions.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              <div className="field">
                <label>Fee Title *</label>
                <input
                  className="input"
                  required
                  value={assignForm.title}
                  onChange={(e) => setAssignForm({ ...assignForm, title: e.target.value })}
                />
              </div>

              <div className="field">
                <label>Category</label>
                <select
                  className="select"
                  value={assignForm.category}
                  onChange={(e) => setAssignForm({ ...assignForm, category: e.target.value as FeeCategory })}
                >
                  <option value="TUITION">TUITION</option>
                  <option value="ADMISSION">ADMISSION</option>
                  <option value="TRANSPORT">TRANSPORT</option>
                  <option value="EXAMINATION">EXAMINATION</option>
                  <option value="LIBRARY">LIBRARY</option>
                  <option value="LAB">LAB</option>
                  <option value="OTHER">OTHER</option>
                </select>
              </div>

              {assignForm.category === "OTHER" && (
                <div className="field" style={{ gridColumn: "1 / -1" }}>
                  <label>Custom Category Name *</label>
                  <input
                    className="input"
                    required
                    value={assignForm.customCategory}
                    onChange={(e) => setAssignForm({ ...assignForm, customCategory: e.target.value })}
                  />
                </div>
              )}

              <div className="field">
                <label>Base Amount (INR) *</label>
                <input
                  type="number"
                  min={1}
                  required
                  className="input"
                  value={assignForm.amountInr}
                  onChange={(e) => setAssignForm({ ...assignForm, amountInr: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Discount (INR)</label>
                <input
                  type="number"
                  min={0}
                  className="input"
                  value={assignForm.discountInr}
                  onChange={(e) => setAssignForm({ ...assignForm, discountInr: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Late Fee (INR)</label>
                <input
                  type="number"
                  min={0}
                  className="input"
                  value={assignForm.lateFeeInr}
                  onChange={(e) => setAssignForm({ ...assignForm, lateFeeInr: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Due Date *</label>
                <input
                  type="date"
                  required
                  className="input"
                  value={assignForm.dueDate}
                  onChange={(e) => setAssignForm({ ...assignForm, dueDate: e.target.value })}
                />
              </div>

              <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8, justifyContent: "flex-end" }}>
                <button type="button" className="btn" onClick={() => setAssignModalOpen(false)}>
                  {t(lang, "cancel")}
                </button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  {busy ? "Assigning..." : "Create Invoices"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Fee Structure Modal */}
      {structureModalOpen && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="Fee Structure Modal">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>{editingStructure ? "Edit Fee Structure" : "Create Fee Structure"}</h3>
            <form
              className="grid-2"
              onSubmit={async (e) => {
                e.preventDefault();
                setLocalError(null);
                setBusy(true);
                const yr = activeYears.find((y) => y.id === structureForm.academicYearId) || defaultYear;
                try {
                  await onSaveFeeStructure(editingStructure, {
                    name: structureForm.name,
                    category: structureForm.category,
                    customCategoryName:
                      structureForm.category === "OTHER" ? structureForm.customCategoryName : null,
                    amountInr: Number(structureForm.amountInr) || 0,
                    frequency: structureForm.frequency,
                    applicableClassId: structureForm.applicableClassId,
                    applicableClassName: structureForm.applicableClassName,
                    academicYearId: yr?.id || "default",
                    academicYearName: yr?.name || school.academicYear,
                    dueDate: structureForm.dueDate,
                    description: structureForm.description,
                    active: structureForm.active,
                  });
                  setFeedback(`Saved fee structure '${structureForm.name}'.`);
                  setStructureModalOpen(false);
                } catch (err) {
                  setLocalError((err as Error).message);
                } finally {
                  setBusy(false);
                }
              }}
            >
              <div className="field">
                <label>Template Name *</label>
                <input
                  className="input"
                  required
                  value={structureForm.name}
                  onChange={(e) => setStructureForm({ ...structureForm, name: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Category</label>
                <select
                  className="select"
                  value={structureForm.category}
                  onChange={(e) => setStructureForm({ ...structureForm, category: e.target.value as FeeCategory })}
                >
                  <option value="TUITION">TUITION</option>
                  <option value="ADMISSION">ADMISSION</option>
                  <option value="TRANSPORT">TRANSPORT</option>
                  <option value="EXAMINATION">EXAMINATION</option>
                  <option value="LIBRARY">LIBRARY</option>
                  <option value="LAB">LAB</option>
                  <option value="OTHER">OTHER</option>
                </select>
              </div>
              {structureForm.category === "OTHER" && (
                <div className="field" style={{ gridColumn: "1 / -1" }}>
                  <label>Custom Category *</label>
                  <input
                    className="input"
                    required
                    value={structureForm.customCategoryName}
                    onChange={(e) => setStructureForm({ ...structureForm, customCategoryName: e.target.value })}
                  />
                </div>
              )}
              <div className="field">
                <label>Amount (INR) *</label>
                <input
                  type="number"
                  min={1}
                  required
                  className="input"
                  value={structureForm.amountInr}
                  onChange={(e) => setStructureForm({ ...structureForm, amountInr: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Frequency</label>
                <select
                  className="select"
                  value={structureForm.frequency}
                  onChange={(e) => setStructureForm({ ...structureForm, frequency: e.target.value as FeeFrequency })}
                >
                  <option value="MONTHLY">MONTHLY</option>
                  <option value="QUARTERLY">QUARTERLY</option>
                  <option value="TERM">TERM</option>
                  <option value="ANNUAL">ANNUAL</option>
                  <option value="ONE_TIME">ONE_TIME</option>
                </select>
              </div>
              <div className="field">
                <label>Applicable Class</label>
                <select
                  className="select"
                  value={structureForm.applicableClassName}
                  onChange={(e) => {
                    const name = e.target.value;
                    const cls = activeClasses.find((c) => c.name === name);
                    setStructureForm({
                      ...structureForm,
                      applicableClassName: name,
                      applicableClassId: cls?.id || "ALL",
                    });
                  }}
                >
                  <option value="All Classes">All Classes</option>
                  {activeClasses.map((c) => (
                    <option key={c.id} value={c.name}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Default Due Date</label>
                <input
                  type="date"
                  className="input"
                  value={structureForm.dueDate}
                  onChange={(e) => setStructureForm({ ...structureForm, dueDate: e.target.value })}
                />
              </div>
              <div className="field" style={{ gridColumn: "1 / -1" }}>
                <label>Description</label>
                <input
                  className="input"
                  value={structureForm.description}
                  onChange={(e) => setStructureForm({ ...structureForm, description: e.target.value })}
                />
              </div>
              <label style={{ gridColumn: "1 / -1", display: "flex", gap: 8, alignItems: "center", fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={structureForm.active}
                  onChange={(e) => setStructureForm({ ...structureForm, active: e.target.checked })}
                />
                Template Active
              </label>
              <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8, justifyContent: "flex-end" }}>
                <button type="button" className="btn" onClick={() => setStructureModalOpen(false)}>
                  {t(lang, "cancel")}
                </button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  {t(lang, "save")}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Record Payment Modal */}
      {paymentModalFee && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="Record Fee Payment Modal">
          <div className="modal-card">
            <h3 style={{ marginTop: 0 }}>Record Payment: {paymentModalFee.studentName}</h3>
            <p style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 0 }}>
              {paymentModalFee.title} • Net: ₹{netPayableInr(paymentModalFee).toLocaleString("en-IN")} • Paid: ₹
              {effectivePaidAmountInr(paymentModalFee).toLocaleString("en-IN")} • Remaining: ₹
              {pendingAmountInr(paymentModalFee).toLocaleString("en-IN")}
            </p>
            <form
              className="grid-2"
              onSubmit={async (e) => {
                e.preventDefault();
                const amount = Number(paymentForm.amountPaidInr);
                const err = Phase4Validator.validatePaymentAmount(amount, pendingAmountInr(paymentModalFee));
                if (err) {
                  setLocalError(err);
                  return;
                }
                setLocalError(null);
                setBusy(true);
                try {
                  const stu = students.find((s) => s.id === paymentModalFee.studentId);
                  const rcp = await onRecordFeePayment(paymentModalFee, stu, {
                    amountPaidInr: amount,
                    paymentDate: paymentForm.paymentDate,
                    paymentMethod: paymentForm.paymentMethod,
                    customMethodName:
                      paymentForm.paymentMethod === "OTHER" ? paymentForm.customMethodName : null,
                    referenceNumber: paymentForm.referenceNumber,
                    remarks: paymentForm.remarks,
                    clientRequestId: paymentClientReqId,
                  });
                  setPaymentModalFee(null);
                  setPaymentClientReqId(null);
                  if (rcp) setSelectedReceipt(rcp);
                  setFeedback(`Payment recorded & receipt ${rcp?.receiptNumber || ""} issued.`);
                } catch (error) {
                  setLocalError((error as Error).message);
                } finally {
                  setBusy(false);
                }
              }}
            >
              <div className="field">
                <label>Amount Paid (INR) *</label>
                <input
                  type="number"
                  min={1}
                  max={pendingAmountInr(paymentModalFee)}
                  required
                  className="input"
                  value={paymentForm.amountPaidInr}
                  onChange={(e) => setPaymentForm({ ...paymentForm, amountPaidInr: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Payment Date *</label>
                <input
                  type="date"
                  required
                  className="input"
                  value={paymentForm.paymentDate}
                  onChange={(e) => setPaymentForm({ ...paymentForm, paymentDate: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Payment Method</label>
                <select
                  className="select"
                  value={paymentForm.paymentMethod}
                  onChange={(e) =>
                    setPaymentForm({ ...paymentForm, paymentMethod: e.target.value as PaymentMethodType })
                  }
                >
                  <option value="CASH">CASH</option>
                  <option value="UPI">UPI</option>
                  <option value="BANK_TRANSFER">BANK_TRANSFER</option>
                  <option value="CHEQUE">CHEQUE</option>
                  <option value="OTHER">OTHER</option>
                </select>
              </div>
              {paymentForm.paymentMethod === "OTHER" && (
                <div className="field">
                  <label>Custom Method *</label>
                  <input
                    className="input"
                    required
                    value={paymentForm.customMethodName}
                    onChange={(e) => setPaymentForm({ ...paymentForm, customMethodName: e.target.value })}
                  />
                </div>
              )}
              <div className="field">
                <label>Reference / UTR / Cheque No</label>
                <input
                  className="input"
                  value={paymentForm.referenceNumber}
                  onChange={(e) => setPaymentForm({ ...paymentForm, referenceNumber: e.target.value })}
                />
              </div>
              <div className="field" style={{ gridColumn: "1 / -1" }}>
                <label>Remarks</label>
                <input
                  className="input"
                  value={paymentForm.remarks}
                  onChange={(e) => setPaymentForm({ ...paymentForm, remarks: e.target.value })}
                />
              </div>
              <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8, justifyContent: "flex-end" }}>
                <button type="button" className="btn" onClick={() => setPaymentModalFee(null)}>
                  {t(lang, "cancel")}
                </button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  {busy ? "Issuing Receipt..." : "Confirm Payment & Issue Receipt"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {receiptModal}
      {verifyModalOpen && (
        <QrPassVerifyModal
          open={verifyModalOpen}
          school={school}
          students={students}
          receipts={feePayments}
          onClose={() => setVerifyModalOpen(false)}
        />
      )}
    </>
  );
};
