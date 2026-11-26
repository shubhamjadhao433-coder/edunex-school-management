package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.model.AttendanceRecord
import com.example.data.model.FeePaymentRecord
import com.example.data.model.FeeRecord
import com.example.data.model.ParentStudentLink
import com.example.data.model.School
import com.example.data.model.Student
import com.example.data.model.StudentMedicalNote
import com.example.data.model.StudentTransferRecord
import java.io.FileOutputStream

object PdfExportHelper {

    fun buildIdCardPdfDocument(
        school: School,
        personTypeLabel: String,
        personName: String,
        identifierLabel: String,
        identifierCode: String,
        primarySubtitle: String,
        secondarySubtitle: String,
        contactPhone: String,
        cardSerial: String
    ): PdfDocument {
        val doc = PdfDocument()
        // CR80-inspired portrait card layout on A5 canvas (420 x 595 pt)
        val pageInfo = PdfDocument.PageInfo.Builder(420, 595, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#F4F7FC") }
        canvas.drawRect(0f, 0f, 420f, 595f, bgPaint)

        val cardRect = RectF(28f, 36f, 392f, 558f)
        val cardFill = Paint().apply { color = Color.WHITE; isAntiAlias = true }
        val cardBorder = Paint().apply {
            color = Color.parseColor("#1E4D8C")
            style = Paint.Style.STROKE
            strokeWidth = 3f
            isAntiAlias = true
        }
        canvas.drawRoundRect(cardRect, 18f, 18f, cardFill)
        canvas.drawRoundRect(cardRect, 18f, 18f, cardBorder)

        // Header banner
        val headerRect = RectF(28f, 36f, 392f, 138f)
        val headerPaint = Paint().apply { color = Color.parseColor("#1E4D8C"); isAntiAlias = true }
        canvas.drawRoundRect(headerRect, 18f, 18f, headerPaint)
        canvas.drawRect(28f, 110f, 392f, 138f, headerPaint)

        // School crest emblem circle
        val crestPaint = Paint().apply { color = Color.parseColor("#FFB300"); isAntiAlias = true }
        canvas.drawCircle(70f, 86f, 24f, crestPaint)
        val crestText = Paint().apply {
            color = Color.parseColor("#1A237E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val initials = school.schoolName.trim().split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2).joinToString("").ifEmpty { "EN" }
        canvas.drawText(initials, 70f, 93f, crestText)

        val schoolTitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val schoolSubPaint = Paint().apply {
            color = Color.parseColor("#DCE7FF")
            textSize = 10f
            isAntiAlias = true
        }
        canvas.drawText(school.schoolName.take(28), 106f, 78f, schoolTitlePaint)
        canvas.drawText("${school.district.ifBlank { school.city }}, ${school.state}".trim(',', ' '), 106f, 96f, schoolSubPaint)
        canvas.drawText("Code: ${school.joinCode}  |  $personTypeLabel ID CARD", 106f, 114f, schoolSubPaint)

        // Photo avatar placeholder circle
        val photoCircleBg = Paint().apply { color = Color.parseColor("#E3ECFA"); isAntiAlias = true }
        canvas.drawCircle(210f, 204f, 44f, photoCircleBg)
        canvas.drawCircle(210f, 204f, 44f, cardBorder)
        val avatarLetter = Paint().apply {
            color = Color.parseColor("#1E4D8C")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(personName.take(1).uppercase(), 210f, 215f, avatarLetter)

        // Person Name & Details
        val namePaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#4B5563")
            textSize = 11f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText(personName.take(28), 210f, 276f, namePaint)
        val chipPaint = Paint().apply { color = Color.parseColor("#EEF4FF"); isAntiAlias = true }
        canvas.drawRoundRect(RectF(95f, 290f, 325f, 316f), 12f, 12f, chipPaint)
        val chipText = Paint().apply {
            color = Color.parseColor("#1E4D8C")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(primarySubtitle.take(36), 210f, 307f, chipText)

        var y = 348f
        fun drawField(label: String, value: String) {
            canvas.drawText(label, 52f, y, labelPaint)
            canvas.drawText(value.take(34), 178f, y, valuePaint)
            y += 28f
        }

        drawField(identifierLabel, identifierCode)
        drawField("Session / Dept", secondarySubtitle)
        drawField("Contact", contactPhone.ifBlank { school.contactPhone })
        drawField("School Helpline", school.contactPhone)
        drawField("Card Serial", cardSerial)

        // Footer strip
        val footerPaint = Paint().apply { color = Color.parseColor("#F1F5F9"); isAntiAlias = true }
        canvas.drawRect(30f, 496f, 390f, 540f, footerPaint)
        val footText = Paint().apply {
            color = Color.parseColor("#374151")
            textSize = 10f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(school.address.take(56), 210f, 514f, footText)
        canvas.drawText("Authorized Signatory: ${school.principalName}", 210f, 530f, footText)

        doc.finishPage(page)
        return doc
    }

    fun writeIdCardPdfToUri(
        context: Context,
        uri: Uri,
        school: School,
        personTypeLabel: String,
        personName: String,
        identifierLabel: String,
        identifierCode: String,
        primarySubtitle: String,
        secondarySubtitle: String,
        contactPhone: String,
        cardSerial: String
    ): Result<Unit> = runCatching {
        val doc = buildIdCardPdfDocument(
            school, personTypeLabel, personName, identifierLabel,
            identifierCode, primarySubtitle, secondarySubtitle, contactPhone, cardSerial
        )
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Unable to open output stream")
        } finally {
            doc.close()
        }
    }

    fun printIdCardPdf(
        context: Context,
        jobName: String,
        school: School,
        personTypeLabel: String,
        personName: String,
        identifierLabel: String,
        identifierCode: String,
        primarySubtitle: String,
        secondarySubtitle: String,
        contactPhone: String,
        cardSerial: String
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = buildIdCardPdfDocument(
                    school, personTypeLabel, personName, identifierLabel,
                    identifierCode, primarySubtitle, secondarySubtitle, contactPhone, cardSerial
                )
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun writeStudentProfilePdfToUri(
        context: Context,
        uri: Uri,
        school: School,
        student: Student,
        links: List<ParentStudentLink>,
        attendance: List<AttendanceRecord>,
        fees: List<FeeRecord>,
        transfers: List<StudentTransferRecord>,
        medicalNote: StudentMedicalNote?
    ): Result<Unit> = runCatching {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E4D8C")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#374151")
            textSize = 11f
            isAntiAlias = true
        }

        var y = 48f
        fun line(text: String, paint: Paint = bodyPaint, step: Float = 18f) {
            if (y < 810f) {
                c.drawText(text.take(86), 40f, y, paint)
                y += step
            }
        }

        line("${school.schoolName} — Student Profile Dossier", titlePaint, 24f)
        line("School Code: ${school.joinCode}  |  Academic Year: ${student.academicYear.ifBlank { school.academicYear }}", bodyPaint, 24f)

        line("1. Student & Academic Overview", headingPaint, 20f)
        line("Full Name: ${student.fullName}    Admission No: ${student.admissionNo}")
        line("Class: ${student.className}-${student.section}    Roll No: #${student.rollNumber}    Status: ${if (student.archived) "ARCHIVED" else student.status}")
        line("DOB: ${student.dateOfBirth.ifBlank { "-" }}    Gender: ${student.gender.ifBlank { "-" }}    Blood Group: ${student.bloodGroup ?: "-"}")
        line("Address: ${student.address.ifBlank { "-" }} ${student.pinCode}", bodyPaint, 24f)

        line("2. Parent / Guardian Contacts", headingPaint, 20f)
        line("Father: ${student.fatherName.ifBlank { student.parentName }}    Mother: ${student.motherName.ifBlank { "-" }}")
        line("Primary Phone: ${student.parentPhone}    Emergency: ${student.emergencyContact.ifBlank { student.parentPhone }}")
        links.take(2).forEach { link ->
            line("Verified Link: ${link.parentName} (${link.relationship}) - ${link.status}")
        }
        y += 6f

        line("3. Attendance & Fee Summary", headingPaint, 20f)
        val present = attendance.count { it.status == "PRESENT" || it.status == "LATE" }
        val paidInr = fees.filter { it.status == "PAID" }.sumOf { it.netPayableInr }
        val pendingInr = fees.filter { it.status != "PAID" }.sumOf { it.netPayableInr }
        line("Attendance Logged: ${attendance.size} day(s), Present/Late: $present")
        line("Fees Paid: INR $paidInr    Pending Fees: INR $pendingInr", bodyPaint, 24f)

        if (transfers.isNotEmpty()) {
            line("4. Transfer History", headingPaint, 20f)
            transfers.take(4).forEach { tr ->
                line("${tr.transferDate}: ${tr.previousClass}-${tr.previousSection} -> ${tr.newClass}-${tr.newSection} (${tr.reason})")
            }
            y += 6f
        }

        if (medicalNote != null) {
            line("5. Authorized Medical Notes (Confidential)", headingPaint, 20f)
            line("Allergies: ${medicalNote.allergies.ifBlank { "None" }}    Conditions: ${medicalNote.conditions.ifBlank { "None" }}")
            line("Instructions: ${medicalNote.emergencyInstructions.ifBlank { "-" }}")
        }

        doc.finishPage(page)
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Unable to open output stream")
        } finally {
            doc.close()
        }
    }

    fun writeCsvToUri(context: Context, uri: Uri, csvContent: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(csvContent.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream")
    }

    fun buildFeeReceiptPdfDocument(
        school: School,
        payment: FeePaymentRecord
    ): PdfDocument {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#1E4D8C") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }
        val boxBg = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val paidBoxBg = Paint().apply { color = Color.parseColor("#ECFDF5") }
        val whiteBold = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val whiteSub = Paint().apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#1E4D8C")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#6B7280")
            textSize = 11f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#111827")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val amountPaint = Paint().apply {
            color = Color.parseColor("#047857")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Header banner
        canvas.drawRect(32f, 32f, 563f, 128f, headerBg)
        canvas.drawText(school.schoolName.ifBlank { payment.schoolName }.take(44), 48f, 66f, whiteBold)
        val addrLine = listOf(school.address, school.district, school.state, school.pinCode)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { "School Code: ${school.joinCode}" }
        canvas.drawText(addrLine.take(78), 48f, 88f, whiteSub)
        val contactLine = "Phone: ${school.contactPhone.ifBlank { "-" }}  |  Email: ${school.contactEmail.ifBlank { "-" }}  |  Code: ${school.joinCode}"
        canvas.drawText(contactLine.take(78), 48f, 108f, whiteSub)

        // Title + Receipt Metadata
        canvas.drawText("OFFICIAL FEE PAYMENT RECEIPT", 40f, 162f, sectionPaint)
        canvas.drawRoundRect(RectF(32f, 174f, 563f, 250f), 8f, 8f, boxBg)
        canvas.drawRoundRect(RectF(32f, 174f, 563f, 250f), 8f, 8f, borderPaint)
        canvas.drawText("Receipt Number", 48f, 198f, labelPaint)
        canvas.drawText(payment.receiptNumber, 48f, 216f, valuePaint)
        canvas.drawText("Payment Date", 230f, 198f, labelPaint)
        canvas.drawText(payment.paymentDate, 230f, 216f, valuePaint)
        canvas.drawText("Payment Method", 390f, 198f, labelPaint)
        val methodLabel = payment.customMethodName?.takeIf { it.isNotBlank() } ?: payment.paymentMethod
        canvas.drawText(methodLabel.take(24), 390f, 216f, valuePaint)
        if (!payment.referenceNumber.isNullOrBlank()) {
            canvas.drawText("Ref / UTR: ${payment.referenceNumber.take(36)}", 48f, 238f, labelPaint)
        }
        canvas.drawText("Collected By: ${payment.recordedByName.take(28)}", 350f, 238f, labelPaint)

        // Student Details
        canvas.drawText("STUDENT & ACADEMIC DETAILS", 40f, 282f, sectionPaint)
        canvas.drawRoundRect(RectF(32f, 294f, 563f, 376f), 8f, 8f, borderPaint)
        canvas.drawText("Student Name", 48f, 318f, labelPaint)
        canvas.drawText(payment.studentName.take(34), 48f, 336f, valuePaint)
        canvas.drawText("Admission No", 300f, 318f, labelPaint)
        canvas.drawText(payment.admissionNo.ifBlank { "-" }, 300f, 336f, valuePaint)
        canvas.drawText("Class & Section", 48f, 356f, labelPaint)
        val clsSec = if (payment.section.isNotBlank() && !payment.className.contains("-${payment.section}")) {
            "${payment.className}-${payment.section}"
        } else {
            payment.className
        }
        canvas.drawText(clsSec, 48f, 370f, valuePaint)
        canvas.drawText("Academic Year", 300f, 356f, labelPaint)
        canvas.drawText(payment.academicYear.ifBlank { school.academicYear }, 300f, 370f, valuePaint)

        // Fee Breakdown
        canvas.drawText("FEE & PAYMENT SUMMARY", 40f, 410f, sectionPaint)
        canvas.drawRoundRect(RectF(32f, 422f, 563f, 564f), 8f, 8f, borderPaint)
        canvas.drawText("Fee Description", 48f, 446f, labelPaint)
        canvas.drawText("${payment.feeTitle.take(40)} (${payment.category})", 48f, 466f, valuePaint)
        canvas.drawLine(48f, 480f, 547f, 480f, borderPaint)
        canvas.drawText("Total Net Invoice Amount", 48f, 504f, labelPaint)
        canvas.drawText("INR ${payment.totalInvoiceAmountInr}", 420f, 504f, valuePaint)
        canvas.drawText("Remaining Balance After Payment", 48f, 530f, labelPaint)
        canvas.drawText("INR ${payment.remainingBalanceInr}", 420f, 530f, valuePaint)
        if (!payment.remarks.isNullOrBlank()) {
            canvas.drawText("Remarks: ${payment.remarks.take(66)}", 48f, 554f, labelPaint)
        }

        // Amount Paid Highlight Box
        canvas.drawRoundRect(RectF(32f, 584f, 563f, 654f), 10f, 10f, paidBoxBg)
        canvas.drawRoundRect(RectF(32f, 584f, 563f, 654f), 10f, 10f, borderPaint)
        canvas.drawText("AMOUNT RECEIVED", 48f, 612f, sectionPaint)
        canvas.drawText("INR ${payment.amountPaidInr}", 48f, 640f, amountPaint)
        val statusText = if (payment.remainingBalanceInr == 0L) "FULLY PAID" else "PARTIAL PAYMENT RECORDED"
        canvas.drawText(statusText, 350f, 626f, valuePaint)

        // Footer
        canvas.drawText("Authorized Signatory (${school.principalName.ifBlank { "Accounts Office" }})", 40f, 756f, labelPaint)
        canvas.drawText("Computer-generated official receipt issued via EduNexOne School Management.", 40f, 788f, labelPaint)

        doc.finishPage(page)
        return doc
    }

    fun writeFeeReceiptPdfToUri(
        context: Context,
        uri: Uri,
        school: School,
        payment: FeePaymentRecord
    ): Result<Unit> = runCatching {
        val doc = buildFeeReceiptPdfDocument(school, payment)
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Unable to open output stream")
        } finally {
            doc.close()
        }
    }

    fun printFeeReceiptPdf(
        context: Context,
        jobName: String,
        school: School,
        payment: FeePaymentRecord
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = buildFeeReceiptPdfDocument(school, payment)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
