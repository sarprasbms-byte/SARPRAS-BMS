package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExpenseType
import com.example.data.InventoryItem
import com.example.data.ItemCondition
import com.example.data.LoanStatus
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.formatRupiahCompact
import com.example.ui.MonthlyFinancePoint
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.NavyContainer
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
import com.example.ui.theme.StatusSlate
import com.example.ui.theme.StatusSlateBg
import com.example.util.decodeBase64Bitmap
import com.example.util.generateQrBitmap
import com.example.util.shareBitmapPng
import com.example.util.uriToCompressedBase64

@Composable
fun SimSarprasBrandHeader(
    profile: UserProfile?,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewLogo = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_simsarpras_mark_1798445340708)
    } else null

    Surface(
        color = NavyPrimary,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.ic_simsarpras_mark_1798445340708,
                        contentDescription = "Logo SIM SARPRAS",
                        placeholder = previewLogo,
                        error = previewLogo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (profile != null) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = GoldPrimary.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, GoldBright.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = when (profile.roleEnum) {
                                        UserRole.ADMIN -> "ADMIN"
                                        UserRole.PETUGAS -> "PETUGAS"
                                        UserRole.SISWA -> "SISWA"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldBright,
                                    fontSize = 9.5.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.school_name),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.testTag("header_profile_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NavyContainer,
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profil & Akun",
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(GoldDark, GoldBright, GoldPrimary, GoldDark)
                        )
                    )
            )
        }
    }
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    accentBg: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF526074),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = NavyPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(text: String, textColor: Color, bgColor: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontSize = 10.5.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ConditionBadge(condition: ItemCondition) {
    val (fg, bg) = when (condition) {
        ItemCondition.BAIK -> StatusEmerald to StatusEmeraldBg
        ItemCondition.RUSAK_RINGAN -> StatusAmber to StatusAmberBg
        ItemCondition.RUSAK_BERAT -> StatusCrimson to StatusCrimsonBg
        ItemCondition.DALAM_PERBAIKAN -> StatusCobalt to StatusCobaltBg
        ItemCondition.TIDAK_DAPAT_DIGUNAKAN -> StatusSlate to StatusSlateBg
    }
    StatusPill(condition.label, fg, bg)
}

@Composable
fun LoanStatusBadge(status: LoanStatus) {
    val (fg, bg) = when (status) {
        LoanStatus.MENUNGGU -> StatusAmber to StatusAmberBg
        LoanStatus.DISETUJUI -> StatusCobalt to StatusCobaltBg
        LoanStatus.DIPINJAM -> NavyPrimary to NavySoft
        LoanStatus.DIKEMBALIKAN -> StatusEmerald to StatusEmeraldBg
        LoanStatus.DITOLAK -> StatusCrimson to StatusCrimsonBg
        LoanStatus.TERLAMBAT -> StatusCrimson to StatusCrimsonBg
    }
    StatusPill(status.label, fg, bg)
}

@Composable
fun ExpenseBadge(type: ExpenseType) {
    val (fg, bg) = when (type) {
        ExpenseType.PERAWATAN -> StatusCobalt to StatusCobaltBg
        ExpenseType.PERBAIKAN -> StatusAmber to StatusAmberBg
        ExpenseType.OPERASIONAL -> NavyPrimary to NavySoft
        ExpenseType.PERLENGKAPAN -> StatusEmerald to StatusEmeraldBg
        ExpenseType.PENGGANTIAN -> StatusCrimson to StatusCrimsonBg
        ExpenseType.LAINNYA -> StatusSlate to StatusSlateBg
    }
    StatusPill(type.label, fg, bg)
}

@Composable
fun RoleBadge(role: UserRole) {
    val (fg, bg) = when (role) {
        UserRole.ADMIN -> GoldDark to GoldSoft
        UserRole.PETUGAS -> NavyPrimary to NavySoft
        UserRole.SISWA -> StatusEmerald to StatusEmeraldBg
    }
    StatusPill(role.label, fg, bg)
}

@Composable
fun ItemThumbnail(
    fotoBase64: String,
    contentDescription: String,
    size: Dp = 56.dp,
    cornerRadius: Dp = 12.dp
) {
    val bitmap = remember(fotoBase64) { decodeBase64Bitmap(fotoBase64) }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(NavySoft)
            .border(1.dp, BorderLight, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Inventory2,
                contentDescription = contentDescription,
                tint = NavyPrimary.copy(alpha = 0.55f),
                modifier = Modifier.size(size * 0.45f)
            )
        }
    }
}

