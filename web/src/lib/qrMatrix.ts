import type { FeePaymentRecord, School, Student } from "../types/edunex";

export interface QrMatrix {
  size: number;
  modules: boolean[];
}

export interface QrVerificationResult {
  isValidFormat: boolean;
  isChecksumValid: boolean;
  isMatchedInSchool: boolean;
  passType: string;
  headline: string;
  details: string;
}

const PREFIX = "EDUNEX";
const VERSION = "V1";

function cleanToken(raw: string, maxLen = 36): string {
  const cleaned = String(raw || "")
    .trim()
    .replace(/\|/g, "-")
    .replace(/\n/g, " ")
    .slice(0, maxLen);
  return cleaned.length > 0 ? cleaned : "NA";
}

export function crc16Hex(input: string): string {
  const bytes = new TextEncoder().encode(input);
  let crc = 0xffff;
  for (const byte of bytes) {
    crc ^= (byte & 0xff) << 8;
    for (let bit = 0; bit < 8; bit++) {
      crc = (crc & 0x8000) !== 0 ? ((crc << 1) ^ 0x1021) & 0xffff : (crc << 1) & 0xffff;
    }
  }
  return crc.toString(16).toUpperCase().padStart(4, "0");
}

export function buildStudentQrPayload(params: {
  schoolId: string;
  schoolCode: string;
  studentId: string;
  admissionNo: string;
  academicYear: string;
  cardSerial: string;
}): string {
  const body = [
    PREFIX,
    VERSION,
    "STUDENT",
    cleanToken(params.schoolId, 40),
    cleanToken(params.schoolCode, 20),
    cleanToken(params.studentId, 40),
    cleanToken(params.admissionNo, 24),
    cleanToken(params.academicYear, 16),
    cleanToken(params.cardSerial, 32),
  ].join("|");
  return `${body}|${crc16Hex(body)}`;
}

export function buildReceiptQrPayload(params: {
  schoolId: string;
  schoolCode: string;
  receiptNumber: string;
  studentId: string;
  amountPaidInr: number;
  paymentDate: string;
}): string {
  const body = [
    PREFIX,
    VERSION,
    "RECEIPT",
    cleanToken(params.schoolId, 40),
    cleanToken(params.schoolCode, 20),
    cleanToken(params.receiptNumber, 32),
    cleanToken(params.studentId, 40),
    String(Math.max(0, Math.round(params.amountPaidInr))),
    cleanToken(params.paymentDate, 16),
  ].join("|");
  return `${body}|${crc16Hex(body)}`;
}

