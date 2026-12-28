package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.todayIsoDate
import java.io.File
import java.io.FileOutputStream

enum class ReportType(val label: String) {
    INVENTARIS("Laporan Inventaris Keseluruhan"),
    BARANG_MASUK("Laporan Barang Masuk"),
    PEMBELIAN("Laporan Pembelian"),
    PENGELUARAN("Laporan Pengeluaran"),
    PEMINJAMAN("Laporan Peminjaman"),
    PENGEMBALIAN("Laporan Pengembalian"),
    BARANG_RUSAK("Laporan Barang Rusak"),
    PEMELIHARAAN("Laporan Pemeliharaan")
}

data class ReportTable(
    val title: String,
    val filterSummary: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val footerSummary: String
)

object ReportExporter {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    /**
     * Exports a formatted multi-page PDF with SMK Bogor Muhiddin School Navy Blue & Gold letterhead.
     */
    fun exportPdf(context: Context, report: ReportTable): File {
        val doc = PdfDocument()
        val pageWidth = 842 // A4 Landscape for spacious tabular reports
        val pageHeight = 595
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(11, 29, 58) }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(200, 162, 77) }
        val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(244, 246, 250) }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 218, 230)
            strokeWidth = 0.8f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(227, 193, 110)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val reportTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(11, 29, 58)
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
        }

        val colCount = report.headers.size.coerceAtLeast(1)
        val colWidth = contentWidth / colCount
        val rowHeight = 20f

        var pageNum = 1
        var y = 0f
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null

        fun startPage(): Canvas {
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            page = doc.startPage(info)
            val c = page!!.canvas
            c.drawColor(Color.WHITE)

            // Navy & Gold Letterhead
            c.drawRect(0f, 0f, pageWidth.toFloat(), 62f, navyPaint)
            c.drawRect(0f, 62f, pageWidth.toFloat(), 66f, goldPaint)
            c.drawText("SIM SARPRAS — SMK BOGOR MUHIDDIN SCHOOL", margin, 29f, titlePaint)
            c.drawText(
                "Pengelolaan Sarana dan Prasarana yang Terintegrasi, Transparan, dan Profesional.",
                margin,
                47f,
                subtitlePaint
            )
            val dateLabel = "Dicetak: ${todayIsoDate()}"
            c.drawText(dateLabel, pageWidth - margin - subtitlePaint.measureText(dateLabel), 47f, subtitlePaint)

            y = 90f
            c.drawText(report.title, margin, y, reportTitlePaint)
            y += 14f
            c.drawText(report.filterSummary, margin, y, mutedPaint)
            y += 16f

            // Table Header
            c.drawRect(margin, y, margin + contentWidth, y + rowHeight + 2f, navyPaint)
            report.headers.forEachIndexed { idx, h ->
                val tx = margin + idx * colWidth + 4f
                c.drawText(ellipsize(h, headerTextPaint, colWidth - 8f), tx, y + 14f, headerTextPaint)
            }
            y += rowHeight + 2f
            return c
        }

        fun finishPage(c: Canvas, isLast: Boolean) {
            if (isLast) {
                if (y > pageHeight - 95f) {
                    doc.finishPage(page)
                    pageNum++
                    val nc = startPage()
                    drawFooter(nc, report.footerSummary, margin, pageWidth, pageHeight, navyPaint, bodyPaint, mutedPaint)
                    doc.finishPage(page)
                    return
                }
                drawFooter(c, report.footerSummary, margin, pageWidth, pageHeight, navyPaint, bodyPaint, mutedPaint)
            }
            c.drawText("Halaman $pageNum", pageWidth - margin - 52f, pageHeight - 16f, mutedPaint)
            doc.finishPage(page)
        }

        canvas = startPage()
        if (report.rows.isEmpty()) {
            canvas!!.drawText("Tidak ada data yang sesuai dengan filter laporan.", margin + 6f, y + 18f, mutedPaint)
            y += 28f
        } else {
            report.rows.forEachIndexed { rowIdx, row ->
                if (y + rowHeight > pageHeight - 85f) {
                    finishPage(canvas!!, isLast = false)
                    pageNum++
                    canvas = startPage()
                }
                if (rowIdx % 2 == 1) {
                    canvas!!.drawRect(margin, y, margin + contentWidth, y + rowHeight, altRowPaint)
                }
                row.forEachIndexed { colIdx, cell ->
                    val tx = margin + colIdx * colWidth + 4f
                    canvas!!.drawText(ellipsize(cell, bodyPaint, colWidth - 8f), tx, y + 13f, bodyPaint)
                }
                canvas!!.drawLine(margin, y + rowHeight, margin + contentWidth, y + rowHeight, linePaint)
                y += rowHeight
            }
        }
        finishPage(canvas!!, isLast = true)

        val safeName = report.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val outFile = File(exportsDir(context), "${safeName}_${todayIsoDate()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    private fun drawFooter(
        c: Canvas,
        summary: String,
        margin: Float,
        pageWidth: Int,
        pageHeight: Int,
        navyPaint: Paint,
        bodyPaint: Paint,
        mutedPaint: Paint
    ) {
        val sigTop = pageHeight - 78f
        c.drawText(summary, margin, sigTop, Paint(bodyPaint).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = navyPaint.color
            textSize = 9.5f
        })
        val sigX = pageWidth - margin - 180f
        c.drawText("Bogor, ${todayIsoDate()}", sigX, sigTop, mutedPaint)
        c.drawText("Wakil Kepala Sekolah Bidang Sarpras", sigX, sigTop + 13f, mutedPaint)
        c.drawText("___________________________", sigX, sigTop + 44f, mutedPaint)
        c.drawText("SMK Bogor Muhiddin School", sigX, sigTop + 56f, mutedPaint)
    }

    /**
     * Exports a UTF-8 BOM CSV file that opens cleanly in Microsoft Excel & Google Sheets.
     */
    fun exportExcelCsv(context: Context, report: ReportTable): File {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel
        sb.appendLine(csvEscape("SIM SARPRAS - SMK BOGOR MUHIDDIN SCHOOL"))
        sb.appendLine(csvEscape(report.title))
        sb.appendLine(csvEscape(report.filterSummary))
        sb.appendLine()
        sb.appendLine(report.headers.joinToString(",") { csvEscape(it) })
        report.rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { csvEscape(it) })
        }
        sb.appendLine()
        sb.appendLine(csvEscape(report.footerSummary))

        val safeName = report.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val outFile = File(exportsDir(context), "${safeName}_${todayIsoDate()}.csv")
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        return outFile
    }

    fun exportJsonBackupFile(context: Context, jsonContent: String): File {
        val outFile = File(exportsDir(context), "backup_sim_sarpras_${todayIsoDate()}.json")
        outFile.writeText(jsonContent, Charsets.UTF_8)
        return outFile
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
