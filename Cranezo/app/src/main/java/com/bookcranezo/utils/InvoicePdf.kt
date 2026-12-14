package com.bookcranezo.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.bookcranezo.R
import com.bookcranezo.ui.booking.model.ReceiptInfo
import com.bookcranezo.ui.booking.model.ReceiptParty
import com.bookcranezo.ui.components.AppMessages
import com.bookcranezo.interfaces.SnackbarStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

// A4 in PDF points
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 40f
private const val RIGHT = PAGE_WIDTH - MARGIN
private const val WIDTH = RIGHT - MARGIN

private const val INK = 0xFF0F172A.toInt()
private const val MUTED = 0xFF64748B.toInt()
private const val LINE = 0xFFE2E8F0.toInt()
private const val BAND = 0xFFF1F5F9.toInt()
private const val BLUE = 0xFF1F66B1.toInt()
private const val GREEN = 0xFF15803D.toInt()

/**
 * Makes the PDF invoice of a completed and paid job, saves it to the phone's Downloads folder and opens it.
 * Android 9 and older have no shared Downloads access without a permission, so there the PDF is offered to share.
 */
suspend fun downloadInvoice(context: Context, receipt: ReceiptInfo) {
    val name = "Cranezo-Invoice-${receipt.booking_code ?: receipt.receipt_no ?: "job"}.pdf"
        .replace(Regex("[^A-Za-z0-9._-]"), "-")
    val saved: Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = buildInvoice(context, receipt)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveToDownloads(context, name, pdf)
                else saveToCache(context, name, pdf)
            } finally {
                pdf.close()
            }
        }.getOrNull()
    }
    if (saved == null) {
        AppMessages.error(context.getString(R.string.inv_failed))
        return
    }
    val inDownloads = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    if (inDownloads) AppMessages.show(context.getString(R.string.inv_saved), SnackbarStatus.success)
    val intent = if (inDownloads) Intent(Intent.ACTION_VIEW).setDataAndType(saved, "application/pdf")
    else Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, saved)
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // a phone without a PDF viewer keeps the file in Downloads
    runCatching { context.startActivity(Intent.createChooser(intent, name)) }
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
private fun saveToDownloads(context: Context, name: String, pdf: PdfDocument): Uri {
    val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, name)
        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
    }
    val resolver = context.contentResolver
    val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
    requireNotNull(resolver.openOutputStream(uri)).use { out: OutputStream -> pdf.writeTo(out) }
    return uri
}

private fun saveToCache(context: Context, name: String, pdf: PdfDocument): Uri {
    val folder = File(context.cacheDir, "invoices").apply { mkdirs() }
    val file = File(folder, name)
    file.outputStream().use { pdf.writeTo(it) }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Writes top to bottom and starts a new page when the next block does not fit */
private class Writer(val document: PdfDocument) {
    private var number = 1
    private var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create())
    val canvas: Canvas get() = page.canvas
    var y = MARGIN

    fun room(height: Float) {
        if (y + height <= PAGE_HEIGHT - MARGIN) return
        document.finishPage(page)
        number++
        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create())
        y = MARGIN
    }

    fun finish() = document.finishPage(page)
}

private fun paint(size: Float, color: Int = INK, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = size
    this.color = color
    typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
}

private fun layout(text: String, paint: TextPaint, width: Float, right: Boolean = false): StaticLayout =
    StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
        .setAlignment(if (right) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL)
        .build()

/** Draws wrapped text with its top at [top] and returns its height */
private fun Canvas.block(text: String, paint: TextPaint, x: Float, top: Float, width: Float, right: Boolean = false): Float {
    val l = layout(text, paint, width, right)
    save()
    translate(x, top)
    l.draw(this)
    restore()
    return l.height.toFloat()
}

private fun Writer.heading(text: String) {
    // keep the heading together with at least one row under it
    room(60f)
    y += 12f
    canvas.drawRoundRect(RectF(MARGIN, y, RIGHT, y + 22f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BAND })
    canvas.block(text, paint(11f, BLUE, true), MARGIN + 8f, y + 4f, WIDTH - 16f)
    y += 28f
}

/** One row: text on the left, a value on the right, and a thin line under it */
private fun Writer.row(left: String, right: String, bold: Boolean = false, note: String? = null, rightWidth: Float = 150f) {
    val leftPaint = paint(if (bold) 11.5f else 10.5f, if (bold) INK else MUTED, bold)
    val rightPaint = paint(if (bold) 11.5f else 10.5f, INK, bold)
    val leftWidth = WIDTH - rightWidth - 20f
    val notePaint = paint(8.5f, MUTED)
    val leftHeight = layout(left, leftPaint, leftWidth).height + (note?.let { layout(it, notePaint, leftWidth).height } ?: 0)
    val height = maxOf(leftHeight, layout(right, rightPaint, rightWidth).height).toFloat()
    room(height + 10f)
    val used = canvas.block(left, leftPaint, MARGIN + 8f, y, leftWidth)
    if (note != null) canvas.block(note, notePaint, MARGIN + 8f, y + used, leftWidth)
    canvas.block(right, rightPaint, RIGHT - 8f - rightWidth, y, rightWidth, right = true)
    y += height + 5f
    canvas.drawLine(MARGIN, y, RIGHT, y, Paint().apply { color = LINE; strokeWidth = 0.7f })
    y += 5f
}

