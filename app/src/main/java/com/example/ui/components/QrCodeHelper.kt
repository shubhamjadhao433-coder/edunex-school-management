package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.FeePaymentRecord
import com.example.data.model.IdCardRecord
import com.example.data.model.School
import com.example.data.model.Student
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger

data class QrMatrix(
    val size: Int,
    val modules: BooleanArray
) {
    operator fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

data class QrVerificationResult(
    val isValidFormat: Boolean,
    val isChecksumValid: Boolean,
    val isMatchedInSchool: Boolean,
    val passType: String,
    val headline: String,
    val details: String
)

object EduNexQrCode {
    private const val PREFIX = "EDUNEX"
    private const val VERSION = "V1"

    private fun crc16Hex(input: String): String {
        var crc = 0xFFFF
        for (ch in input.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((ch.toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }

    private fun cleanToken(raw: String, maxLen: Int = 36): String =
        raw.trim().replace("|", "-").replace("\n", " ").take(maxLen).ifEmpty { "NA" }

    fun buildStudentQrPayload(
        schoolId: String,
        schoolCode: String,
        studentId: String,
        admissionNo: String,
        academicYear: String,
        cardSerial: String
    ): String {
        val body = listOf(
            PREFIX,
            VERSION,
            "STUDENT",
            cleanToken(schoolId, 40),
            cleanToken(schoolCode, 20),
            cleanToken(studentId, 40),
            cleanToken(admissionNo, 24),
            cleanToken(academicYear, 16),
            cleanToken(cardSerial, 32)
        ).joinToString("|")
        return "$body|${crc16Hex(body)}"
    }

    fun buildReceiptQrPayload(
        schoolId: String,
        schoolCode: String,
        receiptNumber: String,
        studentId: String,
        amountPaidInr: Long,
        paymentDate: String
    ): String {
        val body = listOf(
            PREFIX,
            VERSION,
            "RECEIPT",
            cleanToken(schoolId, 40),
            cleanToken(schoolCode, 20),
            cleanToken(receiptNumber, 32),
            cleanToken(studentId, 40),
            amountPaidInr.coerceAtLeast(0L).toString(),
            cleanToken(paymentDate, 16)
        ).joinToString("|")
        return "$body|${crc16Hex(body)}"
    }

    fun verifyQrPayload(
        rawInput: String,
        school: School,
        students: List<Student>,
        receipts: List<FeePaymentRecord>,
        idCards: List<IdCardRecord>
    ): QrVerificationResult {
        val trimmed = rawInput.trim()
        val parts = trimmed.split("|")
        if (parts.size < 10 || parts[0] != PREFIX || parts[1] != VERSION) {
            return QrVerificationResult(
                isValidFormat = false,
                isChecksumValid = false,
                isMatchedInSchool = false,
                passType = "UNKNOWN",
                headline = "Unrecognized QR Payload",
                details = "Expected canonical EduNexOne pass format (EDUNEX|V1|STUDENT|... or EDUNEX|V1|RECEIPT|...)."
            )
        }
        val body = parts.dropLast(1).joinToString("|")
        val givenCrc = parts.last().uppercase()
        val expectedCrc = crc16Hex(body)
        if (givenCrc != expectedCrc) {
            return QrVerificationResult(
                isValidFormat = true,
                isChecksumValid = false,
                isMatchedInSchool = false,
                passType = parts[2],
                headline = "Tampered / Invalid Checksum",
                details = "QR integrity check failed (expected $expectedCrc, found $givenCrc)."
            )
        }

        val kind = parts[2]
        val payloadSchoolId = parts[3]
        if (payloadSchoolId != school.id) {
            return QrVerificationResult(
                isValidFormat = true,
                isChecksumValid = true,
                isMatchedInSchool = false,
                passType = kind,
                headline = "Cross-Campus QR Pass Rejected",
                details = "Valid EduNex pass belongs to another school tenant ($payloadSchoolId / ${parts[4]})."
            )
        }

        return when (kind) {
            "STUDENT" -> {
                val studentId = parts[5]
                val admNo = parts[6]
                val year = parts[7]
                val serial = parts[8]
                val matchedStudent = students.firstOrNull {
                    it.id == studentId || it.admissionNo.equals(admNo, ignoreCase = true)
                }
                val matchedCard = idCards.firstOrNull { it.cardSerial.equals(serial, ignoreCase = true) }
                if (matchedStudent != null) {
                    val activeLabel = if (matchedStudent.archived) "ARCHIVED" else matchedStudent.status
                    QrVerificationResult(
                        isValidFormat = true,
                        isChecksumValid = true,
                        isMatchedInSchool = !matchedStudent.archived && matchedStudent.status == "ACTIVE",
                        passType = "STUDENT",
                        headline = "Verified Student ID: ${matchedStudent.fullName}",
                        details = "Class ${matchedStudent.className}-${matchedStudent.section} • Adm ${matchedStudent.admissionNo} • Year $year • Serial $serial • Status: $activeLabel${if (matchedCard != null) " (Issued Card On File)" else ""}"
                    )
                } else {
                    QrVerificationResult(
                        isValidFormat = true,
                        isChecksumValid = true,
                        isMatchedInSchool = false,
                        passType = "STUDENT",
                        headline = "Student Record Not Found",
                        details = "Signature valid for ${school.schoolName}, but student $admNo is not active in the loaded roster."
                    )
                }
            }
            "RECEIPT" -> {
                val receiptNo = parts[5]
                val amount = parts[7].toLongOrNull() ?: 0L
                val date = parts[8]
                val matchedReceipt = receipts.firstOrNull {
                    it.receiptNumber.equals(receiptNo, ignoreCase = true) && it.amountPaidInr == amount
                }
                if (matchedReceipt != null) {
                    QrVerificationResult(
                        isValidFormat = true,
                        isChecksumValid = true,
                        isMatchedInSchool = true,
                        passType = "RECEIPT",
                        headline = "Authentic Fee Receipt: ${matchedReceipt.receiptNumber}",
                        details = "${matchedReceipt.studentName} • ${matchedReceipt.feeTitle} • Paid ${formatInr(matchedReceipt.amountPaidInr)} on ${matchedReceipt.paymentDate} via ${matchedReceipt.paymentMethod}"
                    )
                } else {
                    QrVerificationResult(
                        isValidFormat = true,
                        isChecksumValid = true,
                        isMatchedInSchool = false,
                        passType = "RECEIPT",
                        headline = "Receipt Ledger Mismatch",
                        details = "Receipt $receiptNo (₹$amount on $date) was not found in ${school.schoolName}'s immutable fee ledger."
                    )
                }
            }
            else -> QrVerificationResult(
                isValidFormat = false,
                isChecksumValid = true,
                isMatchedInSchool = false,
                passType = kind,
                headline = "Unsupported Pass Type ($kind)",
                details = "Only STUDENT and RECEIPT passes are supported."
            )
        }
    }

    // ==================== SELF-CONTAINED QR CODE BYTE-MODE ENCODER ====================
    // Supports versions 1..6 (ECC Level L) -> holds up to 134 UTF-8 bytes cleanly.

    private data class VersionSpec(val version: Int, val totalCodewords: Int, val dataCodewords: Int, val ecCodewordsPerBlock: Int, val blocks: Int, val alignmentCenter: Int?)

    private val SPECS = listOf(
        VersionSpec(1, 26, 19, 7, 1, null),
        VersionSpec(2, 44, 34, 10, 1, 18),
        VersionSpec(3, 70, 55, 15, 1, 22),
        VersionSpec(4, 100, 80, 20, 1, 26),
        VersionSpec(5, 134, 108, 26, 1, 30),
        VersionSpec(6, 172, 136, 18, 2, 34)
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else GF_EXP[GF_LOG[a] + GF_LOG[b]]

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val factor = intArrayOf(1, GF_EXP[i])
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                for (k in factor.indices) {
                    next[j + k] = next[j + k] xor gfMul(poly[j], factor[k])
                }
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val buf = IntArray(data.size + ecLen)
        data.copyInto(buf)
        for (i in data.indices) {
            val coef = buf[i]
            if (coef != 0) {
                for (j in gen.indices) {
                    buf[i + j] = buf[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return buf.copyOfRange(data.size, data.size + ecLen)
    }

    fun encode(text: String): QrMatrix {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = SPECS.firstOrNull { bytes.size + 2 <= it.dataCodewords } ?: SPECS.last()
        val payloadBytes = bytes.copyOf(minOf(bytes.size, spec.dataCodewords - 2))

        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode = 0100, 8-bit char count for versions 1..9
        appendBits(0b0100, 4)
        appendBits(payloadBytes.size, 8)
        for (b in payloadBytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        val maxDataBits = spec.dataCodewords * 8
        val terminator = minOf(4, maxDataBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)
        var padIndex = 0
        while (bits.size < maxDataBits) {
            appendBits(if (padIndex % 2 == 0) 0xEC else 0x11, 8)
            padIndex++
        }

        val dataCodewords = IntArray(spec.dataCodewords) { idx ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[idx * 8 + b]
            v
        }

        // Split into equal blocks (1 or 2 for V1..V6 Level L)
        val blockDataLen = spec.dataCodewords / spec.blocks
        val dataBlocks = Array(spec.blocks) { b ->
            dataCodewords.copyOfRange(b * blockDataLen, (b + 1) * blockDataLen)
        }
        val ecBlocks = Array(spec.blocks) { b ->
            rsEncode(dataBlocks[b], spec.ecCodewordsPerBlock)
        }

        val allCodewords = ArrayList<Int>(spec.totalCodewords)
        for (i in 0 until blockDataLen) {
            for (b in 0 until spec.blocks) allCodewords.add(dataBlocks[b][i])
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (b in 0 until spec.blocks) allCodewords.add(ecBlocks[b][i])
        }

        val size = 17 + 4 * spec.version
        val grid = BooleanArray(size * size)
        val reserved = BooleanArray(size * size)

        fun setModule(x: Int, y: Int, dark: Boolean, lock: Boolean = true) {
            if (x in 0 until size && y in 0 until size) {
                grid[y * size + x] = dark
                if (lock) reserved[y * size + x] = true
            }
        }

        fun placeFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until size && y in 0 until size) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        val dark = dist != 2 && dist != 4
                        setModule(x, y, dark, lock = true)
                    }
                }
            }
        }

        placeFinder(3, 3)
        placeFinder(size - 4, 3)
        placeFinder(3, size - 4)

        spec.alignmentCenter?.let { center ->
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    setModule(center + dx, center + dy, dist != 1, lock = true)
                }
            }
        }

        for (i in 8 until size - 8) {
            setModule(i, 6, i % 2 == 0, lock = true)
            setModule(6, i, i % 2 == 0, lock = true)
        }
        setModule(8, size - 8, true, lock = true) // dark module

        // Reserve format info strips
        for (i in 0..8) {
            if (i != 6) {
                reserved[8 * size + i] = true
                reserved[i * size + 8] = true
            }
        }
        for (i in 0..7) {
            reserved[8 * size + (size - 1 - i)] = true
            reserved[(size - 1 - i) * size + 8] = true
        }

        // Zig-zag bit placement
        val streamBits = ArrayList<Int>(allCodewords.size * 8 + 7)
        for (cw in allCodewords) {
            for (bit in 7 downTo 0) streamBits.add((cw ushr bit) and 1)
        }

        var bitIdx = 0
        var dirUp = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val y = if (dirUp) size - 1 - step else step
                for (dx in 0..1) {
                    val x = col - dx
                    if (!reserved[y * size + x]) {
                        val bit = if (bitIdx < streamBits.size) streamBits[bitIdx++] else 0
                        // Mask 0: (x + y) % 2 == 0
                        val masked = (bit == 1) xor ((x + y) % 2 == 0)
                        grid[y * size + x] = masked
                    }
                }
            }
            col -= 2
            dirUp = !dirUp
        }

        // Write Format Info for ECC Level L (01) + Mask 0 (000) -> 15-bit BCH(15,5) ^ 0x5412 = 0x77C4
        val formatBits = 0x77C4
        for (i in 0..5) {
            val bit = ((formatBits ushr (14 - i)) and 1) == 1
            grid[8 * size + i] = bit
            grid[(size - 1 - i) * size + 8] = bit
        }
        grid[8 * size + 7] = ((formatBits ushr 8) and 1) == 1
        grid[8 * size + 8] = ((formatBits ushr 7) and 1) == 1
        grid[7 * size + 8] = ((formatBits ushr 6) and 1) == 1
        grid[(size - 7) * size + 8] = ((formatBits ushr 8) and 1) == 1
        for (i in 0..7) {
            val bit = ((formatBits ushr (7 - i)) and 1) == 1
            grid[8 * size + (size - 8 + i)] = bit
        }
        for (i in 0..5) {
            grid[i * size + 8] = ((formatBits ushr i) and 1) == 1
        }

        return QrMatrix(size = size, modules = grid)
    }
}

