package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLog
import com.example.data.ExpenseRecord
import com.example.data.ExpenseType
import com.example.data.InventoryItem
import com.example.data.ItemCondition
import com.example.data.LoanRecord
import com.example.data.LoanStatus
import com.example.data.MaintenanceRecord
import com.example.data.PurchaseRecord
import com.example.data.SarprasRepository
import com.example.data.StockLog
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.formatRupiah
import com.example.util.ReportTable
import com.example.util.ReportType
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonthlyFinancePoint(
    val monthLabel: String,
    val monthKey: String,
    val pembelian: Long,
    val pengeluaran: Long
)

data class DashboardMetrics(
    val totalJenisBarang: Int = 0,
    val totalStok: Long = 0L,
    val totalSedangDipinjam: Long = 0L,
    val totalPerluPerbaikan: Int = 0,
    val totalPembelian: Long = 0L,
    val totalPengeluaran: Long = 0L,
    val totalBiayaPemeliharaan: Long = 0L,
    val pendingLoanCount: Int = 0,
    val overdueLoanCount: Int = 0,
    val monthlyFinance: List<MonthlyFinancePoint> = emptyList(),
    val conditionCounts: Map<ItemCondition, Int> = emptyMap()
)

data class ToastEvent(val message: String, val isError: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
class SarprasViewModel(
    private val repository: SarprasRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private val _isProfileReady = MutableStateFlow(false)
    val isProfileReady: StateFlow<Boolean> = _isProfileReady.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<ToastEvent>()
    val events: SharedFlow<ToastEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(firebaseUser)
            res.onFailure { err ->
                emitToast(err.localizedMessage ?: "Gagal memuat profil akun.", isError = true)
            }
            _isProfileReady.value = true
        }
    }

    private fun <T> Flow<List<T>>.safeListState(tag: String): StateFlow<List<T>> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Stream error ($tag): ${(fsError ?: error).message}")
            emit(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val userProfile: StateFlow<UserProfile?> = _isProfileReady
        .flatMapLatest { ready ->
            if (!ready) flowOf(null) else repository.observeUserProfile(currentUserId)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Profile stream error: ${(fsError ?: error).message}")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val inventory: StateFlow<List<InventoryItem>> = _isProfileReady
        .flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else repository.observeInventory(currentUserId)
        }
        .safeListState("inventory")

    val loans: StateFlow<List<LoanRecord>> = userProfile
        .flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList())
            else repository.observeLoans(currentUserId, profile.roleEnum.isStaff)
        }
        .safeListState("loans")

    val purchases: StateFlow<List<PurchaseRecord>> = userProfile
        .flatMapLatest { profile ->
            if (profile?.roleEnum?.isStaff == true) repository.observePurchases(currentUserId)
            else flowOf(emptyList())
        }
        .safeListState("purchases")

    val expenses: StateFlow<List<ExpenseRecord>> = userProfile
        .flatMapLatest { profile ->
            if (profile?.roleEnum?.isStaff == true) repository.observeExpenses(currentUserId)
            else flowOf(emptyList())
        }
        .safeListState("expenses")

    val maintenance: StateFlow<List<MaintenanceRecord>> = userProfile
        .flatMapLatest { profile ->
            if (profile?.roleEnum?.isStaff == true) repository.observeMaintenance(currentUserId)
            else flowOf(emptyList())
        }
        .safeListState("maintenance")

    val stockLogs: StateFlow<List<StockLog>> = userProfile
        .flatMapLatest { profile ->
            if (profile?.roleEnum?.isStaff == true) repository.observeStockLogs(currentUserId)
            else flowOf(emptyList())
        }
        .safeListState("stock_logs")

    val activityLogs: StateFlow<List<ActivityLog>> = userProfile
        .flatMapLatest { profile ->
            if (profile?.roleEnum?.isStaff == true) repository.observeActivityLogs(currentUserId)
            else flowOf(emptyList())
        }
        .safeListState("activity_logs")

    val allUsers: StateFlow<List<UserProfile>> = userProfile
        .flatMapLatest { profile ->
            if (profile?.roleEnum?.isStaff == true) repository.observeAllUsers(currentUserId)
            else flowOf(emptyList())
        }
        .safeListState("users")

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        inventory,
        purchases,
        expenses,
        loans,
        maintenance
    ) { inv, pur, exp, ln, mnt ->
        val conditionCounts = ItemCondition.entries.associateWith { cond ->
            inv.count { it.conditionEnum == cond }
        }
        val monthNames = mapOf(
            "01" to "Jan", "02" to "Feb", "03" to "Mar", "04" to "Apr",
            "05" to "Mei", "06" to "Jun", "07" to "Jul", "08" to "Agu",
            "09" to "Sep", "10" to "Okt", "11" to "Nov", "12" to "Des"
        )
        val allMonths = (pur.map { it.tanggalPembelian.take(7) } + exp.map { it.tanggal.take(7) })
            .filter { it.length == 7 }
            .distinct()
            .sorted()
            .takeLast(6)

        val monthlyFinance = if (allMonths.isEmpty()) {
            emptyList()
        } else {
            allMonths.map { ym ->
                val mm = ym.substringAfter("-")
                MonthlyFinancePoint(
                    monthLabel = monthNames[mm] ?: mm,
                    monthKey = ym,
                    pembelian = pur.filter { it.tanggalPembelian.startsWith(ym) }.sumOf { it.totalHarga },
                    pengeluaran = exp.filter { it.tanggal.startsWith(ym) }.sumOf { it.nominal }
                )
            }
        }

        DashboardMetrics(
            totalJenisBarang = inv.size,
            totalStok = inv.sumOf { it.jumlah },
            totalSedangDipinjam = inv.sumOf { it.sedangDipinjam },
            totalPerluPerbaikan = inv.count { it.conditionEnum.needsAttention },
            totalPembelian = pur.sumOf { it.totalHarga },
            totalPengeluaran = exp.sumOf { it.nominal },
            totalBiayaPemeliharaan = mnt.sumOf { it.biaya },
            pendingLoanCount = ln.count { it.statusEnum == LoanStatus.MENUNGGU },
            overdueLoanCount = ln.count { it.effectiveStatus == LoanStatus.TERLAMBAT },
            monthlyFinance = monthlyFinance,
            conditionCounts = conditionCounts
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardMetrics())

    private fun currentActor(): UserProfile =
        userProfile.value ?: UserProfile(
            userId = currentUserId,
            fullName = firebaseUser.displayName ?: "Pengguna",
            email = firebaseUser.email.orEmpty(),
            role = UserRole.SISWA.name
        )

    private suspend fun emitToast(message: String, isError: Boolean = false) {
        _events.emit(ToastEvent(message, isError))
    }

    private fun runAction(successMessage: String, onSuccess: () -> Unit = {}, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    emitToast(successMessage)
                    onSuccess()
                }.onFailure { err ->
                    emitToast(err.localizedMessage ?: "Operasi gagal diproses.", isError = true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateProfile(fullName: String, nis: String, kelas: String, onDone: () -> Unit) =
        runAction("Profil berhasil diperbarui.", onDone) {
            repository.updateOwnProfile(fullName, nis, kelas)
        }

    fun updateUserRole(targetUserId: String, newRole: UserRole) =
        runAction("Peran pengguna diperbarui ke ${newRole.label}.") {
            repository.updateUserRole(targetUserId, newRole, currentActor())
        }

    fun addInventoryItem(
        kode: String,
        nama: String,
        kategori: String,
        merekSpek: String,
        tahun: Long,
        lokasi: String,
        jumlah: Long,
        kondisi: ItemCondition,
        harga: Long,
        fotoBase64: String,
        onDone: () -> Unit
    ) = runAction("Barang inventaris berhasil ditambahkan.", onDone) {
        repository.addInventoryItem(kode, nama, kategori, merekSpek, tahun, lokasi, jumlah, kondisi, harga, fotoBase64, currentActor())
    }

    fun updateInventoryItem(
        existing: InventoryItem,
        kode: String,
        nama: String,
        kategori: String,
        merekSpek: String,
        tahun: Long,
        lokasi: String,
        jumlah: Long,
        kondisi: ItemCondition,
        harga: Long,
        fotoBase64: String,
        onDone: () -> Unit
    ) = runAction("Data barang berhasil diperbarui.", onDone) {
        repository.updateInventoryItem(existing, kode, nama, kategori, merekSpek, tahun, lokasi, jumlah, kondisi, harga, fotoBase64, currentActor())
    }

    fun deleteInventoryItem(item: InventoryItem) =
        runAction("Barang '${item.namaBarang}' berhasil dihapus.") {
            repository.deleteInventoryItem(item, currentActor())
        }

    fun addPurchase(
        item: InventoryItem,
        tanggal: String,
        jumlah: Long,
        hargaSatuan: Long,
        supplier: String,
        nomorNota: String,
        buktiFotoBase64: String,
        keterangan: String,
        onDone: () -> Unit
    ) = runAction("Pembelian dicatat & stok inventaris otomatis bertambah (+$jumlah).", onDone) {
        repository.addPurchase(item, tanggal, jumlah, hargaSatuan, supplier, nomorNota, buktiFotoBase64, keterangan, currentActor())
    }

    fun deletePurchase(id: String) =
        runAction("Catatan pembelian dihapus.") {
            repository.deletePurchase(id, currentActor())
        }

    fun addExpense(
        tanggal: String,
        jenis: ExpenseType,
        nominal: Long,
        penerima: String,
        buktiFotoBase64: String,
        keterangan: String,
        onDone: () -> Unit
    ) = runAction("Pengeluaran berhasil dicatat.", onDone) {
        repository.addExpense(tanggal, jenis, nominal, penerima, buktiFotoBase64, keterangan, currentActor())
    }

    fun deleteExpense(id: String) =
        runAction("Catatan pengeluaran dihapus.") {
            repository.deleteExpense(id, currentActor())
        }

    fun submitLoan(
        namaSiswa: String,
        nis: String,
        kelas: String,
        item: InventoryItem,
        jumlah: Long,
        tanggalPinjam: String,
        tanggalKembali: String,
        keperluan: String,
        guruPembimbing: String,
        onDone: () -> Unit
    ) = runAction("Pengajuan peminjaman terkirim. Menunggu persetujuan Sarpras.", onDone) {
        repository.createLoan(namaSiswa, nis, kelas, item, jumlah, tanggalPinjam, tanggalKembali, keperluan, guruPembimbing, currentActor())
    }

    fun approveLoan(loan: LoanRecord, kondisi: ItemCondition, catatan: String, onDone: () -> Unit) =
        runAction("Peminjaman disetujui & stok otomatis berkurang.", onDone) {
            repository.approveAndCheckoutLoan(loan, kondisi, catatan, currentActor())
        }

    fun returnLoan(loan: LoanRecord, kondisi: ItemCondition, catatan: String, onDone: () -> Unit) =
        runAction("Pengembalian dicatat & stok otomatis bertambah kembali.", onDone) {
            repository.returnLoan(loan, kondisi, catatan, currentActor())
        }

    fun rejectLoan(loan: LoanRecord, reason: String, onDone: () -> Unit) =
        runAction("Pengajuan peminjaman ditolak.", onDone) {
            repository.rejectLoan(loan, reason, currentActor())
        }

    fun deleteLoan(loan: LoanRecord) =
        runAction("Pengajuan peminjaman dibatalkan.") {
            repository.deleteLoan(loan)
        }

    fun addMaintenance(
        item: InventoryItem,
        tanggal: String,
        kondisiBaru: ItemCondition,
        biaya: Long,
        teknisi: String,
        tindakan: String,
        catatan: String,
        onDone: () -> Unit
    ) = runAction("Riwayat pemeliharaan disimpan & kondisi barang diperbarui.", onDone) {
        repository.addMaintenanceRecord(item, tanggal, kondisiBaru, biaya, teknisi, tindakan, catatan, currentActor())
    }

    fun buildBackupJson(): String = repository.buildJsonBackup(
        inventory = inventory.value,
        purchases = purchases.value,
        expenses = expenses.value,
        loans = loans.value,
        maintenance = maintenance.value,
        stockLogs = stockLogs.value,
        activityLogs = activityLogs.value
    )

    fun buildReport(
        type: ReportType,
        yearFilter: String,
        monthFilter: String,
        categoryFilter: String,
        locationFilter: String
    ): ReportTable {
        val invMap = inventory.value.associateBy { it.id }
        val dateMatch: (String) -> Boolean = { iso ->
            val yOk = yearFilter == "Semua" || iso.startsWith(yearFilter)
            val mOk = monthFilter == "Semua" || (iso.length >= 7 && iso.substring(5, 7) == monthFilter)
            yOk && mOk
        }
        val catOk: (String) -> Boolean = { c -> categoryFilter == "Semua" || c.equals(categoryFilter, true) }
        val locOk: (String) -> Boolean = { l -> locationFilter == "Semua" || l.equals(locationFilter, true) }

        val filterSummary = "Filter — Tahun: $yearFilter | Bulan: $monthFilter | Kategori: $categoryFilter | Lokasi: $locationFilter"

        return when (type) {
            ReportType.INVENTARIS -> {
                val filtered = inventory.value.filter {
                    (yearFilter == "Semua" || it.tahunPembelian.toString() == yearFilter) &&
                        catOk(it.kategori) && locOk(it.lokasi)
                }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Kode", "Nama Barang", "Kategori", "Lokasi", "Stok", "Tersedia", "Kondisi", "Harga"),
                    rows = filtered.map {
                        listOf(
                            it.kodeInventaris, it.namaBarang, it.kategori, it.lokasi,
                            it.jumlah.toString(), it.tersedia.toString(), it.conditionEnum.label,
                            formatRupiah(it.hargaPembelian)
                        )
                    },
                    footerSummary = "Total Jenis: ${filtered.size} | Total Unit: ${filtered.sumOf { it.jumlah }} | Nilai: ${formatRupiah(filtered.sumOf { it.jumlah * it.hargaPembelian })}"
                )
            }

            ReportType.BARANG_MASUK -> {
                val filtered = stockLogs.value.filter { log ->
                    log.perubahan > 0 &&
                        catOk(invMap[log.itemId]?.kategori.orEmpty()) &&
                        locOk(invMap[log.itemId]?.lokasi.orEmpty())
                }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Kode", "Nama Barang", "Tipe", "Masuk", "Stok Akhir", "Keterangan", "Petugas"),
                    rows = filtered.map {
                        listOf(
                            it.kodeInventaris, it.namaBarang, it.typeEnum.label,
                            "+${it.perubahan}", it.stokSesudah.toString(), it.keterangan, it.actorName
                        )
                    },
                    footerSummary = "Total Transaksi Masuk: ${filtered.size} | Total Unit Masuk: ${filtered.sumOf { it.perubahan }}"
                )
            }

            ReportType.PEMBELIAN -> {
                val filtered = purchases.value.filter {
                    dateMatch(it.tanggalPembelian) && catOk(it.kategori) && locOk(it.lokasi)
                }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Tanggal", "No. Nota", "Barang", "Qty", "Harga Satuan", "Total", "Supplier"),
                    rows = filtered.map {
                        listOf(
                            it.tanggalPembelian, it.nomorNota, it.namaBarang,
                            it.jumlah.toString(), formatRupiah(it.hargaSatuan),
                            formatRupiah(it.totalHarga), it.supplier
                        )
                    },
                    footerSummary = "Total Pembelian: ${formatRupiah(filtered.sumOf { it.totalHarga })} (${filtered.sumOf { it.jumlah }} unit)"
                )
            }

            ReportType.PENGELUARAN -> {
                val filtered = expenses.value.filter { dateMatch(it.tanggal) }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Tanggal", "Jenis", "Nominal", "Penerima", "Keterangan", "Dicatat Oleh"),
                    rows = filtered.map {
                        listOf(
                            it.tanggal, it.typeEnum.label, formatRupiah(it.nominal),
                            it.penerima, it.keterangan, it.createdByName
                        )
                    },
                    footerSummary = "Total Pengeluaran: ${formatRupiah(filtered.sumOf { it.nominal })} (${filtered.size} transaksi)"
                )
            }

            ReportType.PEMINJAMAN -> {
                val filtered = loans.value.filter {
                    dateMatch(it.tanggalPinjam) && catOk(it.kategori) &&
                        locOk(invMap[it.itemId]?.lokasi.orEmpty())
                }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Tgl Pinjam", "Siswa", "Kelas", "Barang", "Qty", "Tgl Kembali", "Status"),
                    rows = filtered.map {
                        listOf(
                            it.tanggalPinjam, it.namaSiswa, it.kelas, it.namaBarang,
                            it.jumlah.toString(), it.tanggalKembali, it.effectiveStatus.label
                        )
                    },
                    footerSummary = "Total Peminjaman: ${filtered.size} transaksi (${filtered.sumOf { it.jumlah }} unit)"
                )
            }

            ReportType.PENGEMBALIAN -> {
                val filtered = loans.value.filter {
                    it.statusEnum == LoanStatus.DIKEMBALIKAN &&
                        dateMatch(it.tanggalKembaliAktual.ifBlank { it.tanggalKembali }) &&
                        catOk(it.kategori)
                }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Tgl Kembali", "Siswa", "Kelas", "Barang", "Qty", "Kondisi", "Catatan"),
                    rows = filtered.map {
                        listOf(
                            it.tanggalKembaliAktual.ifBlank { it.tanggalKembali },
                            it.namaSiswa, it.kelas, it.namaBarang, it.jumlah.toString(),
                            ItemCondition.fromRaw(it.kondisiKembali).label,
                            it.catatanKembali.ifBlank { "-" }
                        )
                    },
                    footerSummary = "Total Pengembalian: ${filtered.size} transaksi"
                )
            }

            ReportType.BARANG_RUSAK -> {
                val filtered = inventory.value.filter {
                    it.conditionEnum.needsAttention && catOk(it.kategori) && locOk(it.lokasi)
                }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Kode", "Nama Barang", "Kategori", "Lokasi", "Jumlah", "Kondisi"),
                    rows = filtered.map {
                        listOf(it.kodeInventaris, it.namaBarang, it.kategori, it.lokasi, it.jumlah.toString(), it.conditionEnum.label)
                    },
                    footerSummary = "Total Barang Bermasalah: ${filtered.size} jenis (${filtered.sumOf { it.jumlah }} unit)"
                )
            }

            ReportType.PEMELIHARAAN -> {
                val filtered = maintenance.value.filter { m ->
                    dateMatch(m.tanggal) &&
                        catOk(invMap[m.itemId]?.kategori.orEmpty()) &&
                        locOk(invMap[m.itemId]?.lokasi.orEmpty())
                }
                ReportTable(
                    title = type.label,
                    filterSummary = filterSummary,
                    headers = listOf("Tanggal", "Kode", "Barang", "Dari", "Ke", "Biaya", "Teknisi"),
                    rows = filtered.map {
                        listOf(
                            it.tanggal, it.kodeInventaris, it.namaBarang,
                            it.prevCondition.label, it.newCondition.label,
                            formatRupiah(it.biaya), it.teknisi
                        )
                    },
                    footerSummary = "Total Biaya Pemeliharaan: ${formatRupiah(filtered.sumOf { it.biaya })} (${filtered.size} kegiatan)"
                )
            }
        }
    }

    private companion object {
        const val TAG = "SarprasVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
