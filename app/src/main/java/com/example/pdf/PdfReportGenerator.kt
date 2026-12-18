package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.drawings.EngineeringDrawingRenderer
import com.example.model.CalcSuccess
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    // Standard A4 portrait in PostScript points (72 dpi)
    private const val PAGE_W = 595
    private const val PAGE_H = 842

    fun generateAndShare(context: Context, result: CalcSuccess): Result<File> = runCatching {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "FlatPatternPro_${result.calculatorId.id}_$timestamp.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#0B1424"); style = Paint.Style.FILL }
        val accentPaint = Paint().apply { color = Color.parseColor("#0EA5E9"); style = Paint.Style.FILL }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1"); textSize = 9.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0369A1"); textSize = 10.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155"); textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A"); textSize = 9.5f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1"); strokeWidth = 0.8f; style = Paint.Style.STROKE
        }
        val rowAlt = Paint().apply { color = Color.parseColor("#F1F5F9"); style = Paint.Style.FILL }

        // Branded Header
        c.drawRect(0f, 0f, PAGE_W.toFloat(), 74f, headerBg)
        c.drawRect(0f, 70f, PAGE_W.toFloat(), 74f, accentPaint)
        c.drawText("FLAT PATTERN PRO", 28f, 34f, whiteBold)
        c.drawText("BY AK DIGITAL CREATOR  •  ENGINEERING CALCULATION SHEET", 28f, 52f, whiteSub)
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())
        whiteSub.textAlign = Paint.Align.RIGHT
        c.drawText(dateStr, PAGE_W - 28f, 34f, whiteSub)
        c.drawText(if (result.isExactOverall) "EXACT THEORETICAL" else "FABRICATION ESTIMATE", PAGE_W - 28f, 52f, whiteSub)
        whiteSub.textAlign = Paint.Align.LEFT

        var y = 98f
        val titleBig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A"); textSize = 14f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("${result.titleEn} — ${result.modeLabelEn}", 28f, y, titleBig)
        y += 16f
        c.drawText("Material: ${result.materialLabel} (${result.densityKgM3.toInt()} kg/m³)   |   Units: ${result.unit.labelEn}", 28f, y, labelPaint)
        y += 14f
        c.drawLine(28f, y, PAGE_W - 28f, y, linePaint)
        y += 18f

        // Two-column Inputs & Results
        val leftX = 28f
        val midX = 240f
        c.drawText("INPUT DIMENSIONS", leftX, y, sectionPaint)
        c.drawText("CALCULATED RESULTS", midX, y, sectionPaint)
        y += 12f

        val startY = y
        var iy = startY
        result.inputSummary.forEachIndexed { idx, (k, v) ->
            if (idx % 2 == 0) c.drawRect(leftX, iy - 9f, midX - 16f, iy + 6f, rowAlt)
            c.drawText(k, leftX + 4f, iy + 1f, labelPaint)
            valuePaint.textAlign = Paint.Align.RIGHT
            c.drawText(v, midX - 20f, iy + 1f, valuePaint)
            valuePaint.textAlign = Paint.Align.LEFT
            iy += 16f
        }

        var ry = startY
        result.results.take(10).forEachIndexed { idx, item ->
            if (idx % 2 == 0) c.drawRect(midX, ry - 9f, PAGE_W - 28f, ry + 6f, rowAlt)
            c.drawText(item.labelEn, midX + 4f, ry + 1f, labelPaint)
            valuePaint.textAlign = Paint.Align.RIGHT
            c.drawText("${item.value} ${item.unit}".trim(), PAGE_W - 32f, ry + 1f, valuePaint)
            valuePaint.textAlign = Paint.Align.LEFT
            ry += 16f
        }
        y = maxOf(iy, ry) + 18f

        // Formulas
        if (result.steps.isNotEmpty()) {
            c.drawText("MATHEMATICAL FORMULAS & STEPS", leftX, y, sectionPaint)
            y += 13f
            result.steps.take(4).forEach { step ->
                c.drawText("• ${step.titleEn}: ${step.formula}  →  ${step.result}", leftX + 4f, y, labelPaint)
                y += 13f
            }
            y += 10f
        }

        // Engineering Drawing directly rendered onto PDF canvas!
        result.drawingSpec?.let { spec ->
            c.drawText("2D TECHNICAL ENGINEERING DRAWING", leftX, y, sectionPaint)
            y += 8f
            val dw = (PAGE_W - 56f)
            val dh = (PAGE_H - y - 52f).coerceIn(210f, 340f)
            c.save()
            c.translate(leftX, y)
            EngineeringDrawingRenderer.draw(c, dw, dh, spec, showGrid = true, scaleText = 0.85f)
            c.restore()
            y += dh + 14f
        }

        // Notes & Footer
        result.notesEn?.let { note ->
            c.drawText("Note: $note", leftX, (PAGE_H - 36f).coerceAtLeast(y), labelPaint)
        }
        c.drawLine(28f, PAGE_H - 28f, PAGE_W - 28f, PAGE_H - 28f, linePaint)
        val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 8f }
        c.drawText("Generated offline by Flat Pattern Pro • AK Digital Creator", 28f, PAGE_H - 14f, foot)
        foot.textAlign = Paint.Align.RIGHT
        c.drawText("Verify critical dimensions prior to cutting.", PAGE_W - 28f, PAGE_H - 14f, foot)

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        // Share via Android FileProvider
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Flat Pattern Pro — ${result.titleEn}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share PDF Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }
}
