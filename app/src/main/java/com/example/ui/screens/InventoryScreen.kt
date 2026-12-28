package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DefaultCategories
import com.example.data.DefaultLocations
import com.example.data.InventoryItem
import com.example.data.ItemCondition
import com.example.data.UserProfile
import com.example.data.formatRupiah
import com.example.data.sanitizeInventoryCode
import com.example.ui.components.ConditionBadge
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.PhotoPickerField
import com.example.ui.components.QrCodeDialog
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald

@Composable
fun InventoryScreen(
    profile: UserProfile?,
    items: List<InventoryItem>,
    onAddItem: (String, String, String, String, Long, String, Long, ItemCondition, Long, String, () -> Unit) -> Unit,
    onUpdateItem: (InventoryItem, String, String, String, String, Long, String, Long, ItemCondition, Long, String, () -> Unit) -> Unit,
    onDeleteItem: (InventoryItem) -> Unit,
    onRequestBorrow: (InventoryItem) -> Unit
) {
    val isStaff = profile?.roleEnum?.isStaff == true
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }
    var selectedCondition by remember { mutableStateOf<ItemCondition?>(null) }

    var showForm by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var qrItem by remember { mutableStateOf<InventoryItem?>(null) }
    var deleteTarget by remember { mutableStateOf<InventoryItem?>(null) }

    val categories by remember(items) {
        derivedStateOf {
            listOf("Semua") + (DefaultCategories + items.map { it.kategori }).filter { it.isNotBlank() }.distinct().sorted()
        }
    }

    val filtered by remember(items, searchQuery, selectedCategory, selectedCondition) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            items.filter { item ->
                val matchQ = q.isEmpty() ||
                    item.namaBarang.lowercase().contains(q) ||
                    item.kodeInventaris.lowercase().contains(q) ||
                    item.merekSpek.lowercase().contains(q) ||
                    item.lokasi.lowercase().contains(q)
                val matchCat = selectedCategory == "Semua" || item.kategori.equals(selectedCategory, true)
                val matchCond = selectedCondition == null || item.conditionEnum == selectedCondition
                matchQ && matchCat && matchCond
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (isStaff) {
                FloatingActionButton(
                    onClick = { editingItem = null; showForm = true },
                    containerColor = NavyPrimary,
                    contentColor = GoldBright,
                    modifier = Modifier.testTag("add_inventory_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah Barang")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search & Filters Header
            Surface(
                color = PureWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari nama, merek, lokasi, atau kode inventaris…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NavyPrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inventory_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = GoldBright
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCondition == null,
                            onClick = { selectedCondition = null },
                            label = { Text("Semua Kondisi") }
                        )
                        ItemCondition.entries.forEach { cond ->
                            FilterChip(
                                selected = selectedCondition == cond,
                                onClick = { selectedCondition = if (selectedCondition == cond) null else cond },
                                label = { Text(cond.label) }
                            )
                        }
                    }
                    Text(
                        text = "Menampilkan ${filtered.size} dari ${items.size} barang inventaris",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B)
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    EmptyStateBox(
                        icon = Icons.Rounded.Inventory2,
                        title = "Tidak ada barang ditemukan",
                        message = if (isStaff) "Ketuk tombol + di kanan bawah untuk menambahkan inventaris baru." else "Ubah kata kunci pencarian atau filter kategori."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id.ifBlank { it.kodeInventaris } }) { item ->
                        InventoryItemCard(
                            item = item,
                            isStaff = isStaff,
                            onShowQr = { qrItem = item },
                            onEdit = { editingItem = item; showForm = true },
                            onDelete = { deleteTarget = item },
                            onBorrow = { onRequestBorrow(item) }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        InventoryFormDialog(
            existing = editingItem,
            onDismiss = { showForm = false },
            onSave = { kode, nama, kat, merek, tahun, lokasi, jumlah, kondisi, harga, foto ->
                val target = editingItem
                if (target == null) {
                    onAddItem(kode, nama, kat, merek, tahun, lokasi, jumlah, kondisi, harga, foto) {
                        showForm = false
                    }
                } else {
                    onUpdateItem(target, kode, nama, kat, merek, tahun, lokasi, jumlah, kondisi, harga, foto) {
                        showForm = false
                    }
                }
            }
        )
    }

    qrItem?.let { QrCodeDialog(item = it, onDismiss = { qrItem = null }) }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = "Hapus Barang Inventaris?",
            message = "Barang '${target.namaBarang}' (${target.kodeInventaris}) akan dihapus permanen dari inventaris.",
            onConfirm = { onDeleteItem(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    isStaff: Boolean,
    onShowQr: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBorrow: () -> Unit
) {
    val ratio = if (item.jumlah > 0) item.tersedia.toFloat() / item.jumlah.toFloat() else 0f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                ItemThumbnail(
                    fotoBase64 = item.fotoBase64,
                    contentDescription = item.namaBarang,
                    size = 64.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NavySoft
                        ) {
                            Text(
                                text = item.kodeInventaris,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoCodeFamily,
                                color = NavyPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        ConditionBadge(item.conditionEnum)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.namaBarang,
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.kategori} • ${item.merekSpek}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${item.lokasi} • Thn ${item.tahunPembelian}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF475569)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Availability Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tersedia ${item.tersedia} / ${item.jumlah} unit",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.tersedia > 0) StatusEmerald else StatusCrimson
                )
                if (isStaff) {
                    Text(
                        text = formatRupiah(item.hargaPembelian),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoCodeFamily,
                        color = NavyPrimary
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0f, 1f) },
                color = if (item.tersedia > 0) StatusEmerald else StatusCrimson,
                trackColor = Color(0xFFE2E8F0),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row {
                    IconButton(onClick = onShowQr) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "Lihat QR Code", tint = NavyPrimary)
                    }
                    if (isStaff) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Barang", tint = NavyPrimary)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus Barang", tint = StatusCrimson)
                        }
                    }
                }
                if (item.tersedia > 0 && item.conditionEnum == ItemCondition.BAIK) {
                    OutlinedButton(
                        onClick = onBorrow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NavyPrimary)
                    ) {
                        Icon(Icons.Rounded.PendingActions, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Pinjam", color = NavyPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryFormDialog(
    existing: InventoryItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, String, Long, ItemCondition, Long, String) -> Unit
) {
    var kode by remember(existing) { mutableStateOf(existing?.kodeInventaris ?: "BMS-") }
    var nama by remember(existing) { mutableStateOf(existing?.namaBarang.orEmpty()) }
    var kategori by remember(existing) { mutableStateOf(existing?.kategori ?: DefaultCategories.first()) }
    var merek by remember(existing) { mutableStateOf(existing?.merekSpek.orEmpty()) }
    var tahun by remember(existing) { mutableStateOf((existing?.tahunPembelian ?: 2026L).toString()) }
    var lokasi by remember(existing) { mutableStateOf(existing?.lokasi ?: DefaultLocations.first()) }
    var jumlah by remember(existing) { mutableStateOf((existing?.jumlah ?: 1L).toString()) }
    var kondisi by remember(existing) { mutableStateOf(existing?.conditionEnum ?: ItemCondition.BAIK) }
    var harga by remember(existing) { mutableStateOf((existing?.hargaPembelian ?: 0L).toString()) }
    var fotoBase64 by remember(existing) { mutableStateOf(existing?.fotoBase64.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Tambah Barang Inventaris" else "Edit Barang Inventaris",
                color = NavyPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = kode,
                    onValueChange = { kode = sanitizeInventoryCode(it) },
                    label = { Text("1. Kode Inventaris Unik *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("2. Nama Barang *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "3. Kategori",
                    selectedValue = kategori,
                    options = DefaultCategories,
                    onSelected = { kategori = it }
                )
                OutlinedTextField(
                    value = merek,
                    onValueChange = { merek = it },
                    label = { Text("4. Merek / Spesifikasi") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tahun,
                        onValueChange = { tahun = it.filter(Char::isDigit).take(4) },
                        label = { Text("5. Tahun") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = jumlah,
                        onValueChange = { jumlah = it.filter(Char::isDigit) },
                        label = { Text("7. Jumlah") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                DropdownSelectorField(
                    label = "6. Lokasi Penyimpanan",
                    selectedValue = lokasi,
                    options = DefaultLocations,
                    onSelected = { lokasi = it }
                )
                DropdownSelectorField(
                    label = "8. Kondisi Barang",
                    selectedValue = kondisi.label,
                    options = ItemCondition.entries.map { it.label },
                    onSelected = { lbl ->
                        kondisi = ItemCondition.entries.firstOrNull { it.label == lbl } ?: ItemCondition.BAIK
                    }
                )
                OutlinedTextField(
                    value = harga,
                    onValueChange = { harga = it.filter(Char::isDigit) },
                    label = { Text("9. Harga Pembelian Satuan (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                PhotoPickerField(
                    label = "10. Foto Barang",
                    base64 = fotoBase64,
                    onPicked = { fotoBase64 = it },
                    onClear = { fotoBase64 = "" }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        kode,
                        nama,
                        kategori,
                        merek,
                        tahun.toLongOrNull() ?: 2026L,
                        lokasi,
                        jumlah.toLongOrNull() ?: 0L,
                        kondisi,
                        harga.toLongOrNull() ?: 0L,
                        fotoBase64
                    )
                },
                enabled = kode.length >= 2 && nama.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
