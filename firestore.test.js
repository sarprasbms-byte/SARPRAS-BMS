const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_wakasek";
const PETUGAS_UID = "petugas_sarpras";
const SISWA_A_UID = "siswa_andi";
const SISWA_B_UID = "siswa_budi";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

async function seedUsersAndItem() {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      fullName: "Wakasek Sarpras",
      email: "sarprasbms@gmail.com",
      role: "ADMIN",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(PETUGAS_UID).set({
      userId: PETUGAS_UID,
      fullName: "Petugas Sarpras",
      email: "petugas@smkbms.sch.id",
      role: "PETUGAS",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(SISWA_A_UID).set({
      userId: SISWA_A_UID,
      fullName: "Andi Pratama",
      email: "andi@siswa.sch.id",
      role: "SISWA",
      nis: "24001",
      kelas: "XI RPL 1",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("inventory").doc("item_001").set({
      kodeInventaris: "BMS-LAB-001",
      namaBarang: "Proyektor Epson EB-X51",
      kategori: "Elektronik",
      merekSpek: "Epson 3800 Lumens XGA",
      tahunPembelian: 2025,
      lokasi: "Lab Komputer 1",
      jumlah: 5,
      tersedia: 4,
      kondisi: "BAIK",
      hargaPembelian: 6500000,
      createdBy: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    });
  });
}

test("Unauthenticated users are denied all access", async () => {
  await seedUsersAndItem();
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("inventory").get());
  await assertFails(db.collection("users").doc(ADMIN_UID).get());
  await assertFails(db.collection("loans").get());
});

test("Role escalation blocked on user profile create & update", async () => {
  const past = new Date(Date.now() - 2000);
  const attackerDb = testEnv.authenticatedContext("new_user", {
    email: "sarprasbms@gmail.com",
    email_verified: false, // Spoofed unverified email!
  }).firestore();

  await assertFails(
    attackerDb.collection("users").doc("new_user").set({
      userId: "new_user",
      fullName: "Spoofer",
      email: "sarprasbms@gmail.com",
      role: "ADMIN",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Legit student registration succeeds
  const siswaDb = testEnv.authenticatedContext(SISWA_A_UID, {
    email: "andi@siswa.sch.id",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    siswaDb.collection("users").doc(SISWA_A_UID).set({
      userId: SISWA_A_UID,
      fullName: "Andi Pratama",
      email: "andi@siswa.sch.id",
      role: "SISWA",
      nis: "24001",
      kelas: "XI RPL 1",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Student cannot promote themselves to ADMIN
  await assertFails(
    siswaDb.collection("users").doc(SISWA_A_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student can update their own kelas/nis
  await assertSucceeds(
    siswaDb.collection("users").doc(SISWA_A_UID).update({
      kelas: "XII RPL 1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Bootstrapped verified admin can create ADMIN profile and manage user roles", async () => {
  await seedUsersAndItem();
  const past = new Date(Date.now() - 2000);
  const verifiedAdminDb = testEnv.authenticatedContext("real_admin_uid", {
    email: "sarprasbms@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    verifiedAdminDb.collection("users").doc("real_admin_uid").set({
      userId: "real_admin_uid",
      fullName: "Wakasek Sarpras BMS",
      email: "sarprasbms@gmail.com",
      role: "ADMIN",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(SISWA_A_UID).update({
      role: "PETUGAS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Inventory RBAC: siswa can read, only staff can create/update/delete", async () => {
  await seedUsersAndItem();
  const now = new Date(Date.now() - 1000);
  const siswaDb = testEnv.authenticatedContext(SISWA_A_UID).firestore();
  const petugasDb = testEnv.authenticatedContext(PETUGAS_UID).firestore();

  await assertSucceeds(siswaDb.collection("inventory").get());
  await assertFails(
    siswaDb.collection("inventory").doc("item_002").set({
      kodeInventaris: "BMS-LAB-002",
      namaBarang: "Laptop",
      kategori: "Elektronik",
      merekSpek: "Core i5",
      tahunPembelian: 2025,
      lokasi: "Lab 1",
      jumlah: 1,
      tersedia: 1,
      kondisi: "BAIK",
      hargaPembelian: 8000000,
      createdBy: SISWA_A_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field `id` on create
  await assertFails(
    petugasDb.collection("inventory").doc("item_002").set({
      id: "item_002",
      kodeInventaris: "BMS-LAB-002",
      namaBarang: "Laptop",
      kategori: "Elektronik",
      merekSpek: "Core i5",
      tahunPembelian: 2025,
      lokasi: "Lab 1",
      jumlah: 2,
      tersedia: 2,
      kondisi: "BAIK",
      hargaPembelian: 8000000,
      createdBy: PETUGAS_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid petugas create succeeds
  await assertSucceeds(
    petugasDb.collection("inventory").doc("item_002").set({
      kodeInventaris: "BMS-LAB-002",
      namaBarang: "Laptop ASUS",
      kategori: "Elektronik",
      merekSpek: "Core i5 16GB",
      tahunPembelian: 2025,
      lokasi: "Lab 1",
      jumlah: 2,
      tersedia: 2,
      kondisi: "BAIK",
      hargaPembelian: 8000000,
      createdBy: PETUGAS_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject tersedia > jumlah
  await assertFails(
    petugasDb.collection("inventory").doc("item_002").update({
      tersedia: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Loans RBAC & query alignment: siswa submits MENUNGGU and reads only own loans", async () => {
  await seedUsersAndItem();
  const now = new Date(Date.now() - 1000);
  const siswaADb = testEnv.authenticatedContext(SISWA_A_UID).firestore();
  const siswaBDb = testEnv.authenticatedContext(SISWA_B_UID).firestore();
  const petugasDb = testEnv.authenticatedContext(PETUGAS_UID).firestore();

  const loanPayload = {
    userId: SISWA_A_UID,
    namaSiswa: "Andi Pratama",
    nis: "24001",
    kelas: "XI RPL 1",
    itemId: "item_001",
    kodeInventaris: "BMS-LAB-001",
    namaBarang: "Proyektor Epson EB-X51",
    kategori: "Elektronik",
    jumlah: 1,
    tanggalPinjam: "2026-12-28",
    tanggalKembali: "2026-12-30",
    keperluan: "Presentasi proyek PKK",
    guruPembimbing: "Bpk. Rahmat",
    status: "MENUNGGU",
    createdAt: now,
    updatedAt: now,
  };

  // Student cannot self-approve loan
  await assertFails(
    siswaADb.collection("loans").doc("loan_bad").set({
      ...loanPayload,
      status: "DISETUJUI",
    })
  );

  // Valid MENUNGGU loan creation succeeds
  await assertSucceeds(siswaADb.collection("loans").doc("loan_1").set(loanPayload));

  // Student filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    siswaADb.collection("loans").where("userId", "==", SISWA_A_UID).get()
  );
  await assertFails(siswaADb.collection("loans").get());
  await assertFails(siswaBDb.collection("loans").doc("loan_1").get());

  // Staff can list all loans and approve
  await assertSucceeds(petugasDb.collection("loans").get());
  await assertSucceeds(
    petugasDb.collection("loans").doc("loan_1").update({
      status: "DIPINJAM",
      kondisiPinjam: "BAIK",
      approvedBy: PETUGAS_UID,
      approvedByName: "Petugas Sarpras",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student cannot modify loan status
  await assertFails(
    siswaADb.collection("loans").doc("loan_1").update({
      status: "DIKEMBALIKAN",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Purchases, expenses, maintenance, and immutable stock/activity logs", async () => {
  await seedUsersAndItem();
  const now = new Date(Date.now() - 1000);
  const petugasDb = testEnv.authenticatedContext(PETUGAS_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const siswaDb = testEnv.authenticatedContext(SISWA_A_UID).firestore();

  await assertSucceeds(
    petugasDb.collection("purchases").doc("pur_1").set({
      itemId: "item_001",
      kodeInventaris: "BMS-LAB-001",
      namaBarang: "Proyektor Epson EB-X51",
      kategori: "Elektronik",
      lokasi: "Lab Komputer 1",
      tanggalPembelian: "2026-12-28",
      jumlah: 2,
      hargaSatuan: 6500000,
      totalHarga: 13000000,
      supplier: "CV Mandiri Elektronik Bogor",
      nomorNota: "NOTA-2026-001",
      keterangan: "Penambahan unit lab",
      createdBy: PETUGAS_UID,
      createdByName: "Petugas Sarpras",
      createdAt: now,
    })
  );

  // Student cannot read financial records
  await assertFails(siswaDb.collection("purchases").get());
  await assertFails(siswaDb.collection("expenses").get());

  // Stock log is immutable
  await assertSucceeds(
    petugasDb.collection("stock_logs").doc("log_1").set({
      itemId: "item_001",
      kodeInventaris: "BMS-LAB-001",
      namaBarang: "Proyektor Epson EB-X51",
      tipe: "PEMBELIAN",
      perubahan: 2,
      stokSebelum: 5,
      stokSesudah: 7,
      referensiId: "pur_1",
      keterangan: "Pembelian NOTA-2026-001",
      actorId: PETUGAS_UID,
      actorName: "Petugas Sarpras",
      createdAt: now,
    })
  );
  await assertFails(
    adminDb.collection("stock_logs").doc("log_1").update({ perubahan: 999 })
  );
  await assertFails(adminDb.collection("stock_logs").doc("log_1").delete());

  // Student can create activity log for own action, cannot read all logs
  await assertSucceeds(
    siswaDb.collection("activity_logs").doc("act_1").set({
      actorId: SISWA_A_UID,
      actorName: "Andi Pratama",
      actorRole: "SISWA",
      aksi: "AJUKAN_PINJAM",
      modul: "PEMINJAMAN",
      detail: "Mengajukan pinjam proyektor",
      createdAt: now,
    })
  );
  await assertFails(siswaDb.collection("activity_logs").get());
  await assertSucceeds(adminDb.collection("activity_logs").get());
});
