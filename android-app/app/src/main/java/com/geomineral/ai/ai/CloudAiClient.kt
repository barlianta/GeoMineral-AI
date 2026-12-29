package com.geomineral.ai.ai

import android.graphics.Bitmap
import android.util.Base64
import com.geomineral.ai.model.AnalysisStatus
import com.geomineral.ai.model.MineralCandidate
import com.geomineral.ai.model.RockGroup
import com.geomineral.ai.model.RockPrediction
import com.geomineral.ai.model.SupplementaryFieldTests
import com.geomineral.ai.model.VisualCharacteristics
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class CloudAnalysisPayload(
    val visualCharacteristics: VisualCharacteristics,
    val mineralCandidates: List<MineralCandidate>,
    val primaryRock: RockPrediction,
    val alternativeRocks: List<RockPrediction>,
    val overallConfidence: Int,
    val status: AnalysisStatus,
    val recommendedTests: List<String>,
    val engineLabel: String
)

data class CloudCallResult(
    val payload: CloudAnalysisPayload? = null,
    val errorReason: String? = null
)

/**
 * Cloud AI Engine (Mode Hybrid Online):
 * 1. Gemini Vision API (gemini-2.5-flash dengan fallback gemini-2.0-flash)
 *    menggunakan protokol diagnostik petrologi & mineralogi berdasarkan
 *    Simon & Schuster's Guide to Rocks and Minerals (1978, ISBN 9780671244170), Mindat, RRUFF, dan USGS.
 * 2. Server FastAPI + PyTorch khusus melalui REST API.
 */
object CloudAiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(50, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun analyzeWithGemini(
        bitmap: Bitmap,
        apiKey: String,
        supplementaryTests: SupplementaryFieldTests,
        confidenceThreshold: Int
    ): CloudCallResult {
        if (apiKey.isBlank()) {
            return CloudCallResult(errorReason = "Gemini API Key belum diisi di Pengaturan.")
        }

        val jpegBytes = bitmapToJpeg(bitmap, 1280, 88)
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val extraTestInfo = if (supplementaryTests.hasAnyInput()) {
            """
            Data pengujian lapangan tambahan dari pengguna (PRIORITASKAN data uji fisik ini):
            - Warna gores (Streak): ${supplementaryTests.streak.ifBlank { "-" }}
            - Kekerasan Mohs: ${supplementaryTests.hardness.ifBlank { "-" }}
            - Reaksi HCl 10%: ${supplementaryTests.hclReaction.ifBlank { "-" }}
            - Magnetisme: ${supplementaryTests.magnetism.ifBlank { "-" }}
            - Berat jenis relatif: ${supplementaryTests.specificGravity.ifBlank { "-" }}
            - Catatan: ${supplementaryTests.additionalNotes.ifBlank { "-" }}
            """.trimIndent()
        } else {
            "Belum ada data pengujian lapangan tambahan."
        }

        val prompt = """
            Anda adalah sistem GeoMineral AI — ahli petrologi dan mineralogi lapangan yang ketat mengikuti prinsip ilmiah dari:
            - Simon & Schuster's Guide to Rocks and Minerals (1978, ISBN 9780671244170)
            - Mindat.org, RRUFF Project, dan USGS.

            Tugas: Analisis foto hand specimen batuan/mineral ini secara objektif dan akurat dalam Bahasa Indonesia.
            $extraTestInfo

            PROTOKOL DIAGNOSTIK KETAT:
            1. Fokus HANYA pada sampel batuan/mineral di tengah foto; abaikan meja, tangan, kertas, atau latar belakang.
            2. Tentukan dulu apakah objek benar-benar batuan/mineral. Jika bukan batuan/mineral atau foto terlalu buram, set "sufficient_evidence": false, overall_confidence <= 35, dan jelaskan di petrology_description.
            3. Analisis sistematis:
               - Kelompok Batuan: Beku (tekstur faneritik/afanitik/porfiritik/vesikuler & indeks warna felsik-intermediet-mafik), Sedimen (klastik/butiran/perlapisan/fosil/karbonat), atau Metamorf (foliasi sabak/sekis/gneisik atau non-foliasi granoblastik marmer/kuarsit).
               - Mineral: identifikasi hanya mineral yang benar-benar didukung oleh kenampakan visual (warna, kilap, habit kristal, belahan, alterasi) dan uji fisik jika ada.
            4. Jujur terhadap batasan visual: jika dua batuan/mineral sangat mirip secara visual tanpa uji fisik (misal kuarsit vs marmer vs batugamping putih, atau basalt vs andesit gelap vs sabak), berikan confidence yang realistis dan set "sufficient_evidence": false agar pengguna melakukan pengujian tambahan (HCl, Mohs, streak, magnet).

            Balas HANYA JSON valid tanpa markdown dengan struktur tepat berikut:
            {
              "visual_characteristics": {
                "primary_secondary_color": "...",
                "rock_texture": "...",
                "relative_grain_size": "...",
                "crystal_habit": "...",
                "rock_structure": "...",
                "mineral_distribution": "...",
                "alteration_features": "...",
                "metallic_non_metallic": "..."
              },
              "minerals": [
                {
                  "name": "Kuarsa",
                  "formula": "SiO2",
                  "category": "Mineral Utama",
                  "confidence": 82,
                  "luster": "Kilap kaca",
                  "crystal_habit": "Granular",
                  "visual_notes": "..."
                }
              ],
              "primary_rock": {
                "rock_name": "Granit",
                "rock_group": "BEKU",
                "confidence": 80,
                "petrology_description": "...",
                "mineral_association": "Kuarsa, Ortoklas, Biotit",
                "geological_origin": "..."
              },
              "alternative_rocks": [
                {
                  "rock_name": "Diorit",
                  "rock_group": "BEKU",
                  "confidence": 55,
                  "petrology_description": "...",
                  "mineral_association": "Plagioklas, Hornblenda",
                  "geological_origin": "..."
                }
              ],
              "overall_confidence": 80,
              "sufficient_evidence": true,
              "recommended_tests": ["Uji kekerasan Mohs", "Uji HCl 10%"]
            }
            Nilai rock_group HARUS salah satu dari: BEKU, SEDIMEN, METAMORF, TIDAK_PASTI.
        """.trimIndent()

        val requestJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", prompt))
                            .put(
                                JSONObject().put(
                                    "inline_data",
                                    JSONObject()
                                        .put("mime_type", "image/jpeg")
                                        .put("data", b64)
                                )
                            )
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.15)
                    .put("responseMimeType", "application/json")
            )
        }

        val modelsToTry = listOf("gemini-2.5-flash", "gemini-2.0-flash")
        var lastErr = "Tidak dapat menghubungi Gemini API."

        for (modelName in modelsToTry) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .post(requestJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            try {
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        lastErr = "Gemini ($modelName) HTTP ${resp.code}"
                        return@use
                    }
                    val root = JSONObject(body)
                    val text = root
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                    val parsed = parseStructuredJson(text, confidenceThreshold, "Cloud AI — $modelName")
                    return CloudCallResult(payload = parsed)
                }
            } catch (e: Exception) {
                lastErr = e.localizedMessage ?: "Koneksi jaringan gagal"
            }
        }
        return CloudCallResult(errorReason = lastErr)
    }

    fun analyzeWithFastApi(
        bitmap: Bitmap,
        baseUrl: String,
        supplementaryTests: SupplementaryFieldTests,
        confidenceThreshold: Int
    ): CloudCallResult {
        if (baseUrl.isBlank()) {
            return CloudCallResult(errorReason = "URL Server FastAPI belum diisi.")
        }
        val cleanUrl = baseUrl.trimEnd('/') + "/api/v1/analyze"
        val jpegBytes = bitmapToJpeg(bitmap, 1280, 88)

        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                "hand_specimen.jpg",
                jpegBytes.toRequestBody("image/jpeg".toMediaType())
            )
            .addFormDataPart("streak", supplementaryTests.streak)
            .addFormDataPart("hardness", supplementaryTests.hardness)
            .addFormDataPart("hcl_reaction", supplementaryTests.hclReaction)
            .addFormDataPart("magnetism", supplementaryTests.magnetism)
            .addFormDataPart("specific_gravity", supplementaryTests.specificGravity)
            .build()

        val request = Request.Builder()
            .url(cleanUrl)
            .post(multipart)
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return CloudCallResult(errorReason = "Server FastAPI HTTP ${resp.code}")
                }
                val body = resp.body?.string() ?: return CloudCallResult(errorReason = "Respons kosong dari server")
                CloudCallResult(
                    payload = parseStructuredJson(body, confidenceThreshold, "Cloud AI — Server FastAPI/PyTorch")
                )
            }
        } catch (e: Exception) {
            CloudCallResult(errorReason = e.localizedMessage ?: "Gagal terhubung ke server FastAPI")
        }
    }

    private fun parseStructuredJson(
        rawJson: String,
        confidenceThreshold: Int,
        engineLabel: String
    ): CloudAnalysisPayload {
        val clean = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(clean)
        val vc = obj.getJSONObject("visual_characteristics")
        val visual = VisualCharacteristics(
            primarySecondaryColor = vc.optString("primary_secondary_color", "-"),
            rockTexture = vc.optString("rock_texture", "-"),
            relativeGrainSize = vc.optString("relative_grain_size", "-"),
            crystalHabit = vc.optString("crystal_habit", "-"),
            rockStructure = vc.optString("rock_structure", "-"),
            mineralDistribution = vc.optString("mineral_distribution", "-"),
            alterationFeatures = vc.optString("alteration_features", "-"),
            metallicNonMetallic = vc.optString("metallic_non_metallic", "-")
        )

        val minerals = mutableListOf<MineralCandidate>()
        val mArr = obj.optJSONArray("minerals") ?: JSONArray()
        for (i in 0 until mArr.length()) {
            val m = mArr.getJSONObject(i)
            minerals.add(
                MineralCandidate(
                    name = m.optString("name", "Mineral"),
                    formula = m.optString("formula", "-"),
                    category = m.optString("category", "Mineral Utama"),
                    confidence = m.optInt("confidence", 60).coerceIn(1, 100),
                    luster = m.optString("luster", "-"),
                    crystalHabit = m.optString("crystal_habit", "-"),
                    visualNotes = m.optString("visual_notes", "")
                )
            )
        }

        fun parseRock(r: JSONObject): RockPrediction {
            val group = runCatching {
                RockGroup.valueOf(r.optString("rock_group", "TIDAK_PASTI").uppercase())
            }.getOrDefault(RockGroup.TIDAK_PASTI)
            return RockPrediction(
                rockName = r.optString("rock_name", "Belum Dapat Ditentukan"),
                rockGroup = group,
                confidence = r.optInt("confidence", 60).coerceIn(1, 100),
                petrologyDescription = r.optString("petrology_description", "-"),
                mineralAssociation = r.optString("mineral_association", "-"),
                geologicalOrigin = r.optString("geological_origin", "-")
            )
        }

        val primary = parseRock(obj.getJSONObject("primary_rock"))
        val alts = mutableListOf<RockPrediction>()
        val aArr = obj.optJSONArray("alternative_rocks") ?: JSONArray()
        for (i in 0 until aArr.length()) {
            alts.add(parseRock(aArr.getJSONObject(i)))
        }

        val overall = obj.optInt("overall_confidence", primary.confidence).coerceIn(1, 100)
        val sufficient = obj.optBoolean("sufficient_evidence", overall >= confidenceThreshold) &&
            overall >= confidenceThreshold
        val status = if (sufficient) AnalysisStatus.TERIDENTIFIKASI else AnalysisStatus.BELUM_DAPAT_DITENTUKAN

        val tests = mutableListOf<String>()
        val tArr = obj.optJSONArray("recommended_tests") ?: JSONArray()
        for (i in 0 until tArr.length()) {
            tests.add(tArr.getString(i))
        }

        return CloudAnalysisPayload(
            visualCharacteristics = visual,
            mineralCandidates = minerals,
            primaryRock = primary,
            alternativeRocks = alts,
            overallConfidence = overall,
            status = status,
            recommendedTests = tests,
            engineLabel = engineLabel
        )
    }

    private fun bitmapToJpeg(bitmap: Bitmap, maxDim: Int, quality: Int): ByteArray {
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
        val target = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        target.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (target != bitmap) target.recycle()
        return out.toByteArray()
    }
}
