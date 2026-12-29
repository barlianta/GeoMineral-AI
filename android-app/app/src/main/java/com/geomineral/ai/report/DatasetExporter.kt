package com.geomineral.ai.report

import android.content.Context
import com.geomineral.ai.model.GeoAnalysisResult
import com.google.gson.GsonBuilder
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Strategi Dataset AI (Bagian 6):
 * Mengekspor koleksi sampel terverifikasi menjadi paket ZIP terstruktur siap latih (PyTorch -> LiteRT):
 * - images/<kelas_batuan>/<sample_code>.jpg
 * - labels.csv (UTF-8 BOM, siap buka di Excel & pandas)
 * - metadata.json (detail 8 karakteristik visual, uji lapangan, GPS, sumber referensi)
 */
object DatasetExporter {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    fun exportVerifiedDatasetZip(
        context: Context,
        results: List<GeoAnalysisResult>,
        verifiedOnly: Boolean = true
    ): File {
        val targetList = if (verifiedOnly) {
            results.filter { it.verifiedLabel?.isVerified == true }
        } else {
            results
        }

        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        val tag = if (verifiedOnly) "Verified" else "All"
        val zipFile = File(reportsDir, "GeoMineral_Dataset_${tag}_${System.currentTimeMillis()}.zip")

        val csvBuilder = StringBuilder().apply {
            append('\uFEFF')
            appendLine(
                "image_rel_path,sample_code,rock_label,rock_group,minerals_label,is_verified,reference_source,verifier,streak,hardness,hcl_reaction,magnetism,specific_gravity,latitude,longitude,captured_at"
            )
        }

        val metadataItems = mutableListOf<Map<String, Any?>>()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            for (item in targetList) {
                val verified = item.verifiedLabel?.takeIf { it.isVerified }
                val rockLabel = (verified?.verifiedRockName?.takeIf { it.isNotBlank() }
                    ?: item.primaryRock.rockName)
                val rockGroup = (verified?.verifiedRockGroup?.displayName
                    ?: item.primaryRock.rockGroup.displayName)
                val mineralsLabel = (verified?.verifiedMinerals?.takeIf { it.isNotBlank() }
                    ?: item.mineralCandidates.take(3).joinToString("; ") { it.name })
                val classFolder = sanitizeClassName(rockLabel)
                val relImagePath = "images/$classFolder/${item.sampleCode}.jpg"

                val imgFile = File(item.imagePath)
                if (imgFile.exists()) {
                    zos.putNextEntry(ZipEntry(relImagePath))
                    FileInputStream(imgFile).use { fis ->
                        fis.copyTo(zos)
                    }
                    zos.closeEntry()
                }

                csvBuilder.appendLine(
                    listOf(
                        relImagePath,
                        item.sampleCode,
                        rockLabel,
                        rockGroup,
                        mineralsLabel,
                        (verified != null).toString(),
                        verified?.referenceSource ?: "Prediksi AI",
                        verified?.verifierName ?: "",
                        item.supplementaryTests.streak,
                        item.supplementaryTests.hardness,
                        item.supplementaryTests.hclReaction,
                        item.supplementaryTests.magnetism,
                        item.supplementaryTests.specificGravity,
                        item.latitude?.toString() ?: "",
                        item.longitude?.toString() ?: "",
                        dateFmt.format(Date(item.timestampMillis))
                    ).joinToString(",") { esc(it) }
                )

                metadataItems.add(
                    mapOf(
                        "image_rel_path" to relImagePath,
                        "sample_code" to item.sampleCode,
                        "rock_label" to rockLabel,
                        "rock_group" to rockGroup,
                        "minerals_label" to mineralsLabel,
                        "is_verified" to (verified != null),
                        "reference_source" to (verified?.referenceSource ?: "Prediksi AI"),
                        "verifier" to (verified?.verifierName ?: ""),
                        "visual_characteristics" to item.visualCharacteristics,
                        "supplementary_tests" to item.supplementaryTests,
                        "latitude" to item.latitude,
                        "longitude" to item.longitude,
                        "field_location" to item.fieldLocationName
                    )
                )
            }

            // Write labels.csv into ZIP
            zos.putNextEntry(ZipEntry("labels.csv"))
            zos.write(csvBuilder.toString().toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // Write metadata.json into ZIP
            val gson = GsonBuilder().setPrettyPrinting().create()
            val metaJson = gson.toJson(
                mapOf(
                    "dataset_name" to "GeoMineral AI Hand Specimen Dataset",
                    "exported_at" to dateFmt.format(Date()),
                    "total_samples" to targetList.size,
                    "samples" to metadataItems
                )
            )
            zos.putNextEntry(ZipEntry("metadata.json"))
            zos.write(metaJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        return zipFile
    }

    private fun sanitizeClassName(name: String): String =
        name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "unknown" }

    private fun esc(value: String): String {
        val clean = value.replace("\"", "\"\"").replace("\n", " ")
        return "\"$clean\""
    }
}
