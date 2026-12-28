package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class SarprasRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(firestoreError ?: error, op, path)
            }
            throw error
        }

    // --- USERS & RBAC ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.fullName.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "users", uid)

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val email = user.email?.trim().orEmpty().ifBlank { "${user.uid}@user.local" }
            val isBootstrappedAdmin = user.isEmailVerified && email.equals(ADMIN_EMAIL, ignoreCase = true)
            val initialRole = if (isBootstrappedAdmin) UserRole.ADMIN.name else UserRole.SISWA.name
            val displayName = user.displayName?.trim().orEmpty().ifBlank { email.substringBefore("@") }
            val payload = mutableMapOf<String, Any>(
                "userId" to user.uid,
                "fullName" to displayName.take(120),
                "email" to email.take(160),
                "role" to initialRole,
                "nis" to "",
                "kelas" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.photoUrl?.toString()?.take(500)?.takeIf { it.isNotBlank() }?.let {
                payload["photoUrl"] = it
            }
            docRef.set(payload).await()
            logActivity(
                actorId = user.uid,
                actorName = displayName.take(120),
                actorRole = initialRole,
                aksi = "MASUK_PERTAMA",
                modul = "AKUN",
                detail = "Registrasi profil pengguna baru ($initialRole)"
            )
            Result.success(
                UserProfile(
                    id = user.uid,
                    userId = user.uid,
                    fullName = displayName,
                    email = email,
                    role = initialRole,
                    photoUrl = user.photoUrl?.toString().orEmpty()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        fullName: String,
        nis: String,
        kelas: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        val path = "users/$uid"
        return try {
            require(fullName.trim().isNotEmpty()) { "Nama lengkap wajib diisi." }
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to fullName.trim().take(120),
                    "nis" to nis.trim().take(40),
                    "kelas" to kelas.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRole(targetUserId: String, newRole: UserRole, actor: UserProfile): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivity(
                actorId = actor.userId,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "UBAH_PERAN",
                modul = "PENGGUNA",
                detail = "Mengubah peran pengguna menjadi ${newRole.label}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- INVENTORY ---

    fun observeInventory(uid: String): Flow<List<InventoryItem>> =
        db.collection("inventory")
            .snapshots()
            .map { snap ->
                snap.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.namaBarang.lowercase() }
            }
            .logFirestoreErrors(OperationType.LIST, "inventory", uid)

    suspend fun addInventoryItem(
        kodeInventarisRaw: String,
        namaBarang: String,
        kategori: String,
        merekSpek: String,
        tahunPembelian: Long,
        lokasi: String,
        jumlah: Long,
        kondisi: ItemCondition,
        hargaPembelian: Long,
        fotoBase64: String,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val code = sanitizeInventoryCode(kodeInventarisRaw)
            require(code.length >= 2) { "Kode inventaris minimal 2 karakter." }
            require(namaBarang.trim().isNotEmpty()) { "Nama barang wajib diisi." }
            require(jumlah >= 0L) { "Jumlah barang tidak boleh negatif." }
            require(hargaPembelian >= 0L) { "Harga pembelian tidak boleh negatif." }

            val itemRef = db.collection("inventory").document()
            val codeRef = db.collection("inventory_codes").document(code)
            val logRef = db.collection("stock_logs").document()

            db.runTransaction { tx ->
                val codeSnap = tx.get(codeRef)
                if (codeSnap.exists()) {
                    throw IllegalArgumentException("Kode inventaris '$code' sudah terdaftar. Gunakan kode unik lain.")
                }
                val itemPayload = mutableMapOf<String, Any>(
                    "kodeInventaris" to code,
                    "namaBarang" to namaBarang.trim().take(140),
                    "kategori" to kategori.trim().take(60).ifBlank { "Lainnya" },
                    "merekSpek" to merekSpek.trim().take(200).ifBlank { "-" },
                    "tahunPembelian" to tahunPembelian.coerceIn(1990L, 2100L),
                    "lokasi" to lokasi.trim().take(100).ifBlank { "Gudang Sarpras" },
                    "jumlah" to jumlah,
                    "tersedia" to jumlah,
                    "kondisi" to kondisi.name,
                    "hargaPembelian" to hargaPembelian,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (fotoBase64.isNotBlank()) {
                    itemPayload["fotoBase64"] = fotoBase64.take(120000)
                }
                tx.set(itemRef, itemPayload)
                tx.set(
                    codeRef,
                    mapOf(
                        "itemId" to itemRef.id,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (jumlah > 0L) {
                    tx.set(
                        logRef,
                        mapOf(
                            "itemId" to itemRef.id,
                            "kodeInventaris" to code,
                            "namaBarang" to namaBarang.trim().take(140),
                            "tipe" to StockLogType.TAMBAH_AWAL.name,
                            "perubahan" to jumlah,
                            "stokSebelum" to 0L,
                            "stokSesudah" to jumlah,
                            "referensiId" to itemRef.id,
                            "keterangan" to "Input awal barang inventaris",
                            "actorId" to uid,
                            "actorName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "TAMBAH_BARANG",
                modul = "INVENTARIS",
                detail = "Menambahkan $namaBarang ($code) sebanyak $jumlah unit"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "inventory")
            Result.failure(e)
        }
    }

    suspend fun updateInventoryItem(
        existingItem: InventoryItem,
        kodeInventarisRaw: String,
        namaBarang: String,
        kategori: String,
        merekSpek: String,
        tahunPembelian: Long,
        lokasi: String,
        jumlah: Long,
        kondisi: ItemCondition,
        hargaPembelian: Long,
        fotoBase64: String,
        actor: UserProfile
    ): Result<Unit> {
        val path = "inventory/${existingItem.id}"
        return try {
            val uid = requireUserId()
            val newCode = sanitizeInventoryCode(kodeInventarisRaw)
            require(newCode.length >= 2) { "Kode inventaris minimal 2 karakter." }
            require(namaBarang.trim().isNotEmpty()) { "Nama barang wajib diisi." }
            val borrowed = existingItem.sedangDipinjam
            require(jumlah >= borrowed) {
                "Total stok tidak boleh kurang dari jumlah yang sedang dipinjam ($borrowed unit)."
            }
            val newTersedia = (jumlah - borrowed).coerceAtLeast(0L)
            val itemRef = db.collection("inventory").document(existingItem.id)
            val logRef = db.collection("stock_logs").document()

            db.runTransaction { tx ->
                if (newCode != existingItem.kodeInventaris) {
                    val newCodeRef = db.collection("inventory_codes").document(newCode)
                    if (tx.get(newCodeRef).exists()) {
                        throw IllegalArgumentException("Kode inventaris '$newCode' sudah dipakai barang lain.")
                    }
                    val oldCodeRef = db.collection("inventory_codes").document(existingItem.kodeInventaris)
                    tx.delete(oldCodeRef)
                    tx.set(
                        newCodeRef,
                        mapOf(
                            "itemId" to existingItem.id,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val updateMap = mutableMapOf<String, Any>(
                    "kodeInventaris" to newCode,
                    "namaBarang" to namaBarang.trim().take(140),
                    "kategori" to kategori.trim().take(60).ifBlank { "Lainnya" },
                    "merekSpek" to merekSpek.trim().take(200).ifBlank { "-" },
                    "tahunPembelian" to tahunPembelian.coerceIn(1990L, 2100L),
                    "lokasi" to lokasi.trim().take(100).ifBlank { "Gudang Sarpras" },
                    "jumlah" to jumlah,
                    "tersedia" to newTersedia,
                    "kondisi" to kondisi.name,
                    "hargaPembelian" to hargaPembelian.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (fotoBase64.isNotBlank()) {
                    updateMap["fotoBase64"] = fotoBase64.take(120000)
                }
                tx.update(itemRef, updateMap)

                val diff = jumlah - existingItem.jumlah
                if (diff != 0L) {
                    tx.set(
                        logRef,
                        mapOf(
                            "itemId" to existingItem.id,
                            "kodeInventaris" to newCode,
                            "namaBarang" to namaBarang.trim().take(140),
                            "tipe" to StockLogType.PENYESUAIAN.name,
                            "perubahan" to diff,
                            "stokSebelum" to existingItem.jumlah,
                            "stokSesudah" to jumlah,
                            "referensiId" to existingItem.id,
                            "keterangan" to "Penyesuaian data inventaris",
                            "actorId" to uid,
                            "actorName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "EDIT_BARANG",
                modul = "INVENTARIS",
                detail = "Memperbarui $namaBarang ($newCode)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(item: InventoryItem, actor: UserProfile): Result<Unit> {
        val path = "inventory/${item.id}"
        return try {
            val uid = requireUserId()
            require(item.sedangDipinjam == 0L) {
                "Barang masih sedang dipinjam (${item.sedangDipinjam} unit) dan tidak dapat dihapus."
            }
            db.runTransaction { tx ->
                tx.delete(db.collection("inventory").document(item.id))
                if (item.kodeInventaris.isNotBlank()) {
                    tx.delete(db.collection("inventory_codes").document(item.kodeInventaris))
                }
            }.await()
            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "HAPUS_BARANG",
                modul = "INVENTARIS",
                detail = "Menghapus ${item.namaBarang} (${item.kodeInventaris})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PURCHASES (AUTO INCREMENT STOCK) ---

    fun observePurchases(uid: String): Flow<List<PurchaseRecord>> =
        db.collection("purchases")
            .snapshots()
            .map { snap ->
                snap.toObjects(PurchaseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.tanggalPembelian }
            }
            .logFirestoreErrors(OperationType.LIST, "purchases", uid)

    suspend fun addPurchase(
        item: InventoryItem,
        tanggalPembelian: String,
        jumlah: Long,
        hargaSatuan: Long,
        supplier: String,
        nomorNota: String,
        buktiFotoBase64: String,
        keterangan: String,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(jumlah >= 1L) { "Jumlah pembelian minimal 1." }
            require(supplier.trim().isNotEmpty()) { "Nama toko/supplier wajib diisi." }
            require(nomorNota.trim().isNotEmpty()) { "Nomor nota wajib diisi." }
            val totalHarga = jumlah * hargaSatuan.coerceAtLeast(0L)

            val purchaseRef = db.collection("purchases").document()
            val itemRef = db.collection("inventory").document(item.id)
            val logRef = db.collection("stock_logs").document()

            db.runTransaction { tx ->
                val itemSnap = tx.get(itemRef)
                if (!itemSnap.exists()) throw IllegalStateException("Barang inventaris tidak ditemukan.")
                val currentJumlah = itemSnap.getLong("jumlah") ?: 0L
                val currentTersedia = itemSnap.getLong("tersedia") ?: 0L
                val newJumlah = currentJumlah + jumlah
                val newTersedia = currentTersedia + jumlah

                tx.update(
                    itemRef,
                    mapOf(
                        "jumlah" to newJumlah,
                        "tersedia" to newTersedia,
                        "hargaPembelian" to hargaSatuan.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val purchasePayload = mutableMapOf<String, Any>(
                    "itemId" to item.id,
                    "kodeInventaris" to item.kodeInventaris,
                    "namaBarang" to item.namaBarang,
                    "kategori" to item.kategori,
                    "lokasi" to item.lokasi,
                    "tanggalPembelian" to tanggalPembelian.take(10),
                    "jumlah" to jumlah,
                    "hargaSatuan" to hargaSatuan.coerceAtLeast(0L),
                    "totalHarga" to totalHarga,
                    "supplier" to supplier.trim().take(120),
                    "nomorNota" to nomorNota.trim().take(80),
                    "keterangan" to keterangan.trim().take(500),
                    "createdBy" to uid,
                    "createdByName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (buktiFotoBase64.isNotBlank()) {
                    purchasePayload["buktiFotoBase64"] = buktiFotoBase64.take(120000)
                }
                tx.set(purchaseRef, purchasePayload)

                tx.set(
                    logRef,
                    mapOf(
                        "itemId" to item.id,
                        "kodeInventaris" to item.kodeInventaris,
                        "namaBarang" to item.namaBarang,
                        "tipe" to StockLogType.PEMBELIAN.name,
                        "perubahan" to jumlah,
                        "stokSebelum" to currentJumlah,
                        "stokSesudah" to newJumlah,
                        "referensiId" to purchaseRef.id,
                        "keterangan" to "Pembelian $nomorNota dari $supplier".take(400),
                        "actorId" to uid,
                        "actorName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "TAMBAH_PEMBELIAN",
                modul = "PEMBELIAN",
                detail = "Membeli $jumlah unit ${item.namaBarang} (${formatRupiah(totalHarga)})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "purchases")
            Result.failure(e)
        }
    }

    suspend fun deletePurchase(purchaseId: String, actor: UserProfile): Result<Unit> =
        try {
            val uid = requireUserId()
            db.collection("purchases").document(purchaseId).delete().await()
            logActivity(uid, actor.fullName, actor.role, "HAPUS_PEMBELIAN", "PEMBELIAN", "Menghapus catatan pembelian $purchaseId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "purchases/$purchaseId")
            Result.failure(e)
        }

    // --- EXPENSES ---

    fun observeExpenses(uid: String): Flow<List<ExpenseRecord>> =
        db.collection("expenses")
            .snapshots()
            .map { snap ->
                snap.toObjects(ExpenseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.tanggal }
            }
            .logFirestoreErrors(OperationType.LIST, "expenses", uid)

    suspend fun addExpense(
        tanggal: String,
        jenis: ExpenseType,
        nominal: Long,
        penerima: String,
        buktiFotoBase64: String,
        keterangan: String,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(nominal >= 1L) { "Nominal pengeluaran harus lebih dari 0." }
            require(penerima.trim().isNotEmpty()) { "Penerima pembayaran wajib diisi." }
            require(keterangan.trim().isNotEmpty()) { "Keterangan pengeluaran wajib diisi." }
            val ref = db.collection("expenses").document()
            val payload = mutableMapOf<String, Any>(
                "tanggal" to tanggal.take(10),
                "jenis" to jenis.name,
                "nominal" to nominal,
                "penerima" to penerima.trim().take(120),
                "keterangan" to keterangan.trim().take(500),
                "createdBy" to uid,
                "createdByName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (buktiFotoBase64.isNotBlank()) {
                payload["buktiFotoBase64"] = buktiFotoBase64.take(120000)
            }
            ref.set(payload).await()
            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "TAMBAH_PENGELUARAN",
                modul = "PENGELUARAN",
                detail = "${jenis.label}: ${formatRupiah(nominal)} ke $penerima"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "expenses")
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String, actor: UserProfile): Result<Unit> =
        try {
            val uid = requireUserId()
            db.collection("expenses").document(expenseId).delete().await()
            logActivity(uid, actor.fullName, actor.role, "HAPUS_PENGELUARAN", "PENGELUARAN", "Menghapus pengeluaran $expenseId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "expenses/$expenseId")
            Result.failure(e)
        }

    // --- LOANS (PEMINJAMAN SISWA) ---

    fun observeLoans(uid: String, isStaff: Boolean): Flow<List<LoanRecord>> {
        val query = if (isStaff) {
            db.collection("loans")
        } else {
            db.collection("loans").whereEqualTo("userId", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(LoanRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "loans", uid)
    }

    suspend fun createLoan(
        namaSiswa: String,
        nis: String,
        kelas: String,
        item: InventoryItem,
        jumlah: Long,
        tanggalPinjam: String,
        tanggalKembali: String,
        keperluan: String,
        guruPembimbing: String,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(namaSiswa.trim().isNotEmpty()) { "Nama siswa wajib diisi." }
            require(nis.trim().isNotEmpty()) { "NIS wajib diisi." }
            require(kelas.trim().isNotEmpty()) { "Kelas wajib diisi." }
            require(keperluan.trim().isNotEmpty()) { "Keperluan peminjaman wajib diisi." }
            require(jumlah >= 1L) { "Jumlah pinjam minimal 1 unit." }
            require(jumlah <= item.tersedia) { "Stok tersedia saat ini hanya ${item.tersedia} unit." }

            val ref = db.collection("loans").document()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "namaSiswa" to namaSiswa.trim().take(120),
                "nis" to nis.trim().take(40),
                "kelas" to kelas.trim().take(40),
                "itemId" to item.id,
                "kodeInventaris" to item.kodeInventaris,
                "namaBarang" to item.namaBarang,
                "kategori" to item.kategori,
                "jumlah" to jumlah,
                "tanggalPinjam" to tanggalPinjam.take(10),
                "tanggalKembali" to tanggalKembali.take(10),
                "keperluan" to keperluan.trim().take(400),
                "status" to LoanStatus.MENUNGGU.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (guruPembimbing.trim().isNotEmpty()) {
                payload["guruPembimbing"] = guruPembimbing.trim().take(120)
            }
            ref.set(payload).await()
            logActivity(
                actorId = uid,
                actorName = actor.fullName.ifBlank { namaSiswa },
                actorRole = actor.role,
                aksi = "AJUKAN_PINJAM",
                modul = "PEMINJAMAN",
                detail = "$namaSiswa ($kelas) mengajukan $jumlah unit ${item.namaBarang}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "loans")
            Result.failure(e)
        }
    }

    suspend fun approveAndCheckoutLoan(
        loan: LoanRecord,
        kondisiPinjam: ItemCondition,
        catatanPinjam: String,
        actor: UserProfile
    ): Result<Unit> {
        val path = "loans/${loan.id}"
        return try {
            val uid = requireUserId()
            val loanRef = db.collection("loans").document(loan.id)
            val itemRef = db.collection("inventory").document(loan.itemId)
            val logRef = db.collection("stock_logs").document()

            db.runTransaction { tx ->
                val itemSnap = tx.get(itemRef)
                if (!itemSnap.exists()) throw IllegalStateException("Barang inventaris tidak ditemukan.")
                val tersedia = itemSnap.getLong("tersedia") ?: 0L
                if (tersedia < loan.jumlah) {
                    throw IllegalStateException("Stok tersedia tidak mencukupi (sisa $tersedia unit).")
                }
                val newTersedia = tersedia - loan.jumlah
                tx.update(
                    itemRef,
                    mapOf(
                        "tersedia" to newTersedia,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    loanRef,
                    mapOf(
                        "status" to LoanStatus.DIPINJAM.name,
                        "kondisiPinjam" to kondisiPinjam.name,
                        "catatanPinjam" to catatanPinjam.trim().take(400),
                        "approvedBy" to uid,
                        "approvedByName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    logRef,
                    mapOf(
                        "itemId" to loan.itemId,
                        "kodeInventaris" to loan.kodeInventaris,
                        "namaBarang" to loan.namaBarang,
                        "tipe" to StockLogType.PINJAM_KELUAR.name,
                        "perubahan" to -loan.jumlah,
                        "stokSebelum" to tersedia,
                        "stokSesudah" to newTersedia,
                        "referensiId" to loan.id,
                        "keterangan" to "Dipinjam oleh ${loan.namaSiswa} (${loan.kelas})".take(400),
                        "actorId" to uid,
                        "actorName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "SETUJUI_PINJAM",
                modul = "PEMINJAMAN",
                detail = "Menyetujui peminjaman ${loan.namaBarang} untuk ${loan.namaSiswa}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun returnLoan(
        loan: LoanRecord,
        kondisiKembali: ItemCondition,
        catatanKembali: String,
        actor: UserProfile
    ): Result<Unit> {
        val path = "loans/${loan.id}"
        return try {
            val uid = requireUserId()
            val loanRef = db.collection("loans").document(loan.id)
            val itemRef = db.collection("inventory").document(loan.itemId)
            val logRef = db.collection("stock_logs").document()

            db.runTransaction { tx ->
                val itemSnap = tx.get(itemRef)
                if (!itemSnap.exists()) throw IllegalStateException("Barang inventaris tidak ditemukan.")
                val jumlahTotal = itemSnap.getLong("jumlah") ?: 0L
                val tersedia = itemSnap.getLong("tersedia") ?: 0L
                val newTersedia = (tersedia + loan.jumlah).coerceAtMost(jumlahTotal)

                val itemUpdates = mutableMapOf<String, Any>(
                    "tersedia" to newTersedia,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (kondisiKembali.needsAttention) {
                    itemUpdates["kondisi"] = kondisiKembali.name
                }
                tx.update(itemRef, itemUpdates)

                tx.update(
                    loanRef,
                    mapOf(
                        "status" to LoanStatus.DIKEMBALIKAN.name,
                        "tanggalKembaliAktual" to todayIsoDate(),
                        "kondisiKembali" to kondisiKembali.name,
                        "catatanKembali" to catatanKembali.trim().take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    logRef,
                    mapOf(
                        "itemId" to loan.itemId,
                        "kodeInventaris" to loan.kodeInventaris,
                        "namaBarang" to loan.namaBarang,
                        "tipe" to StockLogType.PENGEMBALIAN.name,
                        "perubahan" to loan.jumlah,
                        "stokSebelum" to tersedia,
                        "stokSesudah" to newTersedia,
                        "referensiId" to loan.id,
                        "keterangan" to "Dikembalikan oleh ${loan.namaSiswa} (${kondisiKembali.label})".take(400),
                        "actorId" to uid,
                        "actorName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "KEMBALIKAN_BARANG",
                modul = "PEMINJAMAN",
                detail = "Menerima pengembalian ${loan.namaBarang} dari ${loan.namaSiswa} (${kondisiKembali.label})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectLoan(loan: LoanRecord, reason: String, actor: UserProfile): Result<Unit> =
        try {
            val uid = requireUserId()
            db.collection("loans").document(loan.id).update(
                mapOf(
                    "status" to LoanStatus.DITOLAK.name,
                    "catatanPinjam" to reason.trim().take(400),
                    "approvedBy" to uid,
                    "approvedByName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivity(uid, actor.fullName, actor.role, "TOLAK_PINJAM", "PEMINJAMAN", "Menolak pengajuan ${loan.namaBarang} oleh ${loan.namaSiswa}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "loans/${loan.id}")
            Result.failure(e)
        }

    suspend fun deleteLoan(loan: LoanRecord): Result<Unit> =
        try {
            requireUserId()
            db.collection("loans").document(loan.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "loans/${loan.id}")
            Result.failure(e)
        }

    // --- MAINTENANCE ---

    fun observeMaintenance(uid: String): Flow<List<MaintenanceRecord>> =
        db.collection("maintenance")
            .snapshots()
            .map { snap ->
                snap.toObjects(MaintenanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.tanggal }
            }
            .logFirestoreErrors(OperationType.LIST, "maintenance", uid)

    suspend fun addMaintenanceRecord(
        item: InventoryItem,
        tanggal: String,
        kondisiBaru: ItemCondition,
        biaya: Long,
        teknisi: String,
        tindakan: String,
        catatan: String,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(teknisi.trim().isNotEmpty()) { "Nama teknisi/penanggung jawab wajib diisi." }
            require(tindakan.trim().isNotEmpty()) { "Tindakan pemeliharaan wajib diisi." }

            val mRef = db.collection("maintenance").document()
            val itemRef = db.collection("inventory").document(item.id)

            db.runTransaction { tx ->
                val itemSnap = tx.get(itemRef)
                if (!itemSnap.exists()) throw IllegalStateException("Barang inventaris tidak ditemukan.")
                val prev = itemSnap.getString("kondisi") ?: ItemCondition.BAIK.name

                tx.update(
                    itemRef,
                    mapOf(
                        "kondisi" to kondisiBaru.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    mRef,
                    mapOf(
                        "itemId" to item.id,
                        "kodeInventaris" to item.kodeInventaris,
                        "namaBarang" to item.namaBarang,
                        "tanggal" to tanggal.take(10),
                        "kondisiSebelumnya" to prev,
                        "kondisiBaru" to kondisiBaru.name,
                        "biaya" to biaya.coerceAtLeast(0L),
                        "teknisi" to teknisi.trim().take(120),
                        "tindakan" to tindakan.trim().take(400),
                        "catatan" to catatan.trim().take(500),
                        "createdBy" to uid,
                        "createdByName" to actor.fullName.ifBlank { "Petugas" }.take(120),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            logActivity(
                actorId = uid,
                actorName = actor.fullName,
                actorRole = actor.role,
                aksi = "PEMELIHARAAN",
                modul = "PEMELIHARAAN",
                detail = "${item.namaBarang}: ${kondisiBaru.label} (${formatRupiah(biaya)})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "maintenance")
            Result.failure(e)
        }
    }

    // --- AUDIT LOGS ---

    fun observeStockLogs(uid: String): Flow<List<StockLog>> =
        db.collection("stock_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(StockLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "stock_logs", uid)

    fun observeActivityLogs(uid: String): Flow<List<ActivityLog>> =
        db.collection("activity_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "activity_logs", uid)

    private suspend fun logActivity(
        actorId: String,
        actorName: String,
        actorRole: String,
        aksi: String,
        modul: String,
        detail: String
    ) {
        try {
            db.collection("activity_logs").document().set(
                mapOf(
                    "actorId" to actorId,
                    "actorName" to actorName.ifBlank { "Pengguna" }.take(120),
                    "actorRole" to UserRole.fromRaw(actorRole).name,
                    "aksi" to aksi.take(80),
                    "modul" to modul.take(60),
                    "detail" to detail.take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activity_logs")
        }
    }

    // --- BACKUP SNAPSHOT ---

    fun buildJsonBackup(
        inventory: List<InventoryItem>,
        purchases: List<PurchaseRecord>,
        expenses: List<ExpenseRecord>,
        loans: List<LoanRecord>,
        maintenance: List<MaintenanceRecord>,
        stockLogs: List<StockLog>,
        activityLogs: List<ActivityLog>
    ): String {
        val root = JSONObject()
        root.put("app", "SIM SARPRAS - SMK BOGOR MUHIDDIN SCHOOL")
        root.put("exportedAt", todayIsoDate())
        root.put("inventory", JSONArray(inventory.map {
            JSONObject().apply {
                put("kodeInventaris", it.kodeInventaris)
                put("namaBarang", it.namaBarang)
                put("kategori", it.kategori)
                put("merekSpek", it.merekSpek)
                put("tahunPembelian", it.tahunPembelian)
                put("lokasi", it.lokasi)
                put("jumlah", it.jumlah)
                put("tersedia", it.tersedia)
                put("kondisi", it.kondisi)
                put("hargaPembelian", it.hargaPembelian)
            }
        }))
        root.put("purchases", JSONArray(purchases.map {
            JSONObject().apply {
                put("tanggalPembelian", it.tanggalPembelian)
                put("kodeInventaris", it.kodeInventaris)
                put("namaBarang", it.namaBarang)
                put("jumlah", it.jumlah)
                put("hargaSatuan", it.hargaSatuan)
                put("totalHarga", it.totalHarga)
                put("supplier", it.supplier)
                put("nomorNota", it.nomorNota)
                put("keterangan", it.keterangan)
            }
        }))
        root.put("expenses", JSONArray(expenses.map {
            JSONObject().apply {
                put("tanggal", it.tanggal)
                put("jenis", it.jenis)
                put("nominal", it.nominal)
                put("penerima", it.penerima)
                put("keterangan", it.keterangan)
            }
        }))
        root.put("loans", JSONArray(loans.map {
            JSONObject().apply {
                put("namaSiswa", it.namaSiswa)
                put("nis", it.nis)
                put("kelas", it.kelas)
                put("namaBarang", it.namaBarang)
                put("jumlah", it.jumlah)
                put("tanggalPinjam", it.tanggalPinjam)
                put("tanggalKembali", it.tanggalKembali)
                put("status", it.status)
                put("keperluan", it.keperluan)
            }
        }))
        root.put("maintenance", JSONArray(maintenance.map {
            JSONObject().apply {
                put("tanggal", it.tanggal)
                put("kodeInventaris", it.kodeInventaris)
                put("namaBarang", it.namaBarang)
                put("kondisiSebelumnya", it.kondisiSebelumnya)
                put("kondisiBaru", it.kondisiBaru)
                put("biaya", it.biaya)
                put("teknisi", it.teknisi)
                put("tindakan", it.tindakan)
            }
        }))
        root.put("stockLogs", JSONArray(stockLogs.map {
            JSONObject().apply {
                put("kodeInventaris", it.kodeInventaris)
                put("tipe", it.tipe)
                put("perubahan", it.perubahan)
                put("stokSesudah", it.stokSesudah)
                put("keterangan", it.keterangan)
            }
        }))
        root.put("activityLogs", JSONArray(activityLogs.map {
            JSONObject().apply {
                put("actorName", it.actorName)
                put("actorRole", it.actorRole)
                put("aksi", it.aksi)
                put("modul", it.modul)
                put("detail", it.detail)
            }
        }))
        return root.toString(2)
    }

    companion object {
        const val ADMIN_EMAIL = "sarprasbms@gmail.com"
    }
}
