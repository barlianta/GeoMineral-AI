package com.geomineral.ai.report

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.geomineral.ai.model.GeoAnalysisResult
import com.geomineral.ai.util.ImageStorageHelper
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Modul Laporan Geologi:
 * - Export Laporan PDF lengkap (dengan foto hand specimen, 8 karakteristik visual, komposisi mineral, klasifikasi batuan, uji tambahan).
 * - Export CSV kompatibel Microsoft Excel (UTF-8 BOM) untuk 1 sampel atau seluruh riwayat.
 */
object ReportExporter {

    private val dateFmt = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID"))

    fun exportPdf(context: Context, result: GeoAnalysisResult): File {
        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "Laporan_${result.sampleCode}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595   // A4 pt
        val pageHeight = 842
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val margin = 36f
        val contentWidth = pageWidth - margin * 2
        var y = 42f

        val headerBgPaint = Paint().apply { color = Color.rgb(27, 67, 50) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(216, 243, 220)
            textSize = 10f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(27, 67, 50)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(33, 37, 41)
            textSize = 9.5f
            isAntiAlias = true
        }
        val boldBodyPaint = Paint().apply {
            color = Color.rgb(33, 37, 41)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(108, 117, 125)
            textSize = 8.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(210, 220, 215)
            strokeWidth = 1f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                pdf.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 42f
            }
        }

