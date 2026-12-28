package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class UserRole(val label: String) {
    ADMIN("Admin / Wakasek Sarpras"),
    PETUGAS("Petugas Sarpras"),
    SISWA("Siswa");

    val isStaff: Boolean get() = this == ADMIN || this == PETUGAS
    val isAdmin: Boolean get() = this == ADMIN

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: SISWA
    }
}

enum class ItemCondition(val label: String) {
    BAIK("Baik"),
    RUSAK_RINGAN("Rusak Ringan"),
    RUSAK_BERAT("Rusak Berat"),
    DALAM_PERBAIKAN("Sedang Diperbaiki"),
    TIDAK_DAPAT_DIGUNAKAN("Tidak Dapat Digunakan");

    val needsAttention: Boolean get() = this != BAIK

    companion object {
        fun fromRaw(raw: String?): ItemCondition =
            entries.firstOrNull { it.name == raw } ?: BAIK
    }
}

enum class ExpenseType(val label: String) {
    PERAWATAN("Perawatan"),
    PERBAIKAN("Perbaikan"),
    OPERASIONAL("Operasional"),
    PERLENGKAPAN("Pembelian Perlengkapan"),
    PENGGANTIAN("Penggantian Barang"),
    LAINNYA("Biaya Lainnya");

    companion object {
        fun fromRaw(raw: String?): ExpenseType =
            entries.firstOrNull { it.name == raw } ?: LAINNYA
    }
}

enum class LoanStatus(val label: String) {
    MENUNGGU("Menunggu Persetujuan"),
    DISETUJUI("Disetujui"),
    DIPINJAM("Sedang Dipinjam"),
    DIKEMBALIKAN("Sudah Dikembalikan"),
    DITOLAK("Ditolak"),
    TERLAMBAT("Terlambat");

    companion object {
        fun fromRaw(raw: String?): LoanStatus =
            entries.firstOrNull { it.name == raw } ?: MENUNGGU
    }
}

enum class StockLogType(val label: String) {
    TAMBAH_AWAL("Stok Awal"),
    PEMBELIAN("Pembelian Masuk"),
    PINJAM_KELUAR("Dipinjam Keluar"),
    PENGEMBALIAN("Pengembalian"),
    PENYESUAIAN("Penyesuaian");

    companion object {
        fun fromRaw(raw: String?): StockLogType =
            entries.firstOrNull { it.name == raw } ?: PENYESUAIAN
    }
}

val DefaultCategories = listOf(
    "Elektronik",
    "Komputer & TI",
    "Furnitur",
    "Laboratorium",
    "Olahraga",
    "Alat Praktik",
    "ATK & Kantor",
    "Sarana Ruang",
    "Lainnya"
)