@Composable
fun GroupedMonthlyBarChart(
    points: List<MonthlyFinancePoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        EmptyStateBox(
            icon = Icons.Rounded.Inventory2,
            title = "Belum ada data transaksi bulanan",
            message = "Grafik pembelian & pengeluaran akan muncul otomatis setelah transaksi dicatat.",
            modifier = modifier.height(170.dp)
        )
        return
    }

    val maxVal = points.maxOf { maxOf(it.pembelian, it.pengeluaran) }.coerceAtLeast(1L)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = NavyPrimary, label = "Pembelian")
            LegendDot(color = GoldPrimary, label = "Pengeluaran")
            Spacer(Modifier.weight(1f))
            Text(
                text = "Puncak: ${formatRupiahCompact(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF64748B)
            )
        }
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
        ) {
            val chartHeight = size.height - 8f
            val gridSteps = 3
            for (i in 0..gridSteps) {
                val y = chartHeight - (chartHeight * i / gridSteps)
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
            }
            val groupWidth = size.width / points.size
            val barWidth = (groupWidth * 0.28f).coerceIn(10f, 36f)
            val gap = barWidth * 0.28f

            points.forEachIndexed { idx, p ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val buyH = (p.pembelian.toFloat() / maxVal.toFloat()) * (chartHeight - 10f)
                val expH = (p.pengeluaran.toFloat() / maxVal.toFloat()) * (chartHeight - 10f)

                drawRoundRect(
                    color = NavyPrimary,
                    topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - buyH),
                    size = Size(barWidth, buyH.coerceAtLeast(if (p.pembelian > 0) 6f else 0f)),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = GoldPrimary,
                    topLeft = Offset(centerX + gap / 2f, chartHeight - expH),
                    size = Size(barWidth, expH.coerceAtLeast(if (p.pengeluaran > 0) 6f else 0f)),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { p ->
                Text(
                    text = p.monthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
    }
}

@Composable
fun ConditionDonutChart(
    counts: Map<ItemCondition, Int>,
    modifier: Modifier = Modifier
) {
    val total = counts.values.sum()
    val entries = listOf(
        ItemCondition.BAIK to StatusEmerald,
        ItemCondition.RUSAK_RINGAN to StatusAmber,
        ItemCondition.DALAM_PERBAIKAN to StatusCobalt,
        ItemCondition.RUSAK_BERAT to StatusCrimson,
        ItemCondition.TIDAK_DAPAT_DIGUNAKAN to StatusSlate
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(122.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val strokeWidth = 22.dp.toPx()
                if (total == 0) {
                    drawArc(
                        color = Color(0xFFE2E8F0),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    var start = -90f
                    entries.forEach { (cond, color) ->
                        val c = counts[cond] ?: 0
                        if (c > 0) {
                            val sweep = (c.toFloat() / total.toFloat()) * 360f
                            drawArc(
                                color = color,
                                startAngle = start,
                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            start += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$total",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Jenis",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            entries.forEach { (cond, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = cond.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF334155),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${counts[cond] ?: 0}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoCodeFamily,
                        color = NavyPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoPickerField(
    label: String,
    base64: String,
    onPicked: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uriToCompressedBase64(context, uri)?.let { onPicked(it) }
        }
    }
    val preview = remember(base64) { decodeBase64Bitmap(base64) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NavySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = NavyPrimary
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                Text(
                    text = if (preview != null) "Foto tersimpan • Ketuk untuk mengganti" else "Ketuk untuk pilih dari galeri (opsional)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }
            if (preview != null) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hapus foto", tint = StatusCrimson)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelectorField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onSelected(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun QrCodeDialog(
    item: InventoryItem,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrPayload = "SIMSARPRAS|${item.kodeInventaris}|${item.namaBarang}|${item.lokasi}"
    val qrBitmap = remember(qrPayload) { generateQrBitmap(qrPayload, 560) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "QR Code Inventaris",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyPrimary
                )
                Text(
                    text = "SMK Bogor Muhiddin School",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDark
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(2.dp, GoldBorder),
                    modifier = Modifier.size(216.dp)
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code ${item.kodeInventaris}",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavySoft
                ) {
                    Text(
                        text = item.kodeInventaris,
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = MonoCodeFamily,
                        color = NavyPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.namaBarang,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${item.lokasi} • ${item.kategori}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tutup")
                    }
                    Button(
                        onClick = {
                            if (qrBitmap != null) {
                                shareBitmapPng(
                                    context,
                                    qrBitmap,
                                    "QR_${item.kodeInventaris}.png",
                                    "Label QR ${item.kodeInventaris}"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldBright)
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateBox(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(NavySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = NavyPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String = "Hapus",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = NavyPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = { onConfirm(); onDismiss() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) StatusCrimson else NavyPrimary
                )
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun EditProfileDialog(
    profile: UserProfile,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var nis by remember(profile) { mutableStateOf(profile.nis) }
    var kelas by remember(profile) { mutableStateOf(profile.kelas) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Perbarui Profil", color = NavyPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nis,
                    onValueChange = { nis = it },
                    label = { Text("NIS / NIP (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kelas,
                    onValueChange = { kelas = it },
                    label = { Text("Kelas / Jabatan (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fullName, nis, kelas) },
                enabled = fullName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
