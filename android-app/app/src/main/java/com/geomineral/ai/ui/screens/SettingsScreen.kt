package com.geomineral.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.geomineral.ai.data.AppSettings
import com.geomineral.ai.model.AnalysisMode
import com.geomineral.ai.ui.theme.GeoEmeraldDark
import com.geomineral.ai.ui.theme.GeoMutedText
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSave: (AppSettings) -> Unit
) {
    var mode by remember(settings) { mutableStateOf(settings.analysisMode) }
    var geminiKey by remember(settings) { mutableStateOf(settings.geminiApiKey) }
    var fastApiUrl by remember(settings) { mutableStateOf(settings.fastApiBaseUrl) }
    var threshold by remember(settings) { mutableFloatStateOf(settings.confidenceThreshold.toFloat()) }
    var showScale by remember(settings) { mutableStateOf(settings.showScaleOverlay) }
    var showColorCard by remember(settings) { mutableStateOf(settings.showColorCardOverlay) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Pengaturan Arsitektur Hybrid AI",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pilih mesin AI lokal (offline) atau hybrid online untuk analisis lanjutan.",
                style = MaterialTheme.typography.bodySmall,
                color = GeoMutedText
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Mode Operasional AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AnalysisMode.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { mode = option }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(selected = mode == option, onClick = { mode = option })
                            Column {
                                Text(option.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(option.subtitle, style = MaterialTheme.typography.bodySmall, color = GeoMutedText)
                            }
                        }
                    }

                    if (mode == AnalysisMode.CLOUD_GEMINI) {
                        OutlinedTextField(
                            value = geminiKey,
                            onValueChange = { geminiKey = it },
                            label = { Text("Gemini API Key") },
                            placeholder = { Text("AIza...") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (mode == AnalysisMode.CLOUD_FASTAPI) {
                        OutlinedTextField(
                            value = fastApiUrl,
                            onValueChange = { fastApiUrl = it },
                            label = { Text("URL Server FastAPI / PyTorch") },
                            placeholder = { Text("http://192.168.1.10:8000") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Ambang Keyakinan & Scanner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Text(
                        text = "Ambang bukti cukup: ${threshold.roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Jika skor di bawah ambang ini, aplikasi menampilkan 'Belum dapat ditentukan' dan meminta pengujian lapangan tambahan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GeoMutedText
                    )
                    Slider(
                        value = threshold,
                        onValueChange = { threshold = it },
                        valueRange = 50f..90f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tampilkan Penanda Skala (cm)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = showScale, onCheckedChange = { showScale = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tampilkan Kartu Warna Referensi", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = showColorCard, onCheckedChange = { showColorCard = it })
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSave(
                        AppSettings(
                            analysisMode = mode,
                            geminiApiKey = geminiKey,
                            fastApiBaseUrl = fastApiUrl,
                            confidenceThreshold = threshold.roundToInt(),
                            showScaleOverlay = showScale,
                            showColorCardOverlay = showColorCard
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = GeoEmeraldDark),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simpan Pengaturan")
            }
        }
    }
}
