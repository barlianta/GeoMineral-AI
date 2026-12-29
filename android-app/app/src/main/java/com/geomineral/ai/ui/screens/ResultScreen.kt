package com.geomineral.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.geomineral.ai.data.GeologicalKnowledgeDatabase
import com.geomineral.ai.data.SavedScan
import com.geomineral.ai.data.ScientificReferences
import com.geomineral.ai.model.AnalysisStatus
import com.geomineral.ai.model.SupplementaryFieldTests
import com.geomineral.ai.model.VerifiedSampleLabel
import com.geomineral.ai.report.ReportExporter
import com.geomineral.ai.ui.theme.GeoAmber
import com.geomineral.ai.ui.theme.GeoAmberLight
import com.geomineral.ai.ui.theme.GeoBlue
import com.geomineral.ai.ui.theme.GeoBlueLight
import com.geomineral.ai.ui.theme.GeoEmerald
import com.geomineral.ai.ui.theme.GeoEmeraldDark
import com.geomineral.ai.ui.theme.GeoMintLight
import com.geomineral.ai.ui.theme.GeoMutedText
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    scan: SavedScan,
    isAnalyzing: Boolean,
    onBack: () -> Unit,
    onSubmitSupplementaryTests: (SupplementaryFieldTests) -> Unit,
    onSaveVerifiedLabel: (VerifiedSampleLabel) -> Unit
) {
    val context = LocalContext.current
    val result = scan.result
    val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))

    var streak by remember(scan.id, result.supplementaryTests) { mutableStateOf(result.supplementaryTests.streak) }
    var hardness by remember(scan.id, result.supplementaryTests) { mutableStateOf(result.supplementaryTests.hardness) }
    var hcl by remember(scan.id, result.supplementaryTests) { mutableStateOf(result.supplementaryTests.hclReaction) }
    var magnetism by remember(scan.id, result.supplementaryTests) { mutableStateOf(result.supplementaryTests.magnetism) }
    var specificGravity by remember(scan.id, result.supplementaryTests) { mutableStateOf(result.supplementaryTests.specificGravity) }
    var testNotes by remember(scan.id, result.supplementaryTests) { mutableStateOf(result.supplementaryTests.additionalNotes) }
    var showTestForm by remember(scan.id, result.status) {
        mutableStateOf(result.status == AnalysisStatus.BELUM_DAPAT_DITENTUKAN)
    }

    val existingVerified = result.verifiedLabel
    var showVerifyForm by remember(scan.id) { mutableStateOf(false) }
    var verifiedRockName by remember(scan.id, existingVerified) {
        mutableStateOf(existingVerified?.verifiedRockName?.ifBlank { result.primaryRock.rockName } ?: result.primaryRock.rockName)
    }
    var verifiedMinerals by remember(scan.id, existingVerified) {
        mutableStateOf(
            existingVerified?.verifiedMinerals?.ifBlank {
                result.mineralCandidates.take(3).joinToString(", ") { it.name }
            } ?: result.mineralCandidates.take(3).joinToString(", ") { it.name }
        )
    }
    var referenceSource by remember(scan.id, existingVerified) {
        mutableStateOf(existingVerified?.referenceSource ?: "Koleksi Sampel Sendiri")
    }
    var verifierName by remember(scan.id, existingVerified) {
        mutableStateOf(existingVerified?.verifierName ?: "")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("Laporan Identifikasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(result.sampleCode, style = MaterialTheme.typography.labelSmall, color = GeoMutedText)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo + Primary Rock Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        ) {
                            AsyncImage(
                                model = File(result.imagePath),
                                contentDescription = result.primaryRock.rockName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = if (result.status == AnalysisStatus.TERIDENTIFIKASI) GeoEmeraldDark else GeoAmber,
                                shape = RoundedCornerShape(bottomEnd = 12.dp),
                                modifier = Modifier.align(Alignment.TopStart)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (result.status == AnalysisStatus.TERIDENTIFIKASI) {
                                            Icons.Default.CheckCircle
                                        } else {
                                            Icons.Default.Warning
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = result.status.displayName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = result.primaryRock.rockName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${result.primaryRock.rockGroup.displayName} (${result.primaryRock.rockGroup.englishName})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GeoEmerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Surface(
                                    color = if (result.status == AnalysisStatus.TERIDENTIFIKASI) GeoMintLight else GeoAmberLight,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${result.overallConfidence}%",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (result.status == AnalysisStatus.TERIDENTIFIKASI) GeoEmeraldDark else GeoAmber
                                        )
                                        Text(
                                            text = "Keyakinan",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GeoMutedText
                                        )
                                    }
                                }
                            }

                            Text(
                                text = result.primaryRock.petrologyDescription,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            HorizontalDivider()

                            Text(
                                text = "Mesin AI: ${result.engineUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GeoMutedText
                            )
                            Text(
                                text = "Waktu: ${fmt.format(Date(result.timestampMillis))}" +
                                    if (result.latitude != null && result.longitude != null) {
                                        " • GPS: ${String.format(Locale.US, "%.5f, %.5f", result.latitude, result.longitude)}"
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography.labelSmall,
                                color = GeoMutedText
                            )

                            // Export Report Buttons (PDF & Excel/CSV)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val pdfFile = ReportExporter.exportPdf(context, result)
                                        ReportExporter.shareFile(
                                            context,
                                            pdfFile,
                                            "application/pdf",
                                            "Laporan Geologi ${result.sampleCode}"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GeoEmeraldDark),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export PDF")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val csvFile = ReportExporter.exportCsv(context, listOf(result), "Sampel_${result.sampleCode}")
                                        ReportExporter.shareFile(
                                            context,
                                            csvFile,
                                            "text/csv",
                                            "Data Excel/CSV ${result.sampleCode}"
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Excel / CSV")
                                }
                            }
                        }
                    }
                }
            }

            // Supplementary Field Tests Card (Pipeline Branch: "Bukti cukup? Tidak -> Minta Pengujian Tambahan")
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (result.status == AnalysisStatus.BELUM_DAPAT_DITENTUKAN) {
                            GeoAmberLight.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    tint = if (result.status == AnalysisStatus.BELUM_DAPAT_DITENTUKAN) GeoAmber else GeoEmeraldDark
                                )
                                Text(
                                    text = "Pengujian Tambahan Lapangan",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(onClick = { showTestForm = !showTestForm }) {
                                Text(if (showTestForm) "Sembunyikan" else "Isi Uji")
                            }
                        }

                        if (result.recommendedTests.isNotEmpty()) {
                            Text(
                                text = "Rekomendasi pengujian untuk verifikasi:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            result.recommendedTests.forEach { rec ->
                                Text("• $rec", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (showTestForm) {
                            HorizontalDivider()
                            ChipSelectorGroup(
                                label = "Reaksi HCl 10%",
                                options = listOf("Bereaksi Kuat (Berbuih)", "Bereaksi Lemah (Pada Serbuk)", "Tidak Bereaksi"),
                                selected = hcl,
                                onSelect = { hcl = it }
                            )
                            ChipSelectorGroup(
                                label = "Kekerasan (Skala Mohs)",
                                options = listOf(
                                    "Sangat Lunak (<2.5, kuku)",
                                    "Lunak (2.5–3.5, koin)",
                                    "Sedang (3.5–5.5, pisau)",
                                    "Keras (>5.5, gores kaca)"
                                ),
                                selected = hardness,
                                onSelect = { hardness = it }
                            )
                            ChipSelectorGroup(
                                label = "Warna Gores (Streak)",
                                options = listOf("Putih", "Hitam / Abu-abu Gelap", "Merah Kecoklatan", "Kuning Kecoklatan"),
                                selected = streak,
                                onSelect = { streak = it }
                            )
                            ChipSelectorGroup(
                                label = "Magnetisme",
                                options = listOf("Kuat", "Lemah", "Non-Magnetik"),
                                selected = magnetism,
                                onSelect = { magnetism = it }
                            )
                            ChipSelectorGroup(
                                label = "Berat Jenis Relatif (Specific Gravity)",
                                options = listOf("Ringan", "Sedang", "Berat (Indikasi Logam)"),
                                selected = specificGravity,
                                onSelect = { specificGravity = it }
                            )
                            OutlinedTextField(
                                value = testNotes,
                                onValueChange = { testNotes = it },
                                label = { Text("Catatan Uji Tambahan (opsional)") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onSubmitSupplementaryTests(
                                        SupplementaryFieldTests(
                                            streak = streak,
                                            hardness = hardness,
                                            hclReaction = hcl,
                                            magnetism = magnetism,
                                            specificGravity = specificGravity,
                                            additionalNotes = testNotes
                                        )
                                    )
                                },
                                enabled = !isAnalyzing,
                                colors = ButtonDefaults.buttonColors(containerColor = GeoEmeraldDark),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("Perbarui Analisis dengan Uji Tambahan")
                            }
                        }
                    }
                }
            }

            // Dataset AI Verification Card (Bagian 6: Koleksi Sampel Sendiri Terverifikasi)
            item {
                val isVerified = existingVerified?.isVerified == true
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isVerified) GeoMintLight.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = GeoEmeraldDark
                                )
                                Column {
                                    Text(
                                        text = if (isVerified) "Terverifikasi untuk Dataset AI" else "Verifikasi Dataset AI",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isVerified) {
                                            "Label: ${existingVerified?.verifiedRockName} (${existingVerified?.referenceSource})"
                                        } else {
                                            "Tandai label benar (ground-truth) untuk melatih model LiteRT."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GeoMutedText
                                    )
                                }
                            }
                            OutlinedButton(onClick = { showVerifyForm = !showVerifyForm }) {
                                Text(if (showVerifyForm) "Tutup" else if (isVerified) "Ubah" else "Verifikasi")
                            }
                        }

                        if (showVerifyForm) {
                            HorizontalDivider()
                            Text(
                                text = "Pilih Nama Batuan Terverifikasi:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GeologicalKnowledgeDatabase.rocks.forEach { rockRef ->
                                    FilterChip(
                                        selected = verifiedRockName.equals(rockRef.name, ignoreCase = true),
                                        onClick = { verifiedRockName = rockRef.name },
                                        label = { Text(rockRef.name, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = verifiedRockName,
                                onValueChange = { verifiedRockName = it },
                                label = { Text("Nama Batuan (Ground Truth)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = verifiedMinerals,
                                onValueChange = { verifiedMinerals = it },
                                label = { Text("Mineral Penyusun Terverifikasi") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ChipSelectorGroup(
                                label = "Sumber Referensi Validasi",
                                options = listOf(
                                    "Koleksi Sampel Sendiri",
                                    "Simon & Schuster's Guide (1978)",
                                    "Mindat",
                                    "RRUFF",
                                    "USGS",
                                    "Natural History Museum",
                                    "Analisis Laboratorium"
                                ),
                                selected = referenceSource,
                                onSelect = { if (it.isNotBlank()) referenceSource = it }
                            )
                            OutlinedTextField(
                                value = verifierName,
                                onValueChange = { verifierName = it },
                                label = { Text("Nama Geolog / Verifikator (opsional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val matchedGroup = GeologicalKnowledgeDatabase.findRockByName(verifiedRockName)?.group
                                        ?: result.primaryRock.rockGroup
                                    onSaveVerifiedLabel(
                                        VerifiedSampleLabel(
                                            isVerified = true,
                                            verifiedRockName = verifiedRockName.trim(),
                                            verifiedRockGroup = matchedGroup,
                                            verifiedMinerals = verifiedMinerals.trim(),
                                            referenceSource = referenceSource,
                                            verifierName = verifierName.trim()
                                        )
                                    )
                                    showVerifyForm = false
                                },
                                enabled = verifiedRockName.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = GeoEmeraldDark),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan sebagai Sampel Dataset Terverifikasi")
                            }
                        }
                    }
                }
            }

            // Image Quality Control Card
            item {
                val qc = result.qualityResult
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Deteksi Kualitas Foto (Image QC)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(qc.statusLabel, style = MaterialTheme.typography.bodyMedium, color = GeoEmerald, fontWeight = FontWeight.SemiBold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            QualityMetric("Ketajaman", "${qc.sharpnessScore.toInt()}%")
                            QualityMetric("Pencahayaan", "${qc.brightnessScore.toInt()}%")
                            QualityMetric("Kontras", "${qc.contrastScore.toInt()}%")
                        }
                        qc.warnings.forEach { warn ->
                            Text("⚠ $warn", style = MaterialTheme.typography.bodySmall, color = GeoAmber)
                        }
                    }
                }
            }

            // Modul 02: Mineral Candidates Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Kandidat Mineral Penyusun",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        result.mineralCandidates.forEach { m ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${m.name} (${m.formula})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Surface(color = GeoBlueLight, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = m.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GeoBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text("${m.confidence}%", fontWeight = FontWeight.Bold, color = GeoEmeraldDark)
                                }
                                LinearProgressIndicator(
                                    progress = { m.confidence / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = GeoEmerald,
                                    trackColor = GeoMintLight
                                )
                                Text(
                                    text = "${m.luster} • Habit: ${m.crystalHabit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoMutedText
                                )
                            }
                        }
                    }
                }
            }

            // 8 Visual Characteristics Card
            item {
                val vc = result.visualCharacteristics
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Analisis 8 Karakteristik Visual",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        VisualParamRow("1. Warna Primer & Sekunder", vc.primarySecondaryColor)
                        VisualParamRow("2. Tekstur Batuan", vc.rockTexture)
                        VisualParamRow("3. Ukuran Butir Relatif", vc.relativeGrainSize)
                        VisualParamRow("4. Bentuk & Kenampakan Kristal", vc.crystalHabit)
                        VisualParamRow("5. Struktur Batuan", vc.rockStructure)
                        VisualParamRow("6. Distribusi Mineral Visual", vc.mineralDistribution)
                        VisualParamRow("7. Kenampakan Alterasi", vc.alterationFeatures)
                        VisualParamRow("8. Ciri Logam & Nonlogam", vc.metallicNonMetallic)
                    }
                }
            }

            // Petrology, Origin & Alternative Rocks
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Deskripsi Geologi & Genesa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        VisualParamRow("Asosiasi Mineral Khas", result.primaryRock.mineralAssociation)
                        VisualParamRow("Genesa / Asal Geologi", result.primaryRock.geologicalOrigin)
                        if (result.alternativeRocks.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Kandidat Batuan Alternatif:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            result.alternativeRocks.forEach { alt ->
                                Text(
                                    text = "• ${alt.rockName} (${alt.rockGroup.displayName}) — ${alt.confidence}%",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        HorizontalDivider()
                        Text("Validasi Silang Referensi Ilmiah:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { ScientificReferences.openUrl(context, ScientificReferences.SIMON_SCHUSTER_URL) }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Simon & Schuster (1978)", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { ScientificReferences.openUrl(context, ScientificReferences.mindatSearchUrl(result.primaryRock.rockName)) }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mindat", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    val mineralQuery = result.mineralCandidates.firstOrNull()?.name ?: result.primaryRock.rockName
                                    ScientificReferences.openUrl(context, ScientificReferences.rruffSearchUrl(mineralQuery))
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("RRUFF", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { ScientificReferences.openUrl(context, ScientificReferences.usgsSearchUrl(result.primaryRock.rockName)) }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("USGS", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Pipeline Execution Logs
            if (result.pipelineLogs.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Log Pipeline Pengenalan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            result.pipelineLogs.forEach { log ->
                                Column {
                                    Text("${log.stepName} [${log.status}]", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = GeoEmeraldDark)
                                    Text(log.detail, style = MaterialTheme.typography.bodySmall, color = GeoMutedText)
                                }
                            }
                        }
                    }
                }
            }

            // Scientific Limitation Box
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = GeoEmeraldDark, modifier = Modifier.size(20.dp))
                        Text(
                            text = result.scientificLimitationNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = GeoMutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GeoEmeraldDark)
        Text(label, style = MaterialTheme.typography.labelSmall, color = GeoMutedText)
    }
}

@Composable
private fun VisualParamRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = GeoEmeraldDark)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipSelectorGroup(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { opt ->
                val isSelected = selected == opt
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(if (isSelected) "" else opt) },
                    label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