export function verifyQrPayload(
  rawInput: string,
  context: {
    school: School;
    students: Student[];
    receipts: FeePaymentRecord[];
  }
): QrVerificationResult {
  const parts = rawInput.trim().split("|");
  if (parts.length < 10 || parts[0] !== PREFIX || parts[1] !== VERSION) {
    return {
      isValidFormat: false,
      isChecksumValid: false,
      isMatchedInSchool: false,
      passType: "UNKNOWN",
      headline: "Unrecognized QR Payload",
      details: "Expected canonical EduNexOne format (EDUNEX|V1|STUDENT|... or EDUNEX|V1|RECEIPT|...).",
    };
  }

  const body = parts.slice(0, -1).join("|");
  const givenCrc = parts[parts.length - 1].toUpperCase();
  const expectedCrc = crc16Hex(body);
  if (givenCrc !== expectedCrc) {
    return {
      isValidFormat: true,
      isChecksumValid: false,
      isMatchedInSchool: false,
      passType: parts[2],
      headline: "Tampered / Invalid Checksum",
      details: `QR integrity check failed (expected ${expectedCrc}, found ${givenCrc}).`,
    };
  }

  const kind = parts[2];
  const payloadSchoolId = parts[3];
  if (payloadSchoolId !== context.school.id) {
    return {
      isValidFormat: true,
      isChecksumValid: true,
      isMatchedInSchool: false,
      passType: kind,
      headline: "Cross-Campus QR Pass Rejected",
      details: `Valid EduNex pass belongs to another school tenant (${payloadSchoolId} / ${parts[4]}).`,
    };
  }

  if (kind === "STUDENT") {
    const studentId = parts[5];
    const admNo = parts[6];
    const year = parts[7];
    const serial = parts[8];
    const matchedStudent = context.students.find(
      (s) => s.id === studentId || s.admissionNo.toLowerCase() === admNo.toLowerCase()
    );
    if (matchedStudent) {
      const active = !matchedStudent.archived && matchedStudent.status === "ACTIVE";
      return {
        isValidFormat: true,
        isChecksumValid: true,
        isMatchedInSchool: active,
        passType: "STUDENT",
        headline: `Verified Student ID: ${matchedStudent.fullName}`,
        details: `Class ${matchedStudent.className}-${matchedStudent.section} • Adm ${matchedStudent.admissionNo} • Year ${year} • Serial ${serial} • Status: ${
          matchedStudent.archived ? "ARCHIVED" : matchedStudent.status
        }`,
      };
    }
    return {
      isValidFormat: true,
      isChecksumValid: true,
      isMatchedInSchool: false,
      passType: "STUDENT",
      headline: "Student Record Not Found",
      details: `Signature valid for ${context.school.schoolName}, but admission ${admNo} is not in the loaded roster.`,
    };
  }

  if (kind === "RECEIPT") {
    const receiptNo = parts[5];
    const amount = Number.parseInt(parts[7], 10) || 0;
    const date = parts[8];
    const matchedReceipt = context.receipts.find(
      (r) =>
        r.receiptNumber.toLowerCase() === receiptNo.toLowerCase() &&
        Math.round(r.amountPaidInr) === amount
    );
    if (matchedReceipt) {
      return {
        isValidFormat: true,
        isChecksumValid: true,
        isMatchedInSchool: true,
        passType: "RECEIPT",
        headline: `Authentic Fee Receipt: ${matchedReceipt.receiptNumber}`,
        details: `${matchedReceipt.studentName} • ${matchedReceipt.feeTitle} • Paid ₹${matchedReceipt.amountPaidInr.toLocaleString(
          "en-IN"
        )} on ${matchedReceipt.paymentDate} via ${matchedReceipt.paymentMethod}`,
      };
    }
    return {
      isValidFormat: true,
      isChecksumValid: true,
      isMatchedInSchool: false,
      passType: "RECEIPT",
      headline: "Receipt Ledger Mismatch",
      details: `Receipt ${receiptNo} (₹${amount} on ${date}) was not found in ${context.school.schoolName}'s ledger.`,
    };
  }

  return {
    isValidFormat: false,
    isChecksumValid: true,
    isMatchedInSchool: false,
    passType: kind,
    headline: `Unsupported Pass Type (${kind})`,
    details: "Only STUDENT and RECEIPT passes are supported.",
  };
}

// ==================== SELF-CONTAINED QR BYTE-MODE ENCODER ====================
// Exact parity with Android EduNexQrCode (Versions 1..6, ECC Level L, Mask 0).

interface VersionSpec {
  version: number;
  totalCodewords: number;
  dataCodewords: number;
  ecCodewordsPerBlock: number;
  blocks: number;
  alignmentCenter: number | null;
}

const SPECS: VersionSpec[] = [
  { version: 1, totalCodewords: 26, dataCodewords: 19, ecCodewordsPerBlock: 7, blocks: 1, alignmentCenter: null },
  { version: 2, totalCodewords: 44, dataCodewords: 34, ecCodewordsPerBlock: 10, blocks: 1, alignmentCenter: 18 },
  { version: 3, totalCodewords: 70, dataCodewords: 55, ecCodewordsPerBlock: 15, blocks: 1, alignmentCenter: 22 },
  { version: 4, totalCodewords: 100, dataCodewords: 80, ecCodewordsPerBlock: 20, blocks: 1, alignmentCenter: 26 },
  { version: 5, totalCodewords: 134, dataCodewords: 108, ecCodewordsPerBlock: 26, blocks: 1, alignmentCenter: 30 },
  { version: 6, totalCodewords: 172, dataCodewords: 136, ecCodewordsPerBlock: 18, blocks: 2, alignmentCenter: 34 },
];

