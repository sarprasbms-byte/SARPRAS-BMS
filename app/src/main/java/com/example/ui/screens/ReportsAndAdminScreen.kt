package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLog
import com.example.data.DefaultCategories
import com.example.data.DefaultLocations
import com.example.data.InventoryItem
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.formatTimestamp
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.RoleBadge
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.util.ReportExporter
import com.example.util.ReportTable
import com.example.util.ReportType
import com.example.util.shareExportFile

@Composable
fun ReportsAndAdminScreen(
    profile: UserProfile?,
    inventory: List<InventoryItem>,
    users: List<UserProfile>,
    activityLogs: List<ActivityLog>,
    buildReport: (ReportType, String, String, String, String) -> ReportTable,
    buildBackupJson: () -> String,
    onUpdateRole: (String, UserRole) -> Unit,
    onUpdateOwnProfile: (String, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    val isStaff = profile?.roleEnum?.isStaff == true
    val isAdmin = profile?.roleEnum?.isAdmin == true
    var selectedTab by remember(initialTab, isStaff) {
        mutableIntStateOf(if (isStaff) initialTab else 1)
    }
    var showEditProfile by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isStaff) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = PureWhite,
                contentColor = NavyPrimary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Laporan", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Akun & Admin", fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        if (selectedTab == 0 && isStaff) {
            ReportsTabContent(
                inventory = inventory,
                buildReport = buildReport,
                onExportPdf = { table ->
                    val file = ReportExporter.exportPdf(context, table)
                    shareExportFile(context, file, "application/pdf", table.title)
                },
                onExportExcel = { table ->
                    val file = ReportExporter.exportExcelCsv(context, table)
                    shareExportFile(context, file, "text/csv", "${table.title} (Excel)")
                }
            )
        } else {
            AccountAndAdminTabContent(
                profile = profile,
                users = users,
                activityLogs = activityLogs,
                isAdmin = isAdmin,
                isStaff = isStaff,
                onEditProfile = { showEditProfile = true },
                onBackupJson = {
                    val json = buildBackupJson()
                    val file = ReportExporter.exportJsonBackupFile(context, json)
                    shareExportFile(context, file, "application/json", "Backup SIM SARPRAS")
                },
                onUpdateRole = onUpdateRole,
                onSignOut = onSignOut
            )
        }
    }

    if (showEditProfile && profile != null) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditProfile = false },
            onSave = { name, nis, kelas ->
                onUpdateOwnProfile(name, nis, kelas) { showEditProfile = false }
            }
        )
    }
}

