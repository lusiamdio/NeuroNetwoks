package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.Contact
import com.example.data.model.UserProfile
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

object QrAndPdfUtils {

    fun generateQrBitmap(content: String, sizePx: Int = 512, fgColor: Int = Color.BLACK, bgColor: Int = Color.WHITE): Bitmap {
        val safeContent = content.ifBlank { "https://neuronetworks.app" }
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val bitMatrix = QRCodeWriter().encode(safeContent, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) fgColor else bgColor)
            }
        }
        return bitmap
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    fun shareText(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Share via"))
    }

    fun shareWhatsApp(context: Context, message: String) {
        try {
            val uri = Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            shareText(context, "Neuro NetWorks Card", message)
        }
    }

    fun shareEmail(context: Context, to: String = "", subject: String, body: String) {
        try {
            val uri = Uri.parse("mailto:$to?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
            context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
        } catch (_: Exception) {
            shareText(context, subject, body)
        }
    }

    fun shareSms(context: Context, body: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                putExtra("sms_body", body)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            shareText(context, "Neuro NetWorks Card", body)
        }
    }

    fun addFollowUpToCalendar(context: Context, contact: Contact) {
        val startMillis = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        val endMillis = startMillis + 30L * 60L * 1000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "Follow-up: ${contact.fullName}")
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                "Role: ${contact.jobTitle} @ ${contact.company}\nMet at: ${contact.metAt}\nNotes: ${contact.notes}"
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            if (contact.email.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, contact.email)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No calendar app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportCardAsPdfAndShare(context: Context, profile: UserProfile): Result<File> {
        return try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(612, 360, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val bgPaint = Paint().apply { color = Color.parseColor("#0A0A0C") }
            canvas.drawRect(0f, 0f, 612f, 360f, bgPaint)

            val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#12121A") }
            canvas.drawRoundRect(RectF(24f, 24f, 588f, 336f), 20f, 20f, cardBg)

            val accentColor = try {
                Color.parseColor(profile.themeColor.ifBlank { "#06B6D4" })
            } catch (_: Exception) {
                Color.parseColor("#06B6D4")
            }

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(RectF(24f, 24f, 588f, 336f), 20f, 20f, borderPaint)

            val wordmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 11f
                letterSpacing = 0.25f
                isFakeBoldText = true
            }
            canvas.drawText("NEURO NETWORKS  //  ${profile.plan.uppercase()}", 48f, 64f, wordmarkPaint)

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 30f
                isFakeBoldText = true
            }
            canvas.drawText(profile.fullName.ifBlank { "Executive Profile" }, 48f, 128f, namePaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B0B7C3")
                textSize = 15f
            }
            val roleLine = listOf(profile.jobTitle, profile.company).filter { it.isNotBlank() }.joinToString(" @ ")
            canvas.drawText(roleLine.ifBlank { profile.industry }, 48f, 158f, titlePaint)

            val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D1D5DB")
                textSize = 13f
            }
            var y = 216f
            listOfNotNull(
                profile.email.takeIf { it.isNotBlank() }?.let { "Email: $it" },
                profile.phone.takeIf { it.isNotBlank() }?.let { "Phone: $it" },
                profile.website.takeIf { it.isNotBlank() }?.let { "Web: $it" },
                profile.linkedin.takeIf { it.isNotBlank() }?.let { "LinkedIn: $it" }
            ).forEach { line ->
                canvas.drawText(line, 48f, y, detailPaint)
                y += 22f
            }

            val qrUrl = "https://neuronetworks.app/card/${profile.uuid}"
            val qrBitmap = generateQrBitmap(qrUrl, 136, Color.BLACK, Color.WHITE)
            canvas.drawBitmap(qrBitmap, 428f, 174f, null)

            doc.finishPage(page)

            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = profile.fullName.replace(Regex("[^a-zA-Z0-9]+"), "_").ifBlank { "card" }
            val outFile = File(pdfDir, "NeuroNetWorks_${safeName}.pdf")
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export Digital Card PDF"))
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun saveBitmapAndShare(context: Context, bitmap: Bitmap, title: String = "NeuroAI_Studio") {
        try {
            val dir = File(context.cacheDir, "images").apply { mkdirs() }
            val outFile = File(dir, "${title}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Save / Share AI Image"))
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to share image: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
