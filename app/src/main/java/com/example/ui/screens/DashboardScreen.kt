package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ActivityLog
import com.example.data.LoanRecord
import com.example.data.UserProfile
import com.example.data.formatRupiahCompact
import com.example.data.formatTimestamp
import com.example.ui.DashboardMetrics
import com.example.ui.components.ConditionDonutChart
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.GroupedMonthlyBarChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LoanStatusBadge
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCobalt
import com.example.ui.theme.StatusCobaltBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    metrics: DashboardMetrics,
    recentActivities: List<ActivityLog>,
    myLoans: List<LoanRecord>,
    onGoInventory: () -> Unit,
    onGoTransactions: () -> Unit,
    onGoLoans: () -> Unit,
    onGoMaintenance: () -> Unit,
    onGoReports: () -> Unit
) {
    val isStaff = profile?.roleEnum?.isStaff == true
    val previewCampus = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_campus_hero_1798445361991)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Executive Hero Campus Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NavyPrimary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.img_campus_hero_1798445361991,
                        contentDescription = "Gedung SMK Bogor Muhiddin School",
                        placeholder = previewCampus,
                        error = previewCampus,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to NavyDeep.copy(alpha = 0.94f),
                                    0.65f to NavyPrimary.copy(alpha = 0.72f),
                                    1f to NavyPrimary.copy(alpha = 0.35f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Surface(
                                shape = CircleShape,
                                color = GoldPrimary.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = profile?.roleEnum?.label ?: "Memuat akun…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Selamat datang, ${profile?.fullName?.substringBefore(" ").orEmpty().ifBlank { "Pengguna" }}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.school_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f),
                                maxLines = 2
                            )
                        }
                        if (isStaff && (metrics.pendingLoanCount > 0 || metrics.overdueLoanCount > 0)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (metrics.pendingLoanCount > 0) {
                                    AlertChip(
                                        text = "${metrics.pendingLoanCount} Menunggu Persetujuan",
                                        color = GoldBright,
                                        onClick = onGoLoans
                                    )
                                }
                                if (metrics.overdueLoanCount > 0) {
                                    AlertChip(
                                        text = "${metrics.overdueLoanCount} Terlambat",
                                        color = Color(0xFFFFB4AB),
                                        onClick = onGoLoans
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ringkasan Sarana & Prasarana",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "Total Inventaris",
                        value = "${metrics.totalJenisBarang}",
                        subtitle = "Jenis barang terdaftar",
                        icon = Icons.Rounded.Widgets,
                        accentColor = NavyPrimary,
                        accentBg = NavySoft,
                        modifier = Modifier.weight(1f),
                        onClick = onGoInventory
                    )
                    KpiMetricCard(
                        title = "Total Jumlah Stok",
                        value = "${metrics.totalStok}",
                        subtitle = "Unit keseluruhan",
                        icon = Icons.Rounded.Inventory2,
                        accentColor = StatusEmerald,
                        accentBg = StatusEmeraldBg,
                        modifier = Modifier.weight(1f),
                        onClick = onGoInventory
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "Sedang Dipinjam",
                        value = "${metrics.totalSedangDipinjam}",
                        subtitle = "Unit aktif dipakai",
                        icon = Icons.Rounded.SwapHoriz,
                        accentColor = StatusCobalt,
                        accentBg = StatusCobaltBg,
                        modifier = Modifier.weight(1f),
                        onClick = onGoLoans
                    )
                    KpiMetricCard(
                        title = "Rusak / Perbaikan",
                        value = "${metrics.totalPerluPerbaikan}",
                        subtitle = "Perlu tindak lanjut",
                        icon = Icons.Rounded.WarningAmber,
                        accentColor = StatusCrimson,
                        accentBg = StatusCrimsonBg,
                        modifier = Modifier.weight(1f),
                        onClick = if (isStaff) onGoMaintenance else onGoInventory
                    )
                }
                if (isStaff) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard(
                            title = "Total Pembelian",
                            value = formatRupiahCompact(metrics.totalPembelian),
                            subtitle = "Akumulasi barang masuk",
                            icon = Icons.Rounded.ShoppingCart,
                            accentColor = GoldDark,
                            accentBg = GoldSoft,
                            modifier = Modifier.weight(1f),
                            onClick = onGoTransactions
                        )
                        KpiMetricCard(
                            title = "Total Pengeluaran",
                            value = formatRupiahCompact(metrics.totalPengeluaran),
                            subtitle = "Perawatan & operasional",
                            icon = Icons.Rounded.Payments,
                            accentColor = StatusAmber,
                            accentBg = StatusAmberBg,
                            modifier = Modifier.weight(1f),
                            onClick = onGoTransactions
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Akses Cepat",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Inventaris", Icons.Rounded.Inventory2, Modifier.weight(1f), onGoInventory)
                    QuickActionTile("Pinjam", Icons.Rounded.PendingActions, Modifier.weight(1f), onGoLoans)
                    if (isStaff) {
                        QuickActionTile("Transaksi", Icons.Rounded.AccountBalanceWallet, Modifier.weight(1f), onGoTransactions)
                        QuickActionTile("Laporan", Icons.Rounded.Add, Modifier.weight(1f), onGoReports)
                    }
                }
            }
        }

        // Charts (Staff & Admin)
        if (isStaff) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Grafik Pembelian & Pengeluaran",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary
                        )
                        Text(
                            text = "Perbandingan realisasi anggaran bulanan",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )
                        Spacer(Modifier.height(14.dp))
                        GroupedMonthlyBarChart(metrics.monthlyFinance)
                    }
                }
            }
        }

        // Condition Donut Chart
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Kondisi Aset Sekolah",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyPrimary
                            )
                            Text(
                                text = "Pemantauan kelayakan sarana prasarana",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B)
                            )
                        }
                        if (isStaff) {
                            Surface(
                                shape = CircleShape,
                                color = NavySoft,
                                modifier = Modifier.clickable(onClick = onGoMaintenance)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Build, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Kelola", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ConditionDonutChart(metrics.conditionCounts)
                }
            }
        }

        // Recent Activity (Staff) OR Personal Loan Status (Siswa)
        if (isStaff) {
            item {
                Text(
                    text = "Aktivitas Terbaru",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary
                )
            }
            if (recentActivities.isEmpty()) {
                item {
                    EmptyStateBox(
                        icon = Icons.Rounded.History,
                        title = "Belum ada aktivitas tercatat",
                        message = "Setiap penambahan barang, pembelian, peminjaman, dan perawatan akan terekam di sini."
                    )
                }
            } else {
                items(recentActivities.take(8), key = { it.id.ifBlank { it.hashCode().toString() } }) { act ->
                    ActivityRowCard(act)
                }
            }
        } else {
            item {
                Text(
                    text = "Peminjaman Terbaru Saya",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary
                )
            }
            if (myLoans.isEmpty()) {
                item {
                    EmptyStateBox(
                        icon = Icons.Rounded.PendingActions,
                        title = "Belum ada riwayat peminjaman",
                        message = "Ajukan peminjaman barang sekolah dengan mudah melalui menu Pinjaman."
                    )
                }
            } else {
                items(myLoans.take(5), key = { it.id.ifBlank { it.hashCode().toString() } }) { loan ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onGoLoans)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(loan.namaBarang, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(
                                    "${loan.jumlah} unit • ${loan.tanggalPinjam} s.d. ${loan.tanggalKembali}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B)
                                )
                            }
                            LoanStatusBadge(loan.effectiveStatus)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AlertChip(text: String, color: Color, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = NavyDeep.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavyPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = GoldBright, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NavyPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ActivityRowCard(act: ActivityLog) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GoldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = GoldDark,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = act.modul,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatTimestamp(act.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = act.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NavyPrimary
                )
                Text(
                    text = "Oleh ${act.actorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}