const GF_EXP = new Int32Array(512);
const GF_LOG = new Int32Array(256);

(() => {
  let x = 1;
  for (let i = 0; i < 255; i++) {
    GF_EXP[i] = x;
    GF_LOG[x] = i;
    x <<= 1;
    if ((x & 0x100) !== 0) x ^= 0x11d;
  }
  for (let i = 255; i < 512; i++) {
    GF_EXP[i] = GF_EXP[i - 255];
  }
})();

function gfMul(a: number, b: number): number {
  return a === 0 || b === 0 ? 0 : GF_EXP[GF_LOG[a] + GF_LOG[b]];
}

function rsGeneratorPoly(degree: number): number[] {
  let poly = [1];
  for (let i = 0; i < degree; i++) {
    const factor = [1, GF_EXP[i]];
    const next = new Array<number>(poly.length + 1).fill(0);
    for (let j = 0; j < poly.length; j++) {
      for (let k = 0; k < factor.length; k++) {
        next[j + k] ^= gfMul(poly[j], factor[k]);
      }
    }
    poly = next;
  }
  return poly;
}

function rsEncode(data: number[], ecLen: number): number[] {
  const gen = rsGeneratorPoly(ecLen);
  const buf = [...data, ...new Array<number>(ecLen).fill(0)];
  for (let i = 0; i < data.length; i++) {
    const coef = buf[i];
    if (coef !== 0) {
      for (let j = 0; j < gen.length; j++) {
        buf[i + j] ^= gfMul(gen[j], coef);
      }
    }
  }
  return buf.slice(data.length, data.length + ecLen);
}