@Composable
fun QrCodeMatrixView(
    payload: String,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp
) {
    val matrix = remember(payload) { EduNexQrCode.encode(payload) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(size)
                    .background(Color.White)
                    .padding(6.dp)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cellW = this.size.width / matrix.size.toFloat()
                    val cellH = this.size.height / matrix.size.toFloat()
                    for (y in 0 until matrix.size) {
                        for (x in 0 until matrix.size) {
                            if (matrix[x, y]) {
                                drawRect(
                                    color = Color.Black,
                                    topLeft = Offset(x * cellW, y * cellH),
                                    size = Size(cellW + 0.5f, cellH + 0.5f)
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = Color.Black,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun QrPassVerifyDialog(
    isHindi: Boolean,
    school: School,
    students: List<Student>,
    receipts: List<FeePaymentRecord>,
    idCards: List<IdCardRecord>,
    onDismiss: () -> Unit
) {
    val samplePayload = remember(students, receipts, school) {
        val r = receipts.firstOrNull()
        val s = students.firstOrNull()
        when {
            r != null -> EduNexQrCode.buildReceiptQrPayload(
                schoolId = school.id,
                schoolCode = school.joinCode,
                receiptNumber = r.receiptNumber,
                studentId = r.studentId,
                amountPaidInr = r.amountPaidInr,
                paymentDate = r.paymentDate
            )
            s != null -> EduNexQrCode.buildStudentQrPayload(
                schoolId = school.id,
                schoolCode = school.joinCode,
                studentId = s.id,
                admissionNo = s.admissionNo,
                academicYear = s.academicYear.ifBlank { school.academicYear },
                cardSerial = idCards.firstOrNull { it.personId == s.id }?.cardSerial ?: "ID-${school.joinCode}-${s.admissionNo}"
            )
            else -> ""
        }
    }
    var payloadInput by remember { mutableStateOf(samplePayload) }
    val result = remember(payloadInput, school, students, receipts, idCards) {
        if (payloadInput.isBlank()) null
        else EduNexQrCode.verifyQrPayload(payloadInput, school, students, receipts, idCards)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isHindi) "QR पास सत्यापन" else "Verify EduNex QR Pass")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (isHindi) {
                        "छात्र डिजिटल ID या फीस रसीद का QR कोड स्ट्रिंग दर्ज करें:"
                    } else {
                        "Paste or inspect a Student Digital ID or Official Fee Receipt QR payload to verify authenticity against live campus records:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = payloadInput,
                    onValueChange = { payloadInput = it },
                    label = { Text("EDUNEX|V1|...") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_verify_payload_input")
                )
                if (samplePayload.isNotBlank() && payloadInput != samplePayload) {
                    OutlinedButton(onClick = { payloadInput = samplePayload }) {
                        Text(if (isHindi) "नमूना पास भरें" else "Load Sample Campus Pass")
                    }
                }
                result?.let { res ->
                    val accent = if (res.isMatchedInSchool && res.isChecksumValid) EmeraldSuccess else RoseDanger
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = accent.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (res.isMatchedInSchool && res.isChecksumValid) Icons.Filled.VerifiedUser else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = accent
                                )
                                Text(res.headline, fontWeight = FontWeight.Bold, color = accent)
                            }
                            Text(res.details, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.testTag("qr_verify_close_button")) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isHindi) "बंद करें" else "Done")
            }
        }
    )
}
