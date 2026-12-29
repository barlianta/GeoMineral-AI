package com.geomineral.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geomineral.ai.data.GeologicalKnowledgeDatabase
import com.geomineral.ai.data.SavedScan
import com.geomineral.ai.data.ScientificReferences
import com.geomineral.ai.model.RockGroup
import com.geomineral.ai.report.DatasetExporter
import com.geomineral.ai.report.ReportExporter
import com.geomineral.ai.ui.theme.GeoBlue
import com.geomineral.ai.ui.theme.GeoBlueLight
import com.geomineral.ai.ui.theme.GeoEmerald
import com.geomineral.ai.ui.theme.GeoEmeraldDark
import com.geomineral.ai.ui.theme.GeoMintLight
import com.geomineral.ai.ui.theme.GeoMutedText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogScreen(
    scans: List<SavedScan>,
    onOpenScan: (SavedScan) -> Unit,
    onDeleteScan: (Long) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var rockFilter by remember { mutableStateOf<RockGroup?>(null) }
    var mineralClassFilter by remember { mutableStateOf("Semua") }

    val verifiedCount = scans.count { it.result.verifiedLabel?.isVerified == true }
    val mineralClasses = listOf("Semua", "Silikat", "Sulfida", "Oksida", "Hidroksida", "Karbonat", "Unsur Murni", "Halida", "Sulfat", "Fosfat")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Riwayat (${scans.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Batuan (${GeologicalKnowledgeDatabase.rocks.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Mineral (${GeologicalKnowledgeDatabase.minerals.size})") }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Dataset & Referensi") }
            )
        }

        if (selectedTab == 1 || selectedTab == 2) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Cari nama batuan, mineral, rumus, atau warna...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (scans.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Koleksi Dataset Lokal: $verifiedCount / ${scans.size} sampel terverifikasi",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = GeoEmeraldDark
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val zip = DatasetExporter.exportVerifiedDatasetZip(
                                                    context = context,
                                                    results = scans.map { it.result },
                                                    verifiedOnly = verifiedCount > 0
                                                )
                                                ReportExporter.shareFile(
                                                    context,
                                                    zip,
                                                    "application/zip",
                                                    "Dataset AI GeoMineral (ZIP Foto + labels.csv)"
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = GeoEmeraldDark),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (verifiedCount > 0) "ZIP Terverifikasi" else "ZIP Semua",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val csv = ReportExporter.exportCsv(
                                                    context,
                                                    scans.map { it.result },
                                                    "GeoMineral_Semua_Sampel"
                                                )
                                                ReportExporter.shareFile(
                                                    context,
                                                    csv,
                                                    "text/csv",
                                                    "Export Semua Sampel GeoMineral AI (Excel/CSV)"
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Excel / CSV", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (scans.isEmpty()) {
                        item {
                            Text(
                                text = "Belum ada riwayat identifikasi tersimpan di database lokal.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GeoMutedText,
                                modifier = Modifier.padding(top = 24.dp)
                            )
                        }
                    } else {
                        items(scans, key = { it.id }) { scan ->
                            val isVerified = scan.result.verifiedLabel?.isVerified == true
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ScanSummaryCard(scan = scan, onClick = { onOpenScan(scan) })
                                    if (isVerified) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(start = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = null,
                                                tint = GeoEmerald,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Terverifikasi Dataset: ${scan.result.verifiedLabel?.verifiedRockName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GeoEmeraldDark,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeleteScan(scan.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = GeoMutedText)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = rockFilter == null,
                        onClick = { rockFilter = null },
                        label = { Text("Semua (${GeologicalKnowledgeDatabase.rocks.size})", style = MaterialTheme.typography.labelSmall) }
                    )
                    listOf(RockGroup.BEKU, RockGroup.SEDIMEN, RockGroup.METAMORF).forEach { grp ->
                        val cnt = GeologicalKnowledgeDatabase.rocks.count { it.group == grp }
                        FilterChip(
                            selected = rockFilter == grp,
                            onClick = { rockFilter = if (rockFilter == grp) null else grp },
                            label = { Text("${grp.displayName} ($cnt)", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                val filteredRocks = GeologicalKnowledgeDatabase.rocks.filter {
                    (rockFilter == null || it.group == rockFilter) &&
                        (query.isBlank() ||
                            it.name.contains(query, ignoreCase = true) ||
                            it.group.displayName.contains(query, ignoreCase = true) ||
                            it.petrologyDescription.contains(query, ignoreCase = true) ||
                            it.keyMinerals.any { m -> m.contains(query, ignoreCase = true) })
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredRocks, key = { it.id }) { rock ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(rock.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Surface(color = GeoMintLight, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = rock.group.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GeoEmeraldDark,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(rock.petrologyDescription, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Mineral utama: ${rock.keyMinerals.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoEmerald
                                )
                                Text(
                                    text = "Tekstur: ${rock.textures.joinToString(", ")} • Butir: ${rock.grainSize}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoMutedText
                                )
                                Text(
                                    text = "Uji pembeda: ${rock.distinguishingTests.joinToString("; ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoEmeraldDark
                                )
                                Text(
                                    text = rock.bookRefSection,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoMutedText
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ReferenceChip("Simon & Schuster (1978)") {
                                        ScientificReferences.openUrl(context, ScientificReferences.SIMON_SCHUSTER_URL)
                                    }
                                    ReferenceChip("Mindat") {
                                        ScientificReferences.openUrl(context, ScientificReferences.mindatSearchUrl(rock.name))
                                    }
                                    ReferenceChip("USGS") {
                                        ScientificReferences.openUrl(context, ScientificReferences.usgsSearchUrl(rock.name))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mineralClasses.forEach { cls ->
                        FilterChip(
                            selected = mineralClassFilter == cls,
                            onClick = { mineralClassFilter = cls },
                            label = { Text(cls, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                val filteredMinerals = GeologicalKnowledgeDatabase.minerals.filter {
                    (mineralClassFilter == "Semua" || it.chemicalClass.equals(mineralClassFilter, ignoreCase = true)) &&
                        (query.isBlank() ||
                            it.name.contains(query, ignoreCase = true) ||
                            it.formula.contains(query, ignoreCase = true) ||
                            it.category.contains(query, ignoreCase = true) ||
                            it.chemicalClass.contains(query, ignoreCase = true) ||
                            it.colors.any { c -> c.contains(query, ignoreCase = true) })
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredMinerals, key = { it.id }) { m ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${m.name} (${m.formula})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(color = GeoBlueLight, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "${m.chemicalClass} • ${m.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GeoBlue,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(m.description, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Sistem Kristal: ${m.crystalSystem} • Belahan/Pecahan: ${m.cleavageFracture}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoMutedText
                                )
                                Text(
                                    text = "Kilap: ${m.luster} • Mohs: ${m.mohsHardness} • Gores: ${m.streak}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoMutedText
                                )
                                Text(
                                    text = "HCl: ${m.hclReaction} • Magnetisme: ${m.magnetism} • SG: ${m.specificGravity}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoEmerald
                                )
                                Text(
                                    text = m.bookRefSection,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeoMutedText
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ReferenceChip("Simon & Schuster (1978)") {
                                        ScientificReferences.openUrl(context, ScientificReferences.SIMON_SCHUSTER_URL)
                                    }
                                    ReferenceChip("Mindat") {
                                        ScientificReferences.openUrl(context, ScientificReferences.mindatSearchUrl(m.name))
                                    }
                                    ReferenceChip("RRUFF") {
                                        ScientificReferences.openUrl(context, ScientificReferences.rruffSearchUrl(m.name))
                                    }
                                    ReferenceChip("USGS") {
                                        ScientificReferences.openUrl(context, ScientificReferences.usgsSearchUrl(m.name))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = GeoMintLight.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Database Offline & Strategi Dataset AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GeoEmeraldDark
                                )
                                Text(
                                    text = "Database lokal saat ini memuat ${GeologicalKnowledgeDatabase.minerals.size} mineral (9 kelas kimia) dan ${GeologicalKnowledgeDatabase.rocks.size} batuan (Beku, Sedimen, Metamorf) yang dikompilasi dari Simon & Schuster's Guide to Rocks and Minerals (1978, ISBN 9780671244170).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Koleksi dataset lokal Anda: $verifiedCount sampel terverifikasi dari ${scans.size} total sampel.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GeoEmeraldDark
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Sumber Referensi Ilmiah & Panduan Lapangan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(ScientificReferences.portalSources) { source ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { ScientificReferences.openUrl(context, source.url) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(source.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GeoEmeraldDark)
                                    Text(source.usage, style = MaterialTheme.typography.bodySmall, color = GeoMutedText)
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Buka tautan",
                                    tint = GeoEmerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceChip(label: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp), tint = GeoEmeraldDark)
            Text(label, style = MaterialTheme.typography.labelSmall, color = GeoEmeraldDark, fontWeight = FontWeight.Medium)
        }
    }
}