private fun buildInvoice(context: Context, r: ReceiptInfo): PdfDocument {
    fun text(id: Int) = context.getString(id)
    val document = PdfDocument()
    val w = Writer(document)

    // logo on the left, "INVOICE" with its number and date on the right
    val logo = BitmapFactory.decodeResource(context.resources, R.drawable.cranezo_logo_full)
    val logoWidth = 170f
    val logoHeight = logoWidth * logo.height / logo.width
    w.canvas.drawBitmap(logo, null, RectF(MARGIN, w.y, MARGIN + logoWidth, w.y + logoHeight), Paint(Paint.FILTER_BITMAP_FLAG))
    var top = w.y
    top += w.canvas.block(text(R.string.inv_title), paint(20f, INK, true), RIGHT - 220f, top, 220f, right = true)
    top += w.canvas.block("INV-${r.booking_code.orEmpty()}", paint(11f, INK, true), RIGHT - 220f, top, 220f, right = true)
    top += w.canvas.block(context.getString(R.string.rc_issued, formatServerDateTime(r.issued_at ?: r.paid_at)), paint(9.5f, MUTED), RIGHT - 220f, top, 220f, right = true)
    w.y = maxOf(w.y + logoHeight, top) + 14f
    w.canvas.drawLine(MARGIN, w.y, RIGHT, w.y, Paint().apply { color = BLUE; strokeWidth = 2f })
    w.y += 14f

    // who is billed, and by whom
    fun party(title: String, p: ReceiptParty?, x: Float): Float {
        var at = w.y
        at += w.canvas.block(title, paint(9.5f, MUTED), x, at, WIDTH / 2 - 10f)
        at += w.canvas.block(p?.name ?: "-", paint(12f, INK, true), x, at + 2f, WIDTH / 2 - 10f) + 2f
        // the other person's phone number is not printed (see Privacy.kt)
        if (Privacy.PARTY_PHONES) p?.phone?.takeIf { it.isNotBlank() }?.let { at += w.canvas.block(it, paint(10f, MUTED), x, at, WIDTH / 2 - 10f) }
        p?.gst_number?.takeIf { it.isNotBlank() }?.let { at += w.canvas.block("GSTIN $it", paint(10f, MUTED), x, at, WIDTH / 2 - 10f) }
        return at
    }
    w.y = maxOf(party(text(R.string.rc_billed_to), r.billed_to, MARGIN), party(text(R.string.rc_billed_by), r.billed_by, MARGIN + WIDTH / 2 + 10f)) + 4f

    r.service?.let { s ->
        w.heading(text(R.string.rc_service))
        fun detail(label: Int, value: String?) {
            if (!value.isNullOrBlank()) w.row(text(label), value, rightWidth = 320f)
        }
        detail(R.string.rc_booking, r.booking_code)
        detail(R.string.rc_crane, listOfNotNull(s.crane, s.registration_number).joinToString(" · "))
        detail(R.string.rc_site, s.site)
        detail(R.string.rc_started, formatServerDateTime(s.started_at))
        detail(R.string.rc_completed, formatServerDateTime(s.completed_at))
        detail(R.string.rc_booked_hours, s.booked_hours?.let { com.bookcranezo.ui.finance.trimNumber(it) })
        detail(R.string.rc_worked, s.worked_seconds?.let { "${it / 3600} h ${(it % 3600) / 60} min" })
        if ((s.extra_minutes ?: 0) > 0) detail(R.string.rc_extra, "${s.extra_minutes} min")
        detail(R.string.rc_operator, s.operator)
    }

    // the bill: the platform fee and the shares are between Cranezo and the owner, so they are not on the invoice
    w.heading(text(R.string.rc_bill))
    val lines = r.lines.orEmpty().filter { it.key != "platform_fee" && it.key != "owner_receives" && it.key != "operator_commission" }
    if (lines.isEmpty()) w.row(text(R.string.rc_total), rupees(r.total_amount), bold = true)
    else lines.forEach { w.row(it.label.orEmpty(), rupees(it.amount), bold = it.total == true) }

    // every payment, with its reference
    w.heading(text(R.string.rc_payments))
    r.payments.orEmpty().forEach { p ->
        val note = listOfNotNull(p.method, formatServerDateTime(p.paid_at), p.reference).filter { it.isNotBlank() }.joinToString(" · ")
        w.row(p.label.orEmpty(), rupees(p.amount), note = note)
    }
    w.row(text(R.string.rc_total_paid), rupees(r.total_paid), bold = true)

    w.room(70f)
    w.y += 14f
    val stamp = text(R.string.rc_paid_full)
    val stampPaint = paint(12f, GREEN, true)
    val stampWidth = stampPaint.measureText(stamp) + 28f
    w.canvas.drawRoundRect(
        RectF(RIGHT - stampWidth, w.y, RIGHT, w.y + 26f), 6f, 6f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GREEN; style = Paint.Style.STROKE; strokeWidth = 1.5f }
    )
    w.canvas.drawText(stamp, RIGHT - stampWidth + 14f, w.y + 17.5f, stampPaint)
    w.y += 42f
    w.y += w.canvas.block(text(R.string.rc_footer), paint(9f, MUTED), MARGIN, w.y, WIDTH)
    w.canvas.block("cranezo.com · info@fleetxw.com", paint(9f, MUTED), MARGIN, w.y + 2f, WIDTH)

    w.finish()
    return document
}