val DefaultLocations = listOf(
    "Lab Komputer 1",
    "Lab Komputer 2",
    "Ruang Server",
    "Gudang Sarpras",
    "Ruang Guru",
    "Ruang Kepala Sekolah",
    "Perpustakaan",
    "Bengkel Praktik",
    "Aula Sekolah",
    "Lapangan Olahraga"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = UserRole.SISWA.name,
    val nis: String = "",
    val kelas: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val kodeInventaris: String = "",
    val namaBarang: String = "",
    val kategori: String = "Lainnya",
    val merekSpek: String = "",
    val tahunPembelian: Long = 2026L,
    val lokasi: String = "",
    val jumlah: Long = 0L,
    val tersedia: Long = 0L,
    val kondisi: String = ItemCondition.BAIK.name,
    val hargaPembelian: Long = 0L,
    val fotoBase64: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val conditionEnum: ItemCondition get() = ItemCondition.fromRaw(kondisi)
    val sedangDipinjam: Long get() = (jumlah - tersedia).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class PurchaseRecord(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val kodeInventaris: String = "",
    val namaBarang: String = "",
    val kategori: String = "",
    val lokasi: String = "",
    val tanggalPembelian: String = "",
    val jumlah: Long = 0L,
    val hargaSatuan: Long = 0L,
    val totalHarga: Long = 0L,
    val supplier: String = "",
    val nomorNota: String = "",
    val buktiFotoBase64: String = "",
    val keterangan: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val tanggal: String = "",
    val jenis: String = ExpenseType.OPERASIONAL.name,
    val nominal: Long = 0L,
    val penerima: String = "",
    val buktiFotoBase64: String = "",
    val keterangan: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: ExpenseType get() = ExpenseType.fromRaw(jenis)
}

@Keep
@IgnoreExtraProperties
data class LoanRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val namaSiswa: String = "",
    val nis: String = "",
    val kelas: String = "",
    val itemId: String = "",
    val kodeInventaris: String = "",
    val namaBarang: String = "",
    val kategori: String = "",
    val jumlah: Long = 1L,
    val tanggalPinjam: String = "",
    val tanggalKembali: String = "",
    val tanggalKembaliAktual: String = "",
    val keperluan: String = "",
    val guruPembimbing: String = "",
    val status: String = LoanStatus.MENUNGGU.name,
    val catatanPinjam: String = "",
    val catatanKembali: String = "",
    val kondisiPinjam: String = "",
    val kondisiKembali: String = "",
    val approvedBy: String = "",
    val approvedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: LoanStatus get() = LoanStatus.fromRaw(status)
    val effectiveStatus: LoanStatus
        get() {
            val base = statusEnum
            if ((base == LoanStatus.DIPINJAM || base == LoanStatus.DISETUJUI) &&
                tanggalKembali.length == 10 &&
                tanggalKembali < todayIsoDate()
            ) {
                return LoanStatus.TERLAMBAT
            }
            return base
        }
}

@Keep
@IgnoreExtraProperties
data class MaintenanceRecord(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val kodeInventaris: String = "",
    val namaBarang: String = "",
    val tanggal: String = "",
    val kondisiSebelumnya: String = ItemCondition.BAIK.name,
    val kondisiBaru: String = ItemCondition.BAIK.name,
    val biaya: Long = 0L,
    val teknisi: String = "",
    val tindakan: String = "",
    val catatan: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val prevCondition: ItemCondition get() = ItemCondition.fromRaw(kondisiSebelumnya)
    val newCondition: ItemCondition get() = ItemCondition.fromRaw(kondisiBaru)
}

@Keep
@IgnoreExtraProperties
data class StockLog(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val kodeInventaris: String = "",
    val namaBarang: String = "",
    val tipe: String = StockLogType.PENYESUAIAN.name,
    val perubahan: Long = 0L,
    val stokSebelum: Long = 0L,
    val stokSesudah: Long = 0L,
    val referensiId: String = "",
    val keterangan: String = "",
    val actorId: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: StockLogType get() = StockLogType.fromRaw(tipe)
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = UserRole.SISWA.name,
    val aksi: String = "",
    val modul: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

private val rupiahLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()

fun formatRupiah(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(rupiahLocale)
    return "Rp ${nf.format(amount)}"
}

fun formatRupiahCompact(amount: Long): String = when {
    amount >= 1_000_000_000L -> String.format(rupiahLocale, "Rp %.1fM", amount / 1_000_000_000.0)
    amount >= 1_000_000L -> String.format(rupiahLocale, "Rp %.1fJt", amount / 1_000_000.0)
    amount >= 1_000L -> String.format(rupiahLocale, "Rp %.0fRb", amount / 1_000.0)
    else -> "Rp $amount"
}

fun todayIsoDate(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

fun formatTimestamp(ts: Timestamp?): String {
    val date = (ts ?: Timestamp.now()).toDate()
    return SimpleDateFormat("dd MMM yyyy, HH:mm", rupiahLocale).format(date)
}

fun formatIsoDateDisplay(iso: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = parser.parse(iso) ?: return iso
        SimpleDateFormat("dd MMM yyyy", rupiahLocale).format(parsed)
    } catch (_: Exception) {
        iso
    }
}

fun sanitizeInventoryCode(raw: String): String =
    raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9\\-_]"), "-")