@Composable
private fun ReportsTabContent(
    inventory: List<InventoryItem>,
    buildReport: (ReportType, String, String, String, String) -> ReportTable,
    onExportPdf: (ReportTable) -> Unit,
    onExportExcel: (ReportTable) -> Unit
) {
    var reportType by remember { mutableStateOf(ReportType.INVENTARIS) }
    var yearFilter by remember { mutableStateOf("Semua") }
    var monthFilter by remember { mutableStateOf("Semua") }
    var categoryFilter by remember { mutableStateOf("Semua") }
    var locationFilter by remember { mutableStateOf("Semua") }

    val years = listOf("Semua", "2024", "2025", "2026", "2027")
    val months = listOf("Semua", "01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12")
    val categories = remember(inventory) {
        listOf("Semua") + (DefaultCategories + inventory.map { it.kategori }).distinct().sorted()
    }
    val locations = remember(inventory) {
        listOf("Semua") + (DefaultLocations + inventory.map { it.lokasi }).distinct().sorted()
    }

    val previewTable = remember(reportType, yearFilter, monthFilter, categoryFilter, locationFilter, inventory) {
        buildReport(reportType, yearFilter, monthFilter, categoryFilter, locationFilter)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Generator Laporan Resmi", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Text(
                        "Dilengkapi kop resmi SMK Bogor Muhiddin School & kolom pengesahan Wakasek Sarpras.",
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color(0xFF64748B)
                    )
                    DropdownSelectorField(
                        label = "Jenis Laporan",
                        selectedValue = reportType.label,
                        options = ReportType.entries.map { it.label },
                        onSelected = { lbl ->
                            reportType = ReportType.entries.firstOrNull { it.label == lbl } ?: ReportType.INVENTARIS
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelectorField(
                            label = "Tahun",
                            selectedValue = yearFilter,
                            options = years,
                            onSelected = { yearFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                        DropdownSelectorField(
                            label = "Bulan",
                            selectedValue = monthFilter,
                            options = months,
                            onSelected = { monthFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DropdownSelectorField(
                            label = "Kategori",
                            selectedValue = categoryFilter,
                            options = categories,
                            onSelected = { categoryFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                        DropdownSelectorField(
                            label = "Lokasi",
                            selectedValue = locationFilter,
                            options = locations,
                            onSelected = { locationFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onExportPdf(previewTable) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unduh PDF")
                        }
                        Button(
                            onClick = { onExportExcel(previewTable) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel (CSV)")
                        }
                    }
                }
            }
        }

        // Live preview card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavySoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pratinjau Data (${previewTable.rows.size} baris)", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(previewTable.footerSummary, style = MaterialTheme.typography.bodySmall, color = GoldDark, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (previewTable.rows.isEmpty()) {
            item {
                EmptyStateBox(
                    icon = Icons.Rounded.Description,
                    title = "Tidak ada data sesuai filter",
                    message = "Sesuaikan filter tahun, bulan, kategori, atau lokasi."
                )
            }
        } else {
            items(previewTable.rows.take(20)) { row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = row.take(2).joinToString(" • "),
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = row.drop(2).joinToString(" | "),
                            style = MaterialTheme.typography.bodySmall,
                            color = androidx.compose.ui.graphics.Color(0xFF475569)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountAndAdminTabContent(
    profile: UserProfile?,
    users: List<UserProfile>,
    activityLogs: List<ActivityLog>,
    isAdmin: Boolean,
    isStaff: Boolean,
    onEditProfile: () -> Unit,
    onBackupJson: () -> Unit,
    onUpdateRole: (String, UserRole) -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Own profile card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavyPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(GoldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (profile?.fullName?.firstOrNull() ?: 'S').uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = NavyPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.fullName.orEmpty().ifBlank { "Pengguna SIM SARPRAS" },
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite
                            )
                            Text(
                                text = profile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldBright
                            )
                            if (profile?.nis?.isNotBlank() == true || profile?.kelas?.isNotBlank() == true) {
                                Text(
                                    text = "NIS: ${profile.nis.ifBlank { "-" }} • Kelas: ${profile.kelas.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    profile?.let { RoleBadge(it.roleEnum) }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onEditProfile,
                            border = BorderStroke(1.dp, GoldBright),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Profil", color = GoldBright)
                        }
                        Button(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Keluar")
                        }
                    }
                }
            }
        }

        // Database Backup (Admin & Petugas)
        if (isStaff) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GoldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, tint = GoldDark)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cadangkan Database (JSON)", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Text("Ekspor seluruh inventaris, transaksi, pinjaman & log aktivitas.", style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color(0xFF64748B))
                        }
                        Button(
                            onClick = onBackupJson,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                        ) {
                            Text("Backup")
                        }
                    }
                }
            }
        }

        // Admin User Management
        if (isAdmin) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kelola Akun & Hak Akses (${users.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                }
            }
            items(users, key = { it.userId.ifBlank { it.email } }) { user ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.fullName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(user.email, style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color(0xFF64748B))
                            }
                            RoleBadge(user.roleEnum)
                        }
                        if (user.userId != profile?.userId) {
                            DropdownSelectorField(
                                label = "Ubah Hak Akses",
                                selectedValue = user.roleEnum.label,
                                options = UserRole.entries.map { it.label },
                                onSelected = { lbl ->
                                    val newRole = UserRole.entries.firstOrNull { it.label == lbl } ?: UserRole.SISWA
                                    if (newRole != user.roleEnum) onUpdateRole(user.userId, newRole)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Activity Audit Log (Staff)
        if (isStaff) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Riwayat Aktivitas Pengguna", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                }
            }
            items(activityLogs.take(25), key = { it.id.ifBlank { it.hashCode().toString() } }) { act ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${act.modul} • ${act.aksi}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                            Text(formatTimestamp(act.createdAt), style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color(0xFF94A3B8))
                        }
                        Text(act.detail, style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                        Text("${act.actorName} (${UserRole.fromRaw(act.actorRole).label})", style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color(0xFF64748B))
                    }
                }
            }
        }
    }
}
