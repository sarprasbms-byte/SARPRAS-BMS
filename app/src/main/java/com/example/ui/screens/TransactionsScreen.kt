package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseRecord
import com.example.data.ExpenseType
import com.example.data.InventoryItem
import com.example.data.PurchaseRecord
import com.example.data.StockLog
import com.example.data.UserProfile
import com.example.data.formatIsoDateDisplay
import com.example.data.formatRupiah
import com.example.data.formatTimestamp
import com.example.data.todayIsoDate
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ExpenseBadge
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.PhotoPickerField
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg

@Composable
fun TransactionsScreen(
    profile: UserProfile?,
    inventory: List<InventoryItem>,
    purchases: List<PurchaseRecord>,
    expenses: List<ExpenseRecord>,
    stockLogs: List<StockLog>,
    onAddPurchase: (InventoryItem, String, Long, Long, String, String, String, String, () -> Unit) -> Unit,
    onDeletePurchase: (String) -> Unit,
    onAddExpense: (String, ExpenseType, Long, String, String, String, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    val isAdmin = profile?.roleEnum?.isAdmin == true
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddPurchase by remember { mutableStateOf(false) }
    var showAddExpense by remember { mutableStateOf(false) }
    var deletePurchaseId by remember { mutableStateOf<String?>(null) }
    var deleteExpenseId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddPurchase = true },
                    containerColor = NavyPrimary,
                    contentColor = GoldBright
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Catat Pembelian")
                }
            } else if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = { showAddExpense = true },
                    containerColor = NavyPrimary,
                    contentColor = GoldBright
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Catat Pengeluaran")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = PureWhite,
                contentColor = NavyPrimary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Pembelian", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Pengeluaran", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Mutasi Stok", fontWeight = FontWeight.SemiBold) }
                )
            }

            when (selectedTab) {
                0 -> {
                    val totalBuy = purchases.sumOf { it.totalHarga }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            SummaryStrip("Total Pembelian Barang", formatRupiah(totalBuy), "${purchases.size} nota tercatat • Otomatis menambah stok")
                        }
                        if (purchases.isEmpty()) {
                            item {
                                EmptyStateBox(
                                    icon = Icons.Rounded.ShoppingCart,
                                    title = "Belum ada pembelian tercatat",
                                    message = "Catat pembelian barang agar stok inventaris otomatis bertambah."
                                )
                            }
                        } else {
                            items(purchases, key = { it.id.ifBlank { it.nomorNota } }) { pur ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        if (pur.buktiFotoBase64.isNotBlank()) {
                                            ItemThumbnail(pur.buktiFotoBase64, "Foto Nota", size = 50.dp, cornerRadius = 10.dp)
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusPill("Nota: ${pur.nomorNota}", NavyPrimary, NavySoft)
                                                Text(
                                                    formatIsoDateDisplay(pur.tanggalPembelian),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(pur.namaBarang, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                            Text(
                                                "${pur.jumlah} unit × ${formatRupiah(pur.hargaSatuan)} • ${pur.supplier}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF475569)
                                            )
                                            if (pur.keterangan.isNotBlank()) {
                                                Text(pur.keterangan, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    formatRupiah(pur.totalHarga),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontFamily = MonoCodeFamily,
                                                    color = GoldDark,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (isAdmin) {
                                                    IconButton(onClick = { deletePurchaseId = pur.id }) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus Pembelian", tint = StatusCrimson)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val totalExp = expenses.sumOf { it.nominal }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            SummaryStrip("Total Pengeluaran Sarpras", formatRupiah(totalExp), "${expenses.size} transaksi tercatat")
                        }
                        if (expenses.isEmpty()) {
                            item {
                                EmptyStateBox(
                                    icon = Icons.Rounded.Payments,
                                    title = "Belum ada pengeluaran tercatat",
                                    message = "Catat perawatan, perbaikan, operasional, atau penggantian barang."
                                )
                            }
                        } else {
                            items(expenses, key = { it.id.ifBlank { it.hashCode().toString() } }) { exp ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        if (exp.buktiFotoBase64.isNotBlank()) {
                                            ItemThumbnail(exp.buktiFotoBase64, "Bukti Transaksi", size = 50.dp, cornerRadius = 10.dp)
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ExpenseBadge(exp.typeEnum)
                                                Text(
                                                    formatIsoDateDisplay(exp.tanggal),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(exp.keterangan, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                            Text("Penerima: ${exp.penerima}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    formatRupiah(exp.nominal),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontFamily = MonoCodeFamily,
                                                    color = StatusCrimson,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (isAdmin) {
                                                    IconButton(onClick = { deleteExpenseId = exp.id }) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = "Hapus Pengeluaran", tint = StatusCrimson)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (stockLogs.isEmpty()) {
                            item {
                                EmptyStateBox(
                                    icon = Icons.Rounded.History,
                                    title = "Belum ada mutasi stok",
                                    message = "Semua perubahan stok dari input awal, pembelian, pinjaman, dan pengembalian terekam permanen."
                                )
                            }
                        } else {
                            items(stockLogs, key = { it.id.ifBlank { it.hashCode().toString() } }) { log ->
                                val isPositive = log.perubahan >= 0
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
                                        StatusPill(
                                            text = if (isPositive) "+${log.perubahan}" else "${log.perubahan}",
                                            textColor = if (isPositive) StatusEmerald else StatusCrimson,
                                            bgColor = if (isPositive) StatusEmeraldBg else StatusCrimsonBg
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${log.namaBarang} (${log.kodeInventaris})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = NavyPrimary
                                            )
                                            Text(
                                                "${log.typeEnum.label} • ${log.keterangan}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF475569)
                                            )
                                            Text(
                                                "Stok: ${log.stokSebelum} → ${log.stokSesudah} • ${log.actorName} • ${formatTimestamp(log.createdAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPurchase) {
        if (inventory.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showAddPurchase = false },
                title = { Text("Inventaris Kosong", color = NavyPrimary) },
                text = { Text("Tambahkan minimal satu barang di menu Inventaris terlebih dahulu sebelum mencatat pembelian.") },
                confirmButton = {
                    Button(onClick = { showAddPurchase = false }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                        Text("Mengerti")
                    }
                }
            )
        } else {
            PurchaseFormDialog(
                inventory = inventory,
                onDismiss = { showAddPurchase = false },
                onSave = { item, tgl, qty, harga, supplier, nota, foto, ket ->
                    onAddPurchase(item, tgl, qty, harga, supplier, nota, foto, ket) { showAddPurchase = false }
                }
            )
        }
    }

    if (showAddExpense) {
        ExpenseFormDialog(
            onDismiss = { showAddExpense = false },
            onSave = { tgl, jenis, nominal, penerima, foto, ket ->
                onAddExpense(tgl, jenis, nominal, penerima, foto, ket) { showAddExpense = false }
            }
        )
    }

    deletePurchaseId?.let { id ->
        ConfirmActionDialog(
            title = "Hapus Pembelian?",
            message = "Catatan pembelian akan dihapus (stok inventaris tidak otomatis dikurangi).",
            onConfirm = { onDeletePurchase(id) },
            onDismiss = { deletePurchaseId = null }
        )
    }
    deleteExpenseId?.let { id ->
        ConfirmActionDialog(
            title = "Hapus Pengeluaran?",
            message = "Catatan pengeluaran akan dihapus permanen.",
            onConfirm = { onDeleteExpense(id) },
            onDismiss = { deleteExpenseId = null }
        )
    }
}

@Composable
private fun SummaryStrip(title: String, amount: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavyPrimary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = GoldBright)
            Spacer(Modifier.height(2.dp))
            Text(amount, style = MaterialTheme.typography.headlineMedium, color = PureWhite, fontFamily = MonoCodeFamily, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun PurchaseFormDialog(
    inventory: List<InventoryItem>,
    onDismiss: () -> Unit,
    onSave: (InventoryItem, String, Long, Long, String, String, String, String) -> Unit
) {
    var selectedItem by remember(inventory) { mutableStateOf(inventory.first()) }
    var tanggal by remember { mutableStateOf(todayIsoDate()) }
    var jumlah by remember { mutableStateOf("1") }
    var hargaSatuan by remember { mutableStateOf(selectedItem.hargaPembelian.toString()) }
    var supplier by remember { mutableStateOf("") }
    var nomorNota by remember { mutableStateOf("") }
    var keterangan by remember { mutableStateOf("") }
    var buktiFoto by remember { mutableStateOf("") }

    val qtyLong = jumlah.toLongOrNull() ?: 0L
    val priceLong = hargaSatuan.toLongOrNull() ?: 0L
    val total = qtyLong * priceLong

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Pembelian Barang", color = NavyPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelectorField(
                    label = "Pilih Barang Inventaris",
                    selectedValue = "${selectedItem.kodeInventaris} — ${selectedItem.namaBarang}",
                    options = inventory.map { "${it.kodeInventaris} — ${it.namaBarang}" },
                    onSelected = { label ->
                        val code = label.substringBefore(" — ")
                        inventory.firstOrNull { it.kodeInventaris == code }?.let {
                            selectedItem = it
                            hargaSatuan = it.hargaPembelian.toString()
                        }
                    }
                )
                OutlinedTextField(
                    value = tanggal,
                    onValueChange = { tanggal = it.take(10) },
                    label = { Text("Tanggal Pembelian (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jumlah,
                        onValueChange = { jumlah = it.filter(Char::isDigit) },
                        label = { Text("Jumlah") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hargaSatuan,
                        onValueChange = { hargaSatuan = it.filter(Char::isDigit) },
                        label = { Text("Harga Satuan") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.4f)
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = GoldSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Total Harga: ${formatRupiah(total)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = MonoCodeFamily,
                        color = GoldDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Nama Toko / Supplier *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nomorNota,
                    onValueChange = { nomorNota = it },
                    label = { Text("Nomor Nota *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keterangan,
                    onValueChange = { keterangan = it },
                    label = { Text("Keterangan") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                PhotoPickerField(
                    label = "Upload Foto Nota",
                    base64 = buktiFoto,
                    onPicked = { buktiFoto = it },
                    onClear = { buktiFoto = "" }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedItem, tanggal, qtyLong, priceLong, supplier, nomorNota, buktiFoto, keterangan) },
                enabled = qtyLong >= 1L && supplier.isNotBlank() && nomorNota.isNotBlank() && tanggal.length == 10,
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("Simpan & Tambah Stok")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun ExpenseFormDialog(
    onDismiss: () -> Unit,
    onSave: (String, ExpenseType, Long, String, String, String) -> Unit
) {
    var tanggal by remember { mutableStateOf(todayIsoDate()) }
    var jenis by remember { mutableStateOf(ExpenseType.PERAWATAN) }
    var nominal by remember { mutableStateOf("") }
    var penerima by remember { mutableStateOf("") }
    var keterangan by remember { mutableStateOf("") }
    var buktiFoto by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Pengeluaran Sarpras", color = NavyPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = tanggal,
                    onValueChange = { tanggal = it.take(10) },
                    label = { Text("Tanggal (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "Kategori Pengeluaran",
                    selectedValue = jenis.label,
                    options = ExpenseType.entries.map { it.label },
                    onSelected = { lbl ->
                        jenis = ExpenseType.entries.firstOrNull { it.label == lbl } ?: ExpenseType.LAINNYA
                    }
                )
                OutlinedTextField(
                    value = nominal,
                    onValueChange = { nominal = it.filter(Char::isDigit) },
                    label = { Text("Nominal (Rp) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = penerima,
                    onValueChange = { penerima = it },
                    label = { Text("Penerima *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keterangan,
                    onValueChange = { keterangan = it },
                    label = { Text("Keterangan Pengeluaran *") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                PhotoPickerField(
                    label = "Upload Bukti Transaksi",
                    base64 = buktiFoto,
                    onPicked = { buktiFoto = it },
                    onClear = { buktiFoto = "" }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(tanggal, jenis, nominal.toLongOrNull() ?: 0L, penerima, buktiFoto, keterangan)
                },
                enabled = (nominal.toLongOrNull() ?: 0L) > 0 && penerima.isNotBlank() && keterangan.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
