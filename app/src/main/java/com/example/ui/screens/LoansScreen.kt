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
import androidx.compose.material.icons.rounded.AssignmentReturn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InventoryItem
import com.example.data.ItemCondition
import com.example.data.LoanRecord
import com.example.data.LoanStatus
import com.example.data.UserProfile
import com.example.data.formatIsoDateDisplay
import com.example.data.todayIsoDate
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.LoanStatusBadge
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald

@Composable
fun LoansScreen(
    profile: UserProfile?,
    inventory: List<InventoryItem>,
    loans: List<LoanRecord>,
    preselectedBorrowItem: InventoryItem?,
    onClearPreselectedItem: () -> Unit,
    onSubmitLoan: (String, String, String, InventoryItem, Long, String, String, String, String, () -> Unit) -> Unit,
    onApproveLoan: (LoanRecord, ItemCondition, String, () -> Unit) -> Unit,
    onRejectLoan: (LoanRecord, String, () -> Unit) -> Unit,
    onReturnLoan: (LoanRecord, ItemCondition, String, () -> Unit) -> Unit,
    onDeleteLoan: (LoanRecord) -> Unit
) {
    val isStaff = profile?.roleEnum?.isStaff == true
    var selectedStatus by remember { mutableStateOf<LoanStatus?>(null) }
    var showCreateForm by remember(preselectedBorrowItem) { mutableStateOf(preselectedBorrowItem != null) }
    var approveTarget by remember { mutableStateOf<LoanRecord?>(null) }
    var rejectTarget by remember { mutableStateOf<LoanRecord?>(null) }
    var returnTarget by remember { mutableStateOf<LoanRecord?>(null) }
    var deleteTarget by remember { mutableStateOf<LoanRecord?>(null) }

    val availableItems = remember(inventory) {
        inventory.filter { it.tersedia > 0 && it.conditionEnum == ItemCondition.BAIK }
    }

    val filtered by remember(loans, selectedStatus) {
        derivedStateOf {
            if (selectedStatus == null) loans else loans.filter { it.effectiveStatus == selectedStatus }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateForm = true },
                containerColor = NavyPrimary,
                contentColor = GoldBright,
                modifier = Modifier.testTag("add_loan_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Ajukan Peminjaman")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(
                color = PureWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("Semua (${loans.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = GoldBright
                        )
                    )
                    LoanStatus.entries.forEach { st ->
                        val count = loans.count { it.effectiveStatus == st }
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = if (selectedStatus == st) null else st },
                            label = { Text("${st.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = GoldBright
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    EmptyStateBox(
                        icon = Icons.Rounded.PendingActions,
                        title = "Belum ada data peminjaman",
                        message = "Ketuk tombol + di kanan bawah untuk mengajukan peminjaman barang sekolah."
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { loan ->
                        LoanCard(
                            loan = loan,
                            isStaff = isStaff,
                            isOwner = loan.userId == profile?.userId,
                            onApprove = { approveTarget = loan },
                            onReject = { rejectTarget = loan },
                            onReturn = { returnTarget = loan },
                            onDelete = { deleteTarget = loan }
                        )
                    }
                }
            }
        }
    }

    if (showCreateForm) {
        if (availableItems.isEmpty()) {
            AlertDialog(
                onDismissRequest = { showCreateForm = false; onClearPreselectedItem() },
                title = { Text("Barang Belum Tersedia", color = NavyPrimary) },
                text = { Text("Saat ini belum ada barang berkondisi Baik dengan stok tersedia untuk dipinjam.") },
                confirmButton = {
                    Button(
                        onClick = { showCreateForm = false; onClearPreselectedItem() },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                    ) { Text("Tutup") }
                }
            )
        } else {
            CreateLoanDialog(
                profile = profile,
                availableItems = availableItems,
                initialItem = preselectedBorrowItem?.takeIf { it.tersedia > 0 } ?: availableItems.first(),
                onDismiss = { showCreateForm = false; onClearPreselectedItem() },
                onSubmit = { nama, nis, kelas, item, qty, tglP, tglK, kep, guru ->
                    onSubmitLoan(nama, nis, kelas, item, qty, tglP, tglK, kep, guru) {
                        showCreateForm = false
                        onClearPreselectedItem()
                    }
                }
            )
        }
    }

    approveTarget?.let { target ->
        LoanActionConditionDialog(
            title = "Setujui & Serahkan Barang",
            subtitle = "${target.namaBarang} (${target.jumlah} unit) untuk ${target.namaSiswa}",
            conditionLabel = "Kondisi Saat Dipinjam",
            noteLabel = "Catatan Penyerahan",
            confirmText = "Setujui & Kurangi Stok",
            confirmColor = StatusEmerald,
            onDismiss = { approveTarget = null },
            onConfirm = { cond, note -> onApproveLoan(target, cond, note) { approveTarget = null } }
        )
    }

    returnTarget?.let { target ->
        LoanActionConditionDialog(
            title = "Konfirmasi Pengembalian",
            subtitle = "${target.namaBarang} (${target.jumlah} unit) dari ${target.namaSiswa}",
            conditionLabel = "Kondisi Saat Dikembalikan",
            noteLabel = "Catatan Pengembalian",
            confirmText = "Terima & Kembalikan Stok",
            confirmColor = NavyPrimary,
            onDismiss = { returnTarget = null },
            onConfirm = { cond, note -> onReturnLoan(target, cond, note) { returnTarget = null } }
        )
    }

    rejectTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Tolak Pengajuan?", color = StatusCrimson, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pengajuan pinjam ${target.namaBarang} oleh ${target.namaSiswa} akan ditolak.")
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Alasan Penolakan") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onRejectLoan(target, reason) { rejectTarget = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson)
                ) { Text("Tolak") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Batal") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = "Batalkan Pengajuan?",
            message = "Pengajuan pinjam ${target.namaBarang} akan dihapus.",
            confirmText = "Batalkan",
            onConfirm = { onDeleteLoan(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun LoanCard(
    loan: LoanRecord,
    isStaff: Boolean,
    isOwner: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onReturn: () -> Unit,
    onDelete: () -> Unit
) {
    val eff = loan.effectiveStatus
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = loan.kodeInventaris,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoCodeFamily,
                    color = NavyPrimary
                )
                LoanStatusBadge(eff)
            }
            Spacer(Modifier.height(6.dp))
            Text(loan.namaBarang, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            Text(
                text = "${loan.namaSiswa} • NIS ${loan.nis} • Kelas ${loan.kelas}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Jumlah: ${loan.jumlah} unit • ${formatIsoDateDisplay(loan.tanggalPinjam)} s.d. ${formatIsoDateDisplay(loan.tanggalKembali)}",
                style = MaterialTheme.typography.labelMedium,
                color = NavyPrimary
            )
            Text(
                text = "Keperluan: ${loan.keperluan}" + if (loan.guruPembimbing.isNotBlank()) " (Pembimbing: ${loan.guruPembimbing})" else "",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )
            if (loan.catatanPinjam.isNotBlank() || loan.kondisiPinjam.isNotBlank()) {
                Text(
                    text = "Pinjam: ${ItemCondition.fromRaw(loan.kondisiPinjam).label} ${if (loan.catatanPinjam.isNotBlank()) "• ${loan.catatanPinjam}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569)
                )
            }
            if (loan.catatanKembali.isNotBlank() || loan.kondisiKembali.isNotBlank()) {
                Text(
                    text = "Kembali (${loan.tanggalKembaliAktual}): ${ItemCondition.fromRaw(loan.kondisiKembali).label} ${if (loan.catatanKembali.isNotBlank()) "• ${loan.catatanKembali}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusEmerald
                )
            }

            if (isStaff && eff == LoanStatus.MENUNGGU) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StatusCrimson),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusCrimson)
                        Spacer(Modifier.width(4.dp))
                        Text("Tolak", color = StatusCrimson)
                    }
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Setujui")
                    }
                }
            } else if (isStaff && (eff == LoanStatus.DIPINJAM || eff == LoanStatus.DISETUJUI || eff == LoanStatus.TERLAMBAT)) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onReturn,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AssignmentReturn, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldBright)
                    Spacer(Modifier.width(6.dp))
                    Text("Catat Pengembalian Barang")
                }
            } else if (isOwner && eff == LoanStatus.MENUNGGU) {
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Batalkan", tint = StatusCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateLoanDialog(
    profile: UserProfile?,
    availableItems: List<InventoryItem>,
    initialItem: InventoryItem,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, InventoryItem, Long, String, String, String, String) -> Unit
) {
    var selectedItem by remember { mutableStateOf(initialItem) }
    var nama by remember { mutableStateOf(profile?.fullName.orEmpty()) }
    var nis by remember { mutableStateOf(profile?.nis.orEmpty()) }
    var kelas by remember { mutableStateOf(profile?.kelas.orEmpty()) }
    var jumlah by remember { mutableStateOf("1") }
    var tglPinjam by remember { mutableStateOf(todayIsoDate()) }
    var tglKembali by remember { mutableStateOf(todayIsoDate()) }
    var keperluan by remember { mutableStateOf("") }
    var guru by remember { mutableStateOf("") }

    val qty = jumlah.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajukan Peminjaman Barang", color = NavyPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelectorField(
                    label = "Barang yang Dipinjam",
                    selectedValue = "${selectedItem.namaBarang} (Sisa ${selectedItem.tersedia})",
                    options = availableItems.map { "${it.kodeInventaris} — ${it.namaBarang} (Sisa ${it.tersedia})" },
                    onSelected = { lbl ->
                        val code = lbl.substringBefore(" — ")
                        availableItems.firstOrNull { it.kodeInventaris == code }?.let { selectedItem = it }
                    }
                )
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Siswa *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nis,
                        onValueChange = { nis = it },
                        label = { Text("NIS *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kelas,
                        onValueChange = { kelas = it },
                        label = { Text("Kelas *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = jumlah,
                    onValueChange = { jumlah = it.filter(Char::isDigit) },
                    label = { Text("Jumlah Unit (Maks ${selectedItem.tersedia}) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tglPinjam,
                        onValueChange = { tglPinjam = it.take(10) },
                        label = { Text("Tgl Pinjam") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tglKembali,
                        onValueChange = { tglKembali = it.take(10) },
                        label = { Text("Tgl Kembali") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = keperluan,
                    onValueChange = { keperluan = it },
                    label = { Text("Keperluan Peminjaman *") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = guru,
                    onValueChange = { guru = it },
                    label = { Text("Guru Pembimbing (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(nama, nis, kelas, selectedItem, qty, tglPinjam, tglKembali, keperluan, guru) },
                enabled = nama.isNotBlank() && nis.isNotBlank() && kelas.isNotBlank() &&
                    keperluan.isNotBlank() && qty in 1..selectedItem.tersedia &&
                    tglPinjam.length == 10 && tglKembali.length == 10,
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Text("Kirim Pengajuan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun LoanActionConditionDialog(
    title: String,
    subtitle: String,
    conditionLabel: String,
    noteLabel: String,
    confirmText: String,
    confirmColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (ItemCondition, String) -> Unit
) {
    var kondisi by remember { mutableStateOf(ItemCondition.BAIK) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = NavyPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                DropdownSelectorField(
                    label = conditionLabel,
                    selectedValue = kondisi.label,
                    options = ItemCondition.entries.map { it.label },
                    onSelected = { lbl ->
                        kondisi = ItemCondition.entries.firstOrNull { it.label == lbl } ?: ItemCondition.BAIK
                    }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(noteLabel) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(kondisi, note) },
                colors = ButtonDefaults.buttonColors(containerColor = confirmColor)
            ) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
