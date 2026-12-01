import React, { useMemo, useState } from "react";
import { Check, Copy, QrCode, ShieldAlert, ShieldCheck, X } from "lucide-react";
import type { FeePaymentRecord, School, Student } from "../types/edunex";
import {
  buildReceiptQrPayload,
  buildStudentQrPayload,
  encodeQrMatrix,
  verifyQrPayload,
} from "../lib/qrMatrix";

interface QrCodeSvgCardProps {
  payload: string;
  label: string;
  sizePx?: number;
}

export const QrCodeSvgCard: React.FC<QrCodeSvgCardProps> = ({ payload, label, sizePx = 128 }) => {
  const [copied, setCopied] = useState(false);
  const matrix = useMemo(() => encodeQrMatrix(payload), [payload]);
  const totalDim = matrix.size + 2;

  return (
    <div
      style={{
        display: "inline-flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 6,
        padding: 10,
        borderRadius: 12,
        background: "#ffffff",
        border: "1px solid var(--border)",
        color: "#111827",
      }}
    >
      <svg
        width={sizePx}
        height={sizePx}
        viewBox={`0 0 ${totalDim} ${totalDim}`}
        role="img"
        aria-label={`QR Code for ${label}`}
        shapeRendering="crispEdges"
      >
        <rect width={totalDim} height={totalDim} fill="#ffffff" />
        {matrix.modules.map((dark, idx) => {
          if (!dark) return null;
          const x = idx % matrix.size;
          const y = Math.floor(idx / matrix.size);
          return <rect key={idx} x={x + 1} y={y + 1} width={1} height={1} fill="#111827" />;
        })}
      </svg>
      <div
        style={{
          fontSize: 11,
          fontFamily: "ui-monospace, SFMono-Regular, Menlo, monospace",
          fontWeight: 700,
          color: "#111827",
          textAlign: "center",
        }}
      >
        {label}
      </div>
      <button
        type="button"
        className="btn btn-sm no-print"
        style={{ fontSize: 11, minHeight: 28, padding: "2px 8px" }}
        onClick={() => {
          if (typeof navigator !== "undefined" && navigator.clipboard) {
            navigator.clipboard.writeText(payload).catch(() => {});
          }
          setCopied(true);
          setTimeout(() => setCopied(false), 1800);
        }}
      >
        {copied ? <Check size={12} /> : <Copy size={12} />}
        <span>{copied ? "Copied" : "Copy QR"}</span>
      </button>
    </div>
  );
};

interface QrPassVerifyModalProps {
  open: boolean;
  onClose: () => void;
  school: School;
  students: Student[];
  receipts: FeePaymentRecord[];
  initialPayload?: string;
}

export const QrPassVerifyModal: React.FC<QrPassVerifyModalProps> = ({
  open,
  onClose,
  school,
  students,
  receipts,
  initialPayload,
}) => {
  const samplePayload = useMemo(() => {
    if (initialPayload) return initialPayload;
    const firstRcp = receipts[0];
    if (firstRcp) {
      return buildReceiptQrPayload({
        schoolId: school.id,
        schoolCode: school.joinCode,
        receiptNumber: firstRcp.receiptNumber,
        studentId: firstRcp.studentId,
        amountPaidInr: firstRcp.amountPaidInr,
        paymentDate: firstRcp.paymentDate,
      });
    }
    const firstStu = students[0];
    if (firstStu) {
      return buildStudentQrPayload({
        schoolId: school.id,
        schoolCode: school.joinCode,
        studentId: firstStu.id,
        admissionNo: firstStu.admissionNo,
        academicYear: firstStu.academicYear || school.academicYear,
        cardSerial: `ID-${school.joinCode}-${firstStu.admissionNo}`,
      });
    }
    return "";
  }, [initialPayload, receipts, students, school]);

  const [payloadInput, setPayloadInput] = useState(samplePayload);

  if (!open) return null;

  const result = payloadInput.trim()
    ? verifyQrPayload(payloadInput, { school, students, receipts })
    : null;

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="Verify EduNex QR Pass">
      <div className="modal-card" style={{ display: "flex", flexDirection: "column", gap: 12 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <QrCode size={18} color="var(--primary)" />
            <h3 style={{ margin: 0 }}>Verify EduNex QR Pass</h3>
          </div>
          <button type="button" className="btn btn-sm" onClick={onClose} aria-label="Close QR Verify Modal">
            <X size={15} />
          </button>
        </div>

        <p style={{ margin: 0, fontSize: 13, color: "var(--text-muted)" }}>
          Paste or inspect a Student Digital ID or Official Fee Receipt QR payload to verify CRC16 integrity and match
          live campus records for <strong>{school.schoolName}</strong>.
        </p>

        <div className="field">
          <label>QR Pass Payload String</label>
          <textarea
            className="textarea"
            rows={2}
            placeholder="EDUNEX|V1|STUDENT|... or EDUNEX|V1|RECEIPT|..."
            value={payloadInput}
            onChange={(e) => setPayloadInput(e.target.value)}
          />
        </div>

        {samplePayload && payloadInput !== samplePayload && (
          <div>
            <button type="button" className="btn btn-sm" onClick={() => setPayloadInput(samplePayload)}>
              Load Sample Campus Pass
            </button>
          </div>
        )}

        {result && (
          <div
            className={`banner ${
              result.isMatchedInSchool && result.isChecksumValid ? "banner-info" : "banner-error"
            }`}
            style={{ flexDirection: "column", alignItems: "flex-start" }}
          >
            <div style={{ display: "flex", alignItems: "center", gap: 8, fontWeight: 700 }}>
              {result.isMatchedInSchool && result.isChecksumValid ? (
                <ShieldCheck size={18} color="var(--teal)" />
              ) : (
                <ShieldAlert size={18} color="var(--danger)" />
              )}
              <span>{result.headline}</span>
            </div>
            <div style={{ fontSize: 13 }}>{result.details}</div>
          </div>
        )}

        <div style={{ display: "flex", justifyContent: "flex-end" }}>
          <button type="button" className="btn btn-primary" onClick={onClose}>
            Done
          </button>
        </div>
      </div>
    </div>
  );
};
