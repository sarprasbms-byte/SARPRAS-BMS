package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InventoryItem
import com.example.data.ItemCondition
import com.example.data.MaintenanceRecord
import com.example.data.formatIsoDateDisplay
import com.example.data.formatRupiah
import com.example.data.todayIsoDate
import com.example.ui.components.ConditionBadge
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateBox
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PureWhite

@Composable
fun MaintenanceScreen(
    inventory: List<InventoryItem>,
    records: List<MaintenanceRecord>,
    onAddMaintenance: (InventoryItem, String, ItemCondition, Long, String, String, String, () -> Unit) -> Unit
) {
    var selectedCondition by remember { mutableStateOf<ItemCondition?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val totalCost = records.sumOf { it.biaya }
    val filteredItems = remember(inventory, selectedCondition) {
        if (selectedCondition == null) inventory else inventory.filter { it.conditionEnum == selectedCondition }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = NavyPrimary,
                contentColor = GoldBright
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Catat Pemeliharaan")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NavyPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Total Biaya Pemeliharaan & Perbaikan", style = MaterialTheme.typography.bodySmall, color = GoldBright)
                        Text(
                            formatRupiah(totalCost),
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = MonoCodeFamily,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${records.size} riwayat perbaikan • ${inventory.count { it.conditionEnum.needsAttention }} barang memerlukan perhatian",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pantau Kondisi Barang", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCondition == null,
                            onClick = { selectedCondition = null },
                            label = { Text("Semua (${inventory.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = GoldBright
                            )
                        )
                        ItemCondition.entries.forEach { cond ->
                            val c = inventory.count { it.conditionEnum == cond }
                            FilterChip(
                                selected = selectedCondition == cond,
                                onClick = { selectedCondition = if (selectedCondition == cond) null else cond },
                                label = { Text("${cond.label} ($c)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = GoldBright
                                )
                            )
                        }
                    }
                }
            }

            if (filteredItems.isNotEmpty() && selectedCondition != null) {
                items(filteredItems, key = { "inv_${it.id}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.namaBarang, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(
                                    "${item.kodeInventaris} • ${item.lokasi} • ${item.jumlah} unit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B)
                                )
                            }
                            ConditionBadge(item.conditionEnum)
                        }
                    }
                }
            }

            item {
                Text("Riwayat Perbaikan & Pemeliharaan", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            }

            if (records.isEmpty()) {
                item {
                    EmptyStateBox(
                        icon = Icons.Rounded.Build,
                        title = "Belum ada riwayat pemeliharaan",
                        message = "Catat pengecekan, servis, atau penggantian suku cadang untuk memperbarui kondisi barang secara otomatis."
                    )
                }
            } else {
                items(records, key = { it.id.ifBlank { it.hashCode().toString() } }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(rec.kodeInventaris, style = MaterialTheme.typography.labelSmall, fontFamily = MonoCodeFamily, color = NavyPrimary)
                                Text(formatIsoDateDisplay(rec.tanggal), style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(rec.namaBarang, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ConditionBadge(rec.prevCondition)
                                Icon(Icons.Rounded.ArrowForward, contentDescription = "menjadi", modifier = Modifier.size(16.dp), tint = Color(0xFF64748B))
                                ConditionBadge(rec.newCondition)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Tindakan: ${rec.tindakan}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                            Text("Teknisi: ${rec.teknisi}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                            if (rec.catatan.isNotBlank()) {
                                Text("Catatan: ${rec.catatan}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Biaya: ${formatRupiah(rec.biaya)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = MonoCodeFamily,
                                color = GoldDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        if (inventory.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showForm = false },
                title = { Text("Inventaris Kosong", color = NavyPrimary) },
                text = { Text("Tambahkan data barang di menu Inventaris terlebih dahulu.") },
                confirmButton = {
                    Button(onClick = { showForm = false }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                        Text("Mengerti")
                    }
                }
            )
        } else {
            MaintenanceFormDialog(
                inventory = inventory,
                onDismiss = { showForm = false },
                onSave = { item, tgl, newCond, biaya, teknisi, tindakan, catatan ->
                    onAddMaintenance(item, tgl, newCond, biaya, teknisi, tindakan, catatan) {
                        showForm = false
                    }
                }
            )
        }
    }
}

@Composable
private fun MaintenanceFormDialog(
    inventory: List<InventoryItem>,
    onDismiss: () -> Unit,
    onSave: (InventoryItem, String, ItemCondition, Long, String, String, String) -> Unit
) {
    var selectedItem by remember(inventory) { mutableStateOf(inventory.first()) }
    var tanggal by remember { mutableStateOf(todayIsoDate()) }
    var kondisiBaru by remember { mutableStateOf(ItemCondition.DALAM_PERBAIKAN) }
    var biaya by remember { mutableStateOf("0") }
    var teknisi by remember { mutableStateOf("") }
    var tindakan by remember { mutableStateOf("") }
    var catatan by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Pemeliharaan Barang", color = NavyPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelectorField(
                    label = "Pilih Barang",
                    selectedValue = "${selectedItem.kodeInventaris} — ${selectedItem.namaBarang}",
                    options = inventory.map { "${it.kodeInventaris} — ${it.namaBarang}" },
                    onSelected = { lbl ->
                        val code = lbl.substringBefore(" — ")
                        inventory.firstOrNull { it.kodeInventaris == code }?.let { selectedItem = it }
                    }
                )
                OutlinedTextField(
                    value = tanggal,
                    onValueChange = { tanggal = it.take(10) },
                    label = { Text("Tanggal (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "Status / Kondisi Baru",
                    selectedValue = kondisiBaru.label,
                    options = ItemCondition.entries.map { it.label },
                    onSelected = { lbl ->
                        kondisiBaru = ItemCondition.entries.firstOrNull { it.label == lbl } ?: ItemCondition.BAIK
                    }
                )
                OutlinedTextField(
                    value = biaya,
                    onValueChange = { biaya = it.filter(Char::isDigit) },
                    label = { Text("Biaya Perbaikan (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = teknisi,
                    onValueChange = { teknisi = it },
                    label = { Text("Teknisi / Vendor *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tindakan,
                    onValueChange = { tindakan = it },
                    label = { Text("Tindakan Perbaikan *") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan Tambahan") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedItem, tanggal, kondisiBaru, biaya.toLongOrNull() ?: 0L, teknisi, tindakan, catatan)
                },
                enabled = teknisi.isNotBlank() && tindakan.isNotBlank() && tanggal.length == 10,
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