        fun drawWrappedText(text: String, paint: Paint, x: Float, maxW: Float, lineHeight: Float = 13.5f) {
            val words = text.split(" ")
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) > maxW && current.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText(current.toString(), x, y, paint)
                    y += lineHeight
                    current = StringBuilder(word)
                } else {
                    current = StringBuilder(candidate)
                }
            }
            if (current.isNotEmpty()) {
                ensureSpace(lineHeight)
                canvas.drawText(current.toString(), x, y, paint)
                y += lineHeight
            }
        }

        // Header banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, headerBgPaint)
        canvas.drawText("GEOMINERAL AI — LAPORAN GEOLOGI", margin, 34f, titlePaint)
        canvas.drawText(
            "Kode Sampel: ${result.sampleCode}  |  Tanggal: ${dateFmt.format(Date(result.timestampMillis))}",
            margin,
            54f,
            subtitlePaint
        )
        y = 96f

        // Specimen thumbnail + summary metadata side-by-side
        val bmp = ImageStorageHelper.loadScaledBitmap(result.imagePath, 420)
        val thumbSize = 115
        if (bmp != null) {
            val destRect = Rect(margin.toInt(), y.toInt(), (margin + thumbSize).toInt(), (y + thumbSize).toInt())
            val srcSize = minOf(bmp.width, bmp.height)
            val srcLeft = (bmp.width - srcSize) / 2
            val srcTop = (bmp.height - srcSize) / 2
            val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSize, srcTop + srcSize)
            canvas.drawBitmap(bmp, srcRect, destRect, null)
            bmp.recycle()
        }

        val metaX = if (bmp != null) margin + thumbSize + 16f else margin
        val metaW = pageWidth - metaX - margin
        val savedY = y
        y += 12f
        fun drawMetaLine(label: String, value: String) {
            drawWrappedText(
                "$label: $value",
                if (label == "Klasifikasi Utama") boldBodyPaint else bodyPaint,
                metaX,
                metaW,
                14f
            )
        }
        drawMetaLine("Klasifikasi Utama", "${result.primaryRock.rockName} (${result.primaryRock.rockGroup.displayName})")
        drawMetaLine("Status", result.status.displayName)
        drawMetaLine("Tingkat Keyakinan", "${result.overallConfidence}%")
        drawMetaLine("Mesin AI", result.engineUsed)
        drawMetaLine(
            "Koordinat GPS",
            if (result.latitude != null && result.longitude != null) {
                String.format(Locale.US, "%.6f, %.6f", result.latitude, result.longitude)
            } else {
                "Tidak direkam"
            }
        )
        drawMetaLine("Lokasi Lapangan", result.fieldLocationName.ifBlank { "-" })
        drawMetaLine("Kualitas Foto", result.qualityResult.statusLabel)

        y = maxOf(savedY + thumbSize + 18f, y + 10f)
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 18f

        // Section 1: 8 Visual Characteristics
        ensureSpace(24f)
        canvas.drawText("1. ANALISIS KARAKTERISTIK VISUAL (8 PARAMETER)", margin, y, sectionPaint)
        y += 16f
        val vc = result.visualCharacteristics
        val visualItems = listOf(
            "Warna Primer & Sekunder" to vc.primarySecondaryColor,
            "Tekstur Batuan" to vc.rockTexture,
            "Ukuran Butir Relatif" to vc.relativeGrainSize,
            "Bentuk & Kenampakan Kristal" to vc.crystalHabit,
            "Struktur Batuan" to vc.rockStructure,
            "Distribusi Mineral Visual" to vc.mineralDistribution,
            "Kenampakan Alterasi" to vc.alterationFeatures,
            "Ciri Logam / Nonlogam" to vc.metallicNonMetallic
        )
        for ((label, value) in visualItems) {
            drawWrappedText("• $label: $value", bodyPaint, margin, contentWidth)
        }
        y += 10f

        // Section 2: Candidate Minerals
        ensureSpace(24f)
        canvas.drawText("2. KANDIDAT MINERAL PENYUSUN", margin, y, sectionPaint)
        y += 16f
        for (m in result.mineralCandidates) {
            drawWrappedText(
                "• ${m.name} (${m.formula}) — ${m.category} | Keyakinan: ${m.confidence}% | ${m.luster}",
                boldBodyPaint,
                margin,
                contentWidth
            )
            drawWrappedText("  Habit: ${m.crystalHabit}. ${m.visualNotes}", mutedPaint, margin + 8f, contentWidth - 8f, 12f)
        }
        y += 10f

        // Section 3: Rock Classification & Petrology
        ensureSpace(24f)
        canvas.drawText("3. KLASIFIKASI BATUAN & DESKRIPSI PETROLOGI", margin, y, sectionPaint)
        y += 16f
        drawWrappedText("Batuan Utama: ${result.primaryRock.rockName} — Kelompok ${result.primaryRock.rockGroup.displayName}", boldBodyPaint, margin, contentWidth)
        drawWrappedText("Asosiasi Mineral: ${result.primaryRock.mineralAssociation}", bodyPaint, margin, contentWidth)
        drawWrappedText("Deskripsi Petrologi: ${result.primaryRock.petrologyDescription}", bodyPaint, margin, contentWidth)
        drawWrappedText("Genesa / Asal Geologi: ${result.primaryRock.geologicalOrigin}", bodyPaint, margin, contentWidth)
        if (result.alternativeRocks.isNotEmpty()) {
            val altStr = result.alternativeRocks.joinToString(", ") { "${it.rockName} (${it.confidence}%)" }
            drawWrappedText("Kandidat Alternatif: $altStr", mutedPaint, margin, contentWidth)
        }
        y += 10f

        // Section 4: Supplementary Field Tests
        ensureSpace(24f)
        canvas.drawText("4. PENGUJIAN TAMBAHAN & CATATAN LAPANGAN", margin, y, sectionPaint)
        y += 16f
        val st = result.supplementaryTests
        if (st.hasAnyInput()) {
            drawWrappedText("• Warna Gores (Streak): ${st.streak.ifBlank { "-" }}", bodyPaint, margin, contentWidth)
            drawWrappedText("• Kekerasan Mohs: ${st.hardness.ifBlank { "-" }}", bodyPaint, margin, contentWidth)
            drawWrappedText("• Reaksi HCl 10%: ${st.hclReaction.ifBlank { "-" }}", bodyPaint, margin, contentWidth)
            drawWrappedText("• Magnetisme: ${st.magnetism.ifBlank { "-" }}", bodyPaint, margin, contentWidth)
            drawWrappedText("• Berat Jenis Relatif: ${st.specificGravity.ifBlank { "-" }}", bodyPaint, margin, contentWidth)
            if (st.additionalNotes.isNotBlank()) {
                drawWrappedText("• Catatan Uji: ${st.additionalNotes}", bodyPaint, margin, contentWidth)
            }
        } else {
            drawWrappedText("Belum dilakukan pengujian lapangan tambahan. Rekomendasi pengujian:", bodyPaint, margin, contentWidth)
            for (rec in result.recommendedTests) {
                drawWrappedText("  - $rec", mutedPaint, margin + 6f, contentWidth - 6f)
            }
        }
        if (result.fieldNotes.isNotBlank()) {
            drawWrappedText("Catatan Sampel Lapangan: ${result.fieldNotes}", bodyPaint, margin, contentWidth)
        }
        y += 12f

        // Scientific disclaimer
        ensureSpace(36f)
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 14f
        drawWrappedText(result.scientificLimitationNote, mutedPaint, margin, contentWidth, 12f)

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun exportCsv(context: Context, results: List<GeoAnalysisResult>, filenamePrefix: String = "GeoMineral_Data"): File {
        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "${filenamePrefix}_${System.currentTimeMillis()}.csv")

        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Indonesian characters cleanly
        sb.append('\uFEFF')
        sb.appendLine(
            listOf(
                "Kode Sampel",
                "Tanggal",
                "Nama Batuan",
                "Kelompok Batuan",
                "Keyakinan (%)",
                "Status",
                "Kandidat Mineral",
                "Warna Primer/Sekunder",
                "Tekstur",
                "Ukuran Butir",
                "Struktur",
                "Alterasi",
                "Logam/Nonlogam",
                "Streak",
                "Kekerasan Mohs",
                "Reaksi HCl",
                "Magnetisme",
                "Latitude",
                "Longitude",
                "Lokasi Lapangan",
                "Mesin AI"
            ).joinToString(",") { escapeCsv(it) }
        )

        for (r in results) {
            val mineralsStr = r.mineralCandidates.joinToString("; ") { "${it.name} (${it.confidence}%)" }
            sb.appendLine(
                listOf(
                    r.sampleCode,
                    dateFmt.format(Date(r.timestampMillis)),
                    r.primaryRock.rockName,
                    r.primaryRock.rockGroup.displayName,
                    r.overallConfidence.toString(),
                    r.status.displayName,
                    mineralsStr,
                    r.visualCharacteristics.primarySecondaryColor,
                    r.visualCharacteristics.rockTexture,
                    r.visualCharacteristics.relativeGrainSize,
                    r.visualCharacteristics.rockStructure,
                    r.visualCharacteristics.alterationFeatures,
                    r.visualCharacteristics.metallicNonMetallic,
                    r.supplementaryTests.streak,
                    r.supplementaryTests.hardness,
                    r.supplementaryTests.hclReaction,
                    r.supplementaryTests.magnetism,
                    r.latitude?.toString() ?: "",
                    r.longitude?.toString() ?: "",
                    r.fieldLocationName,
                    r.engineUsed
                ).joinToString(",") { escapeCsv(it) }
            )
        }

        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"").replace("\n", " ")
        return "\"$clean\""
    }
}
