package com.geomineral.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.geomineral.ai.data.AppSettings
import com.geomineral.ai.data.SavedScan
import com.geomineral.ai.model.AnalysisMode
import com.geomineral.ai.model.AnalysisStatus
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

@Composable
fun HomeScreen(
    settings: AppSettings,
    recentScans: List<SavedScan>,
    onOpenScanner: () -> Unit,
    onPickFromGallery: () -> Unit,
    onOpenScanDetail: (SavedScan) -> Unit,
    onOpenCatalog: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(GeoEmeraldDark, GeoEmerald)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = GeoMintLight.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (settings.analysisMode == AnalysisMode.LOCAL_OFFLINE) {
                                            Icons.Default.Memory
                                        } else {
                                            Icons.Default.Cloud
                                        },
                                        contentDescription = null,
                                        tint = GeoMintLight,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (settings.analysisMode == AnalysisMode.LOCAL_OFFLINE) {
                                            "Offline Local AI"
                                        } else {
                                            "Hybrid Cloud + Local"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GeoMintLight,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Hand Specimen CV",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "GeoMineral AI",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Rock & Mineral Identification System — analisis visual 8 parameter, identifikasi mineral, klasifikasi batuan beku/sedimen/metamorf, dan laporan geologi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenScanner,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = GeoEmeraldDark
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Batuan", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onPickFromGallery,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Galeri")
                            }
                        }
                    }
                }
            }
        }

        // 5-Step Flow Card matching the uploaded concept image
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Alur Identifikasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    val steps = listOf(
                        "1" to ("Ambil foto batuan" to "Kamera HP (makro, skala, kartu warna) atau unggah foto sampel."),
                        "2" to ("Analisis visual AI" to "Warna, tekstur, ukuran butir, struktur, bentuk kristal, alterasi & kilap."),
                        "3" to ("Identifikasi mineral" to "Prediksi mineral utama, bijih, alterasi beserta tingkat keyakinan."),
                        "4" to ("Klasifikasi batuan" to "Menentukan kelompok batuan beku, sedimen, atau metamorf."),
                        "5" to ("Hasil akhir & laporan" to "Nama batuan, komposisi mineral, uji tambahan, & export PDF/Excel.")
                    )

                    steps.forEach { (num, pair) ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(GeoMintLight)
                            ) {
                                Text(
                                    text = num,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GeoEmeraldDark
                                )
                            }
                            Column {
                                Text(
                                    text = pair.first,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = pair.second,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GeoMutedText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent History Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Identifikasi Terbaru (${recentScans.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (recentScans.isNotEmpty()) {
                    Text(
                        text = "Lihat Semua",
                        style = MaterialTheme.typography.labelLarge,
                        color = GeoEmerald,
                        modifier = Modifier.clickable { onOpenCatalog() }
                    )
                }
            }
        }

        if (recentScans.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Terrain,
                            contentDescription = null,
                            tint = GeoMutedText,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Belum ada sampel dianalisis",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tekan 'Scan Batuan' atau 'Galeri' untuk memulai identifikasi hand specimen pertama Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GeoMutedText
                        )
                    }
                }
            }
        } else {
            items(recentScans.take(5), key = { it.id }) { scan ->
                ScanSummaryCard(scan = scan, onClick = { onOpenScanDetail(scan) })
            }
        }
    }
}

@Composable
fun ScanSummaryCard(scan: SavedScan, onClick: () -> Unit) {
    val result = scan.result
    val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = File(result.imagePath),
                contentDescription = result.primaryRock.rockName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE2E8F0))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.primaryRock.rockName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = if (result.status == AnalysisStatus.TERIDENTIFIKASI) GeoMintLight else GeoAmberLight,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${result.overallConfidence}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (result.status == AnalysisStatus.TERIDENTIFIKASI) GeoEmeraldDark else GeoAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${result.primaryRock.rockGroup.displayName} • ${result.sampleCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GeoEmerald
                )
                Text(
                    text = fmt.format(Date(result.timestampMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = GeoMutedText
                )
            }
        }
    }
}