export function encodeQrMatrix(text: string): QrMatrix {
  const bytes = new TextEncoder().encode(text);
  const spec = SPECS.find((s) => bytes.length + 2 <= s.dataCodewords) || SPECS[SPECS.length - 1];
  const payloadBytes = bytes.slice(0, Math.min(bytes.length, spec.dataCodewords - 2));

  const bits: number[] = [];
  const appendBits = (value: number, count: number) => {
    for (let i = count - 1; i >= 0; i--) {
      bits.push((value >>> i) & 1);
    }
  };

  appendBits(0b0100, 4);
  appendBits(payloadBytes.length, 8);
  for (const b of payloadBytes) {
    appendBits(b & 0xff, 8);
  }

  const maxDataBits = spec.dataCodewords * 8;
  const terminator = Math.min(4, maxDataBits - bits.length);
  for (let i = 0; i < terminator; i++) bits.push(0);
  while (bits.length % 8 !== 0) bits.push(0);
  let padIndex = 0;
  while (bits.length < maxDataBits) {
    appendBits(padIndex % 2 === 0 ? 0xec : 0x11, 8);
    padIndex++;
  }

  const dataCodewords: number[] = [];
  for (let idx = 0; idx < spec.dataCodewords; idx++) {
    let v = 0;
    for (let b = 0; b < 8; b++) v = (v << 1) | bits[idx * 8 + b];
    dataCodewords.push(v);
  }

  const blockDataLen = Math.floor(spec.dataCodewords / spec.blocks);
  const dataBlocks: number[][] = [];
  const ecBlocks: number[][] = [];
  for (let b = 0; b < spec.blocks; b++) {
    const blk = dataCodewords.slice(b * blockDataLen, (b + 1) * blockDataLen);
    dataBlocks.push(blk);
    ecBlocks.push(rsEncode(blk, spec.ecCodewordsPerBlock));
  }

  const allCodewords: number[] = [];
  for (let i = 0; i < blockDataLen; i++) {
    for (let b = 0; b < spec.blocks; b++) allCodewords.push(dataBlocks[b][i]);
  }
  for (let i = 0; i < spec.ecCodewordsPerBlock; i++) {
    for (let b = 0; b < spec.blocks; b++) allCodewords.push(ecBlocks[b][i]);
  }

  const size = 17 + 4 * spec.version;
  const grid = new Array<boolean>(size * size).fill(false);
  const reserved = new Array<boolean>(size * size).fill(false);

  const setModule = (x: number, y: number, dark: boolean, lock = true) => {
    if (x >= 0 && x < size && y >= 0 && y < size) {
      grid[y * size + x] = dark;
      if (lock) reserved[y * size + x] = true;
    }
  };

  const placeFinder = (cx: number, cy: number) => {
    for (let dy = -4; dy <= 4; dy++) {
      for (let dx = -4; dx <= 4; dx++) {
        const x = cx + dx;
        const y = cy + dy;
        if (x >= 0 && x < size && y >= 0 && y < size) {
          const dist = Math.max(Math.abs(dx), Math.abs(dy));
          setModule(x, y, dist !== 2 && dist !== 4, true);
        }
      }
    }
  };

  placeFinder(3, 3);
  placeFinder(size - 4, 3);
  placeFinder(3, size - 4);

  if (spec.alignmentCenter !== null) {
    const c = spec.alignmentCenter;
    for (let dy = -2; dy <= 2; dy++) {
      for (let dx = -2; dx <= 2; dx++) {
        const dist = Math.max(Math.abs(dx), Math.abs(dy));
        setModule(c + dx, c + dy, dist !== 1, true);
      }
    }
  }

  for (let i = 8; i < size - 8; i++) {
    setModule(i, 6, i % 2 === 0, true);
    setModule(6, i, i % 2 === 0, true);
  }
  setModule(8, size - 8, true, true);

  for (let i = 0; i <= 8; i++) {
    if (i !== 6) {
      reserved[8 * size + i] = true;
      reserved[i * size + 8] = true;
    }
  }
  for (let i = 0; i <= 7; i++) {
    reserved[8 * size + (size - 1 - i)] = true;
    reserved[(size - 1 - i) * size + 8] = true;
  }

  const streamBits: number[] = [];
  for (const cw of allCodewords) {
    for (let bit = 7; bit >= 0; bit--) streamBits.push((cw >>> bit) & 1);
  }

  let bitIdx = 0;
  let dirUp = true;
  let col = size - 1;
  while (col > 0) {
    if (col === 6) col--;
    for (let step = 0; step < size; step++) {
      const y = dirUp ? size - 1 - step : step;
      for (let dx = 0; dx <= 1; dx++) {
        const x = col - dx;
        if (!reserved[y * size + x]) {
          const bit = bitIdx < streamBits.length ? streamBits[bitIdx++] : 0;
          grid[y * size + x] = (bit === 1) !== ((x + y) % 2 === 0);
        }
      }
    }
    col -= 2;
    dirUp = !dirUp;
  }

  const formatBits = 0x77c4;
  for (let i = 0; i <= 5; i++) {
    const bit = ((formatBits >>> (14 - i)) & 1) === 1;
    grid[8 * size + i] = bit;
    grid[(size - 1 - i) * size + 8] = bit;
  }
  grid[8 * size + 7] = ((formatBits >>> 8) & 1) === 1;
  grid[8 * size + 8] = ((formatBits >>> 7) & 1) === 1;
  grid[7 * size + 8] = ((formatBits >>> 6) & 1) === 1;
  grid[(size - 7) * size + 8] = ((formatBits >>> 8) & 1) === 1;
  for (let i = 0; i <= 7; i++) {
    grid[8 * size + (size - 8 + i)] = ((formatBits >>> (7 - i)) & 1) === 1;
  }
  for (let i = 0; i <= 5; i++) {
    grid[i * size + 8] = ((formatBits >>> i) & 1) === 1;
  }

  return { size, modules: grid };
}
