const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const ts = () => new Date(Date.now() - 2000);

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const OWNER_UID = "owner_uid_1";
const OWNER_EMAIL = "owner@santoya.test";
const STAFF_UID = "staff_uid_2";
const STAFF_EMAIL = "staff@santoya.test";
const OUTSIDER_UID = "outsider_uid_3";
const OUTSIDER_EMAIL = "outsider@santoya.test";
const DEPOT_ID = "depot_owner_uid_1";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules: fs.readFileSync("firestore.rules", "utf8"),
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function ownerDb() {
  return testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
}

function staffDb(verified = true) {
  return testEnv.authenticatedContext(STAFF_UID, { email: STAFF_EMAIL, email_verified: verified }).firestore();
}

function outsiderDb() {
  return testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
}

async function seedDepotWithStaff() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("depots").doc(DEPOT_ID).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      name: "Santoya RO",
      memberEmails: [STAFF_EMAIL],
      createdAt: ts(),
      updatedAt: ts(),
    });
    await db.collection("staff_links").doc(STAFF_EMAIL).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      staffEmail: STAFF_EMAIL,
      active: true,
      createdAt: ts(),
      updatedAt: ts(),
    });
  });
}

test("unauthenticated user cannot access depots, staff_links, or transactions", async () => {
  await seedDepotWithStaff();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("depots").doc(DEPOT_ID).get());
  await assertFails(unauthDb.collection("staff_links").doc(STAFF_EMAIL).get());
  await assertFails(unauthDb.collection("depots").doc(DEPOT_ID).collection("transaksi").get());
});

test("owner can read non-existent depot/staff_link on first login, create depot, register staff_link, and manage produk & pengeluaran", async () => {
  const db = ownerDb();
  // First-time login: documents do not exist yet (resource == null)
  await assertSucceeds(db.collection("staff_links").doc(OWNER_EMAIL).get());
  await assertSucceeds(db.collection("depots").doc(DEPOT_ID).get());
  await assertSucceeds(db.collection("depots").doc(DEPOT_ID).collection("produk").get());

  await assertSucceeds(
    db.collection("depots").doc(DEPOT_ID).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      name: "Santoya RO",
      memberEmails: [STAFF_EMAIL],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    db.collection("staff_links").doc(STAFF_EMAIL).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      staffEmail: STAFF_EMAIL,
      active: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    db.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_1").set({
      syncId: "prod_1",
      nama_produk: "Galon RO 19L",
      harga: 6000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertSucceeds(
    db.collection("depots").doc(DEPOT_ID).collection("pengeluaran").doc("exp_1").set({
      syncId: "exp_1",
      tanggal: 1700000000000,
      nama_item: "Filter Sedimen",
      kategori: "Perawatan",
      nominal: 50000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
});

test("verified active staff can read depot/staff_link and write transaksi/pelanggan, but CANNOT access pengeluaran or modify produk/kurir", async () => {
  await seedDepotWithStaff();
  const sDb = staffDb(true);

  await assertSucceeds(sDb.collection("staff_links").doc(STAFF_EMAIL).get());
  await assertSucceeds(sDb.collection("depots").doc(DEPOT_ID).get());
  await assertSucceeds(sDb.collection("depots").doc(DEPOT_ID).collection("produk").get());
  await assertSucceeds(sDb.collection("depots").doc(DEPOT_ID).collection("kurir").get());

  await assertSucceeds(
    sDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_1").set({
      syncId: "cust_1",
      nama: "Pak Andi",
      alamat: "Jl. Kenanga",
      no_hp: "08123456",
      sisa_kasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertSucceeds(
    sDb.collection("depots").doc(DEPOT_ID).collection("transaksi").doc("tx_1").set({
      syncId: "tx_1",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_1",
      jumlah: 2,
      harga_satuan: 6000,
      total_harga: 12000,
      total_komisi: 2000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("pengeluaran").get());
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("pengeluaran").doc("exp_staff").set({
      syncId: "exp_staff",
      tanggal: 1700000000000,
      nama_item: "Hack",
      kategori: "Operasional",
      nominal: 1000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_staff").set({
      syncId: "prod_staff",
      nama_produk: "Gratis",
      harga: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("kurir").doc("kur_staff").set({
      syncId: "kur_staff",
      nama: "Self",
      komisi_per_galon: 99999,
      email: STAFF_EMAIL,
      akses_aktif: true,
      skema_komisi: "TETAP",
      aturan_komisi: "",
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
});

test("unverified staff email is rejected (email spoofing protection)", async () => {
  await seedDepotWithStaff();
  const unverifiedStaffDb = staffDb(false);
  await assertFails(unverifiedStaffDb.collection("staff_links").doc(STAFF_EMAIL).get());
  await assertFails(unverifiedStaffDb.collection("depots").doc(DEPOT_ID).collection("transaksi").get());
});

test("outsider cannot read or write depot data, enumerate non-existent staff_links, or shadow-update fields", async () => {
  await seedDepotWithStaff();
  const oDb = outsiderDb();
  await assertFails(oDb.collection("depots").doc(DEPOT_ID).get());
  await assertFails(oDb.collection("staff_links").doc(STAFF_EMAIL).get());
  await assertFails(oDb.collection("staff_links").doc("nonexistent@santoya.test").get());
  await assertFails(oDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").get());

  const oDbOwner = ownerDb();
  await assertSucceeds(
    oDbOwner.collection("depots").doc(DEPOT_ID).collection("transaksi").doc("tx_v16").set({
      syncId: "tx_v16",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_1",
      jumlah: 2,
      harga_satuan: 6000,
      total_harga: 12000,
      total_komisi: 2000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      tanggalBayar: 1700000050000,
      deletedBy: null,
      _hardDeleted: false,
      updatedAt: 1700000050000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(
    oDbOwner.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_bad").set({
      syncId: "prod_bad",
      nama_produk: "Galon",
      harga: 6000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
      ghostField: "hack",
    })
  );
});

test("revoking staff removes access immediately and real owner can reclaim hijacked staff_link", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).update({
      memberEmails: [],
      updatedAt: ts(),
    })
  );
  const sDb = staffDb(true);
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("transaksi").get());

  // Simulate another account (outsider acting as fake owner) having created a staff_link for STAFF_EMAIL
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("staff_links").doc(STAFF_EMAIL).set({
      depotId: `depot_${OUTSIDER_UID}`,
      ownerUid: OUTSIDER_UID,
      ownerEmail: OUTSIDER_EMAIL,
      staffEmail: STAFF_EMAIL,
      active: true,
      createdAt: ts(),
      updatedAt: ts(),
    });
  });

  // Real owner adds STAFF_EMAIL back to their depot memberEmails and reclaims staff_links/STAFF_EMAIL
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).update({
      memberEmails: [STAFF_EMAIL],
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    oDb.collection("staff_links").doc(STAFF_EMAIL).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      staffEmail: STAFF_EMAIL,
      active: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
});

test("owner can CRUD perawatan_jadwal and perawatan_log while staff, outsider, and unauthenticated users are denied", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const sDb = staffDb(true);
  const outDb = outsiderDb();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const jadwalRef = oDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").doc("pw_tds");
  const logRef = oDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").doc("pwlog_1");

  // Owner can create, read, update, and list perawatan_jadwal & perawatan_log
  await assertSucceeds(
    jadwalRef.set({
      syncId: "pw_tds",
      nama: "Cek TDS",
      intervalHari: 7,
      terakhirSelesai: null,
      jadwalBerikutnya: 1700600000000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertSucceeds(jadwalRef.get());
  await assertSucceeds(oDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").get());

  await assertSucceeds(
    logRef.set({
      syncId: "pwlog_1",
      perawatanSyncId: "pw_tds",
      namaPerawatan: "Cek TDS",
      tanggalSelesai: 1700000000000,
      biaya: 50000,
      catatan: "Air jernih 14 ppm",
      pengeluaranSyncId: "exp_pw_1",
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertSucceeds(logRef.get());
  await assertSucceeds(oDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").get());

  // Schema validation rejects invalid intervalHari / negative biaya / unexpected field
  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").doc("pw_bad").set({
      syncId: "pw_bad",
      nama: "Invalid Interval",
      intervalHari: 0,
      terakhirSelesai: null,
      jadwalBerikutnya: 1700600000000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").doc("pwlog_bad").set({
      syncId: "pwlog_bad",
      perawatanSyncId: "pw_tds",
      namaPerawatan: "Cek TDS",
      tanggalSelesai: 1700000000000,
      biaya: -100,
      catatan: "",
      pengeluaranSyncId: null,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff cannot get, list, create, update, or delete perawatan_jadwal or perawatan_log
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").doc("pw_tds").get());
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").get());
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").doc("pw_staff").set({
      syncId: "pw_staff",
      nama: "Bypass",
      intervalHari: 7,
      terakhirSelesai: null,
      jadwalBerikutnya: 1700600000000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").doc("pw_tds").update({ nama: "Hacked", updatedAt: 1700000000001, serverUpdatedAt: ts() }));
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").doc("pw_tds").delete());

  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").doc("pwlog_1").get());
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").get());
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").doc("pwlog_staff").set({
      syncId: "pwlog_staff",
      perawatanSyncId: "pw_tds",
      namaPerawatan: "Cek TDS",
      tanggalSelesai: 1700000000000,
      biaya: 0,
      catatan: "Staff bypass",
      pengeluaranSyncId: null,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").doc("pwlog_1").delete());

  // Outsider & unauthenticated denied
  await assertFails(outDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").get());
  await assertFails(outDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").get());
  await assertFails(unauthDb.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").get());
  await assertFails(unauthDb.collection("depots").doc(DEPOT_ID).collection("perawatan_log").get());

  // Owner can delete own perawatan docs
  await assertSucceeds(logRef.delete());
  await assertSucceeds(jadwalRef.delete());
});

test("transaksi enforces isValidTransaksiMath on total_harga, uangMuka, sisaKasbon, komisi, jumlah, and harga_satuan", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const txCol = oDb.collection("depots").doc(DEPOT_ID).collection("transaksi");

  const validBase = (id, overrides = {}) => ({
    syncId: id,
    tanggal: 1700000000000,
    pelangganSyncId: "cust_1",
    jumlah: 3,
    harga_satuan: 6000,
    total_harga: 18000,
    total_komisi: 3000,
    metode_bayar: "Cash",
    status: "Lunas",
    uangMuka: 0,
    sisaKasbon: 0,
    updatedAt: 1700000000000,
    isDeleted: false,
    serverUpdatedAt: ts(),
    ...overrides,
  });

  // Valid Lunas, Kasbon penuh, Bayar Sebagian, and soft-deleted Dihapus
  await assertSucceeds(txCol.doc("tx_math_lunas").set(validBase("tx_math_lunas")));
  await assertSucceeds(
    txCol.doc("tx_math_kasbon").set(
      validBase("tx_math_kasbon", {
        metode_bayar: "-",
        status: "Kasbon",
        uangMuka: 0,
        sisaKasbon: 18000,
      })
    )
  );
  await assertSucceeds(
    txCol.doc("tx_math_dp").set(
      validBase("tx_math_dp", {
        metode_bayar: "Bayar Sebagian",
        status: "Kasbon",
        uangMuka: 5000,
        sisaKasbon: 13000,
      })
    )
  );
  await assertSucceeds(
    txCol.doc("tx_math_dihapus").set(
      validBase("tx_math_dihapus", {
        status: "Dihapus",
        isDeleted: true,
        total_komisi: 0,
      })
    )
  );

  // Manipulated total_harga (jumlah * harga_satuan mismatch)
  await assertFails(
    txCol.doc("tx_bad_total").set(
      validBase("tx_bad_total", {
        total_harga: 1000,
      })
    )
  );

  // uangMuka exceeds total_harga
  await assertFails(
    txCol.doc("tx_bad_dp").set(
      validBase("tx_bad_dp", {
        status: "Kasbon",
        uangMuka: 20000,
        sisaKasbon: 0,
      })
    )
  );

  // Kasbon sisaKasbon does not match total_harga - uangMuka
  await assertFails(
    txCol.doc("tx_bad_kasbon_sisa").set(
      validBase("tx_bad_kasbon_sisa", {
        status: "Kasbon",
        metode_bayar: "Bayar Sebagian",
        uangMuka: 5000,
        sisaKasbon: 1000,
      })
    )
  );

  // Lunas with non-zero sisaKasbon
  await assertFails(
    txCol.doc("tx_bad_lunas_sisa").set(
      validBase("tx_bad_lunas_sisa", {
        status: "Lunas",
        sisaKasbon: 5000,
      })
    )
  );

  // Negative komisi, invalid jumlah, negative harga_satuan
  await assertFails(txCol.doc("tx_bad_komisi").set(validBase("tx_bad_komisi", { total_komisi: -100 })));
  await assertFails(txCol.doc("tx_bad_jumlah").set(validBase("tx_bad_jumlah", { jumlah: 0, total_harga: 0 })));
  await assertFails(txCol.doc("tx_bad_harga").set(validBase("tx_bad_harga", { harga_satuan: -1000, total_harga: -3000 })));
});

test("kasbon_logs enforces isValidKasbonLogMath on jumlah_bayar and sisa_kasbon balances", async () => {
  await seedDepotWithStaff();
  const sDb = staffDb(true);
  const logsCol = sDb.collection("depots").doc(DEPOT_ID).collection("kasbon_logs");

  const validLog = (id, overrides = {}) => ({
    syncId: id,
    pelangganSyncId: "cust_1",
    tanggal: 1700000000000,
    jumlah_bayar: 10000,
    sisa_kasbon_sebelum: 18000,
    sisa_kasbon_sesudah: 8000,
    metode_bayar: "Cash",
    catatan: "Cicilan kasbon",
    updatedAt: 1700000000000,
    isDeleted: false,
    serverUpdatedAt: ts(),
    ...overrides,
  });

  await assertSucceeds(logsCol.doc("log_valid").set(validLog("log_valid")));

  // Negative jumlah_bayar
  await assertFails(
    logsCol.doc("log_neg_bayar").set(
      validLog("log_neg_bayar", {
        jumlah_bayar: -5000,
        sisa_kasbon_sebelum: 10000,
        sisa_kasbon_sesudah: 15000,
      })
    )
  );

  // Negative sisa_kasbon_sebelum
  await assertFails(
    logsCol.doc("log_neg_sebelum").set(
      validLog("log_neg_sebelum", {
        jumlah_bayar: 0,
        sisa_kasbon_sebelum: -1000,
        sisa_kasbon_sesudah: -1000,
      })
    )
  );

  // Mismatched sisa_kasbon_sesudah != sisa_kasbon_sebelum - jumlah_bayar
  await assertFails(
    logsCol.doc("log_mismatch_sesudah").set(
      validLog("log_mismatch_sesudah", {
        jumlah_bayar: 10000,
        sisa_kasbon_sebelum: 18000,
        sisa_kasbon_sesudah: 0,
      })
    )
  );

  // Negative sisa_kasbon_sesudah (jumlah_bayar > sisa_kasbon_sebelum)
  await assertFails(
    logsCol.doc("log_neg_sesudah").set(
      validLog("log_neg_sesudah", {
        jumlah_bayar: 20000,
        sisa_kasbon_sebelum: 18000,
        sisa_kasbon_sesudah: -2000,
      })
    )
  );
});

test("users/{uid} allows owner self-registration & merge updates while locking registeredAt and subscriptionTier", async () => {
  const oDb = ownerDb();
  const sDb = staffDb(true);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const createdAt = new Date(Date.now() - 10000);

  const validInitialUser = {
    uid: OWNER_UID,
    email: OWNER_EMAIL,
    googleDisplayName: "Budi Santoso",
    ownerName: "Budi Santoso",
    depotName: "",
    phoneNumber: "",
    address: "",
    receiptFooter: "",
    role: "OWNER",
    subscriptionTier: "FREE",
    registeredAt: createdAt,
    lastActiveAt: createdAt,
    appVersion: "1.3",
  };

  // Unauthenticated or cross-user read/write must fail
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).set(validInitialUser));
  await assertFails(sDb.collection("users").doc(OWNER_UID).set(validInitialUser));
  await assertFails(oDb.collection("users").get());

  // Initial create with PRO tier from client must fail
  await assertFails(
    oDb.collection("users").doc(OWNER_UID).set({
      ...validInitialUser,
      subscriptionTier: "PRO",
    })
  );

  // Valid initial create succeeds
  await assertSucceeds(oDb.collection("users").doc(OWNER_UID).set(validInitialUser));
  await assertSucceeds(oDb.collection("users").doc(OWNER_UID).get());

  // Cross-user read fails
  await assertFails(sDb.collection("users").doc(OWNER_UID).get());

  // Valid profile merge update without modifying registeredAt or subscriptionTier succeeds
  await assertSucceeds(
    oDb.collection("users").doc(OWNER_UID).set(
      {
        depotName: "Berkah RO",
        phoneNumber: "081234567890",
        address: "Jl. Merdeka No. 12, Malang",
        receiptFooter: "Terima kasih sudah berlangganan",
        lastActiveAt: ts(),
        appVersion: "1.3",
      },
      { merge: true }
    )
  );

  // Tampering with subscriptionTier or registeredAt on update must fail
  await assertFails(
    oDb.collection("users").doc(OWNER_UID).set(
      {
        subscriptionTier: "PRO",
        lastActiveAt: ts(),
      },
      { merge: true }
    )
  );
  await assertFails(
    oDb.collection("users").doc(OWNER_UID).set(
      {
        registeredAt: ts(),
        lastActiveAt: ts(),
      },
      { merge: true }
    )
  );
});

test("depots/{depotId} allows owner to sync optional profile fields and verified staff to read them", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const sDb = staffDb(true);

  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).set(
      {
        name: "Berkah RO",
        depotName: "Berkah RO",
        ownerName: "Budi Santoso",
        phoneNumber: "081234567890",
        address: "Jl. Merdeka No. 12, Malang",
        receiptFooter: "Segar setiap hari",
        subscriptionTier: "FREE",
        updatedAt: ts(),
      },
      { merge: true }
    )
  );

  await assertSucceeds(sDb.collection("depots").doc(DEPOT_ID).get());

  // Staff cannot overwrite depot profile metadata
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).set(
      {
        depotName: "Dibajak Staff",
        updatedAt: ts(),
      },
      { merge: true }
    )
  );
});

test("malicious other owner cannot hijack an active staff_link belonging to an active depot, but can link after revocation", async () => {
  await seedDepotWithStaff();
  const outDb = outsiderDb();
  const outsiderDepotId = `depot_${OUTSIDER_UID}`;

  // Outsider creates their own valid depot and adds STAFF_EMAIL to memberEmails
  await assertSucceeds(
    outDb.collection("depots").doc(outsiderDepotId).set({
      depotId: outsiderDepotId,
      ownerUid: OUTSIDER_UID,
      ownerEmail: OUTSIDER_EMAIL,
      name: "Depot Lain",
      memberEmails: [STAFF_EMAIL],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Attempt to hijack active staff_link while STAFF_EMAIL is still active in DEPOT_ID MUST FAIL
  await assertFails(
    outDb.collection("staff_links").doc(STAFF_EMAIL).set({
      depotId: outsiderDepotId,
      ownerUid: OUTSIDER_UID,
      ownerEmail: OUTSIDER_EMAIL,
      staffEmail: STAFF_EMAIL,
      active: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Once real owner revokes STAFF_EMAIL from DEPOT_ID, another legitimate depot can claim the email
  await assertSucceeds(
    ownerDb().collection("depots").doc(DEPOT_ID).update({
      memberEmails: [],
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    outDb.collection("staff_links").doc(STAFF_EMAIL).set({
      depotId: outsiderDepotId,
      ownerUid: OUTSIDER_UID,
      ownerEmail: OUTSIDER_EMAIL,
      staffEmail: STAFF_EMAIL,
      active: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
});

test("removed tangki_refill collection is denied and staff cannot update depot tank stock", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const sDb = staffDb(true);
  const outDb = outsiderDb();

  // Staff can no longer update currentTankStockLiters or any field on depots/{depotId}
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).update({
      currentTankStockLiters: 4981,
      updatedAt: ts(),
    })
  );

  // Legacy depot documents containing old toren/type fields remain merge-updatable by owner
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("depots").doc(DEPOT_ID).set(
      {
        depotType: "RO",
        tankCapacityLiters: 5000,
        currentTankStockLiters: 5000,
      },
      { merge: true }
    );
  });
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).set(
      {
        name: "Santoya RO Utama",
        depotName: "Santoya RO Utama",
        updatedAt: ts(),
      },
      { merge: true }
    )
  );

  // Removed tangki_refill subcollection must be completely denied for owner, staff, and outsider
  const tangkiPayload = {
    syncId: "tank_1",
    tanggal: 1700000000000,
    volumeLiter: 5000,
    totalHarga: 250000,
    namaPemasok: "Sumber",
    catatan: "",
    updatedAt: 1700000000000,
    isDeleted: false,
    serverUpdatedAt: ts(),
  };
  await assertFails(oDb.collection("depots").doc(DEPOT_ID).collection("tangki_refill").doc("tank_1").set(tangkiPayload));
  await assertFails(oDb.collection("depots").doc(DEPOT_ID).collection("tangki_refill").get());
  await assertFails(sDb.collection("depots").doc(DEPOT_ID).collection("tangki_refill").get());
  await assertFails(outDb.collection("depots").doc(DEPOT_ID).collection("tangki_refill").get());
});

test("produk and pengeluaran reject legacy consumable fields and removed consumable collections are denied", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const sDb = staffDb(true);

  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_std").set({
      syncId: "prod_std",
      nama_produk: "Galon RO 19L",
      harga: 6000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_legacy").set({
      syncId: "prod_legacy",
      nama_produk: "Galon RO Legacy",
      harga: 6000,
      tutup_per_unit: 1,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).collection("pengeluaran").doc("exp_std").set({
      syncId: "exp_std",
      tanggal: 1700000000000,
      nama_item: "Beli Segel Galon",
      kategori: "Tisu & Segel Galon",
      nominal: 25000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).collection("pengeluaran").doc("exp_legacy").set({
      syncId: "exp_legacy",
      tanggal: 1700000000000,
      nama_item: "Beli Tutup Galon",
      kategori: "Tutup & Tisu Galon",
      nominal: 50000,
      consumable_tipe: "TUTUP",
      consumable_qty: 250,
      consumable_harga_satuan: 200,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).collection("depot_config").doc("default_depot_config").get()
  );
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("consumable_stock").doc("stock_2026-11_TUTUP").get()
  );
  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).collection("consumable_audit_log").doc("audit_1").get()
  );
});

test("kasbon_logs accepts bounded transaksiSyncIds string and owner can deactivate staff_links", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const sDb = staffDb(true);
  const logsCol = sDb.collection("depots").doc(DEPOT_ID).collection("kasbon_logs");

  await assertSucceeds(
    logsCol.doc("log_with_sync_ids").set({
      syncId: "log_with_sync_ids",
      pelangganSyncId: "cust_1",
      tanggal: 1700000000000,
      jumlah_bayar: 10000,
      sisa_kasbon_sebelum: 18000,
      sisa_kasbon_sesudah: 8000,
      metode_bayar: "Cash",
      catatan: "Pelunasan Kasbon (Cash) • Nota #1",
      transaksiSyncIds: "tx_sync_1:10000",
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(
    logsCol.doc("log_oversized_sync_ids").set({
      syncId: "log_oversized_sync_ids",
      pelangganSyncId: "cust_1",
      tanggal: 1700000000000,
      jumlah_bayar: 10000,
      sisa_kasbon_sebelum: 18000,
      sisa_kasbon_sesudah: 8000,
      metode_bayar: "Cash",
      catatan: "Pelunasan",
      transaksiSyncIds: "x".repeat(1001),
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertSucceeds(
    oDb.collection("staff_links").doc(STAFF_EMAIL).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      staffEmail: STAFF_EMAIL,
      active: false,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
});

test("depots/{depotId} locks subscriptionTier from client escalation while users/{uid} allows self-delete only", async () => {
  const oDb = ownerDb();
  const sDb = staffDb(true);
  const createdAt = new Date(Date.now() - 10000);

  // Creating depot with PRO tier from client must fail
  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      name: "Santoya RO",
      subscriptionTier: "PRO",
      memberEmails: [STAFF_EMAIL],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Creating depot with FREE tier succeeds
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).set({
      depotId: DEPOT_ID,
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      name: "Santoya RO",
      subscriptionTier: "FREE",
      memberEmails: [STAFF_EMAIL],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Updating depot subscriptionTier to PRO from client must fail
  await assertFails(
    oDb.collection("depots").doc(DEPOT_ID).set(
      {
        subscriptionTier: "PRO",
        updatedAt: ts(),
      },
      { merge: true }
    )
  );

  // Create user profile, verify other user cannot delete it, then verify self-delete succeeds
  await assertSucceeds(
    oDb.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      email: OWNER_EMAIL,
      googleDisplayName: "Budi Santoso",
      ownerName: "Budi Santoso",
      depotName: "Santoya RO",
      phoneNumber: "08123",
      address: "Malang",
      receiptFooter: "",
      role: "OWNER",
      subscriptionTier: "FREE",
      registeredAt: createdAt,
      lastActiveAt: createdAt,
      appVersion: "1.4",
    })
  );

  await assertFails(sDb.collection("users").doc(OWNER_UID).delete());
  await assertSucceeds(oDb.collection("users").doc(OWNER_UID).delete());
});

test("staff cannot modify harga_khusus or kurirSyncId on existing pelanggan, inflate total_komisi above total_harga, or reassign pelangganSyncId on transaksi/kasbon_logs", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const sDb = staffDb(true);

  const custRefOwner = oDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_protected");
  const custRefStaff = sDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_protected");

  await assertSucceeds(
    custRefOwner.set({
      syncId: "cust_protected",
      nama: "Pak Hendra",
      alamat: "Jl. Melati",
      no_hp: "08111",
      sisa_kasbon: 12000,
      harga_khusus: 5500,
      kurirSyncId: "kurir_1",
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff CAN update sisa_kasbon (legitimate offline-first kasbon sync) while preserving harga_khusus & kurirSyncId
  await assertSucceeds(
    custRefStaff.set({
      syncId: "cust_protected",
      nama: "Pak Hendra",
      alamat: "Jl. Melati",
      no_hp: "08111",
      sisa_kasbon: 6000,
      harga_khusus: 5500,
      kurirSyncId: "kurir_1",
      updatedAt: 1700000001000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff CANNOT tamper with harga_khusus or kurirSyncId on update
  await assertFails(
    custRefStaff.set({
      syncId: "cust_protected",
      nama: "Pak Hendra",
      alamat: "Jl. Melati",
      no_hp: "08111",
      sisa_kasbon: 6000,
      harga_khusus: 1000,
      kurirSyncId: "kurir_1",
      updatedAt: 1700000002000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertFails(
    custRefStaff.set({
      syncId: "cust_protected",
      nama: "Pak Hendra",
      alamat: "Jl. Melati",
      no_hp: "08111",
      sisa_kasbon: 6000,
      harga_khusus: 5500,
      kurirSyncId: "kurir_hijack",
      updatedAt: 1700000002000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Inflated total_komisi > total_harga must fail
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("transaksi").doc("tx_inflated_komisi").set({
      syncId: "tx_inflated_komisi",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_protected",
      jumlah: 2,
      harga_satuan: 6000,
      total_harga: 12000,
      total_komisi: 50000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff creates valid transaction matching cust_protected.harga_khusus (5500), then tries to reassign pelangganSyncId on update -> must fail
  const txRefStaff = sDb.collection("depots").doc(DEPOT_ID).collection("transaksi").doc("tx_lock_cust");
  await assertSucceeds(
    txRefStaff.set({
      syncId: "tx_lock_cust",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_protected",
      jumlah: 2,
      harga_satuan: 5500,
      total_harga: 11000,
      total_komisi: 2000,
      metode_bayar: "-",
      status: "Kasbon",
      uangMuka: 0,
      sisaKasbon: 11000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(
    txRefStaff.set({
      syncId: "tx_lock_cust",
      tanggal: 1700000000000,
      pelangganSyncId: "other_customer",
      jumlah: 2,
      harga_satuan: 5500,
      total_harga: 11000,
      total_komisi: 2000,
      metode_bayar: "-",
      status: "Kasbon",
      uangMuka: 0,
      sisaKasbon: 11000,
      updatedAt: 1700000005000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // T-1: Staff cannot modify harga_satuan, jumlah, or total_komisi on an existing transaction
  await assertFails(
    txRefStaff.set({
      syncId: "tx_lock_cust",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_protected",
      jumlah: 2,
      harga_satuan: 1000,
      total_harga: 2000,
      total_komisi: 2000,
      metode_bayar: "-",
      status: "Kasbon",
      uangMuka: 0,
      sisaKasbon: 2000,
      updatedAt: 1700000006000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(
    txRefStaff.set({
      syncId: "tx_lock_cust",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_protected",
      jumlah: 1,
      harga_satuan: 5500,
      total_harga: 5500,
      total_komisi: 2000,
      metode_bayar: "-",
      status: "Kasbon",
      uangMuka: 0,
      sisaKasbon: 5500,
      updatedAt: 1700000007000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // T-1: Staff CAN mark the transaction as paid without changing harga_satuan / jumlah / total_harga
  await assertSucceeds(
    txRefStaff.set({
      syncId: "tx_lock_cust",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_protected",
      jumlah: 2,
      harga_satuan: 5500,
      total_harga: 11000,
      total_komisi: 2000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000008000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // T-1: Staff cannot create a new customer with custom harga_khusus or non-zero initial sisa_kasbon
  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_staff_custom_price").set({
      syncId: "cust_staff_custom_price",
      nama: "Cust Diskon Ilegal",
      alamat: "Jl. Test",
      no_hp: "081999",
      sisa_kasbon: 0,
      harga_khusus: 1000,
      updatedAt: 1700000009000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(
    sDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_staff_initial_kasbon").set({
      syncId: "cust_staff_initial_kasbon",
      nama: "Cust Kasbon Awal",
      alamat: "Jl. Test",
      no_hp: "081888",
      sisa_kasbon: 50000,
      harga_khusus: null,
      updatedAt: 1700000009000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // T-1: Staff CAN create a new customer with harga_khusus: null and sisa_kasbon: 0
  await assertSucceeds(
    sDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_staff_valid").set({
      syncId: "cust_staff_valid",
      nama: "Cust Valid Staff",
      alamat: "Jl. Valid",
      no_hp: "081777",
      sisa_kasbon: 0,
      harga_khusus: null,
      updatedAt: 1700000010000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // T-1: Staff cannot alter jumlah_bayar on an existing kasbon_log
  const klRef = sDb.collection("depots").doc(DEPOT_ID).collection("kasbon_logs").doc("kl_immutable");
  await assertSucceeds(
    klRef.set({
      syncId: "kl_immutable",
      pelangganSyncId: "cust_protected",
      tanggal: 1700000010000,
      jumlah_bayar: 10000,
      sisa_kasbon_sebelum: 50000,
      sisa_kasbon_sesudah: 40000,
      metode_bayar: "Cash",
      catatan: "Cicilan 1",
      updatedAt: 1700000010000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  await assertFails(
    klRef.set({
      syncId: "kl_immutable",
      pelangganSyncId: "cust_protected",
      tanggal: 1700000010000,
      jumlah_bayar: 50000,
      sisa_kasbon_sebelum: 50000,
      sisa_kasbon_sesudah: 0,
      metode_bayar: "Cash",
      catatan: "Dimanipulasi",
      updatedAt: 1700000011000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // N-1: Staff can delete their own staff_links document during account deletion
  await assertSucceeds(
    sDb.collection("staff_links").doc(STAFF_EMAIL).delete()
  );
});

test("depot creation enforces canonical depot_<uid> id and staff transaksi create enforces authoritative price and TETAP commission cap", async () => {
  const oDb = ownerDb();

  // Creating a depot with arbitrary non-canonical depotId must fail
  await assertFails(
    oDb.collection("depots").doc("depot_arbitrary_spam_123").set({
      depotId: "depot_arbitrary_spam_123",
      ownerUid: OWNER_UID,
      ownerEmail: OWNER_EMAIL,
      name: "Spam Depot",
      memberEmails: [],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await seedDepotWithStaff();
  const sDb = staffDb(true);

  // Seed authoritative produk, kurir (TETAP Rp 1.000/galon), and pelanggan (custom price & standard price)
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_ro_19l").set({
      syncId: "prod_ro_19l",
      nama_produk: "Galon RO 19L",
      harga: 6000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).collection("kurir").doc("kur_tetap").set({
      syncId: "kur_tetap",
      nama: "Kurir Budi",
      komisi_per_galon: 1000,
      email: STAFF_EMAIL,
      akses_aktif: true,
      skema_komisi: "TETAP",
      aturan_komisi: "",
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_std").set({
      syncId: "cust_std",
      nama: "Ibu Rina",
      alamat: "Jl. Mawar",
      no_hp: "08123",
      sisa_kasbon: 0,
      harga_khusus: null,
      kurirSyncId: "kur_tetap",
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertSucceeds(
    oDb.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("cust_vip").set({
      syncId: "cust_vip",
      nama: "Warung VIP",
      alamat: "Jl. Melati",
      no_hp: "08456",
      sisa_kasbon: 0,
      harga_khusus: 5000,
      kurirSyncId: "kur_tetap",
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  const txCol = sDb.collection("depots").doc(DEPOT_ID).collection("transaksi");

  // Valid staff sale using standard product price (6000) and valid TETAP commission (2 * 1000 = 2000)
  await assertSucceeds(
    txCol.doc("tx_staff_ok_std").set({
      syncId: "tx_staff_ok_std",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_std",
      kurirSyncId: "kur_tetap",
      produkSyncId: "prod_ro_19l",
      jumlah: 2,
      harga_satuan: 6000,
      total_harga: 12000,
      total_komisi: 2000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Valid staff sale using customer custom price (5000) overrides product price (6000)
  await assertSucceeds(
    txCol.doc("tx_staff_ok_vip").set({
      syncId: "tx_staff_ok_vip",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_vip",
      kurirSyncId: "kur_tetap",
      produkSyncId: "prod_ro_19l",
      jumlah: 3,
      harga_satuan: 5000,
      total_harga: 15000,
      total_komisi: 3000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff tampering product price down (1000 instead of 6000) -> MUST FAIL
  await assertFails(
    txCol.doc("tx_staff_bad_price").set({
      syncId: "tx_staff_bad_price",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_std",
      kurirSyncId: "kur_tetap",
      produkSyncId: "prod_ro_19l",
      jumlah: 2,
      harga_satuan: 1000,
      total_harga: 2000,
      total_komisi: 2000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff ignoring VIP harga_khusus (charging 6000 instead of 5000) -> MUST FAIL
  await assertFails(
    txCol.doc("tx_staff_bad_vip_price").set({
      syncId: "tx_staff_bad_vip_price",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_vip",
      kurirSyncId: "kur_tetap",
      produkSyncId: "prod_ro_19l",
      jumlah: 2,
      harga_satuan: 6000,
      total_harga: 12000,
      total_komisi: 2000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff inflating TETAP commission (5000 for 2 gallons when rate is 1000/gallon) -> MUST FAIL
  await assertFails(
    txCol.doc("tx_staff_bad_komisi").set({
      syncId: "tx_staff_bad_komisi",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_std",
      kurirSyncId: "kur_tetap",
      produkSyncId: "prod_ro_19l",
      jumlah: 2,
      harga_satuan: 6000,
      total_harga: 12000,
      total_komisi: 5000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Staff creating Rp 0 free sale -> MUST FAIL
  await assertFails(
    txCol.doc("tx_staff_zero_price").set({
      syncId: "tx_staff_zero_price",
      tanggal: 1700000000000,
      pelangganSyncId: "cust_std",
      kurirSyncId: "kur_tetap",
      produkSyncId: null,
      jumlah: 2,
      harga_satuan: 0,
      total_harga: 0,
      total_komisi: 0,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
});

test("staff transaksi WriteBatch exceeds 20-call rules limit at 50 distinct customers, but succeeds when chunked to STAFF_TRANSAKSI_BATCH_SIZE = 5", async () => {
  await seedDepotWithStaff();
  const sDb = staffDb(true);
  const totalTx = 50;

  // Seed 50 distinct customers, 10 distinct products, and 10 distinct TETAP couriers
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const depotRef = adminDb.collection("depots").doc(DEPOT_ID);
    const seedBatch = adminDb.batch();
    for (let i = 0; i < 10; i++) {
      seedBatch.set(depotRef.collection("produk").doc(`prod_batch_${i}`), {
        syncId: `prod_batch_${i}`,
        nama_produk: `Galon RO #${i}`,
        harga: 6000 + i * 500,
        updatedAt: 1700000000000,
        isDeleted: false,
        serverUpdatedAt: ts(),
      });
      seedBatch.set(depotRef.collection("kurir").doc(`kur_batch_${i}`), {
        syncId: `kur_batch_${i}`,
        nama: `Kurir #${i}`,
        komisi_per_galon: 1000,
        email: i === 0 ? STAFF_EMAIL : `kurir${i}@santoya.test`,
        akses_aktif: true,
        skema_komisi: "TETAP",
        aturan_komisi: "",
        updatedAt: 1700000000000,
        isDeleted: false,
        serverUpdatedAt: ts(),
      });
    }
    for (let i = 0; i < totalTx; i++) {
      seedBatch.set(depotRef.collection("pelanggan").doc(`cust_batch_${i}`), {
        syncId: `cust_batch_${i}`,
        nama: `Pelanggan #${i}`,
        alamat: `Jl. Test ${i}`,
        no_hp: `0812000${i}`,
        sisa_kasbon: 0,
        harga_khusus: i % 5 === 0 ? 5500 : null,
        kurirSyncId: `kur_batch_${i % 10}`,
        updatedAt: 1700000000000,
        isDeleted: false,
        serverUpdatedAt: ts(),
      });
    }
    await seedBatch.commit();
  });

  const makeStaffTxPayload = (idx, prefix) => {
    const prodIdx = idx % 10;
    const isVip = idx % 5 === 0;
    const price = isVip ? 5500 : 6000 + prodIdx * 500;
    return {
      syncId: `${prefix}_${idx}`,
      tanggal: 1700000000000 + idx * 1000,
      pelangganSyncId: `cust_batch_${idx}`,
      kurirSyncId: `kur_batch_${prodIdx}`,
      produkSyncId: `prod_batch_${prodIdx}`,
      jumlah: 2,
      harga_satuan: price,
      total_harga: price * 2,
      total_komisi: 2000,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000000000 + idx * 1000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    };
  };

  const txCol = sDb.collection("depots").doc(DEPOT_ID).collection("transaksi");

  // 1. Sending all 50 staff transactions across 50 distinct customers in a single WriteBatch MUST FAIL (exceeds 20 get/exists limit)
  const oversizedBatch = sDb.batch();
  for (let i = 0; i < totalTx; i++) {
    const payload = makeStaffTxPayload(i, "tx_big50");
    oversizedBatch.set(txCol.doc(payload.syncId), payload);
  }
  await assertFails(oversizedBatch.commit());

  // 2. Chunking the exact same 50 transactions into batches of 5 (matching SyncBatchHelper.STAFF_TRANSAKSI_BATCH_SIZE) MUST SUCCEED
  const CHUNK_SIZE = 5;
  for (let start = 0; start < totalTx; start += CHUNK_SIZE) {
    const chunkBatch = sDb.batch();
    for (let i = start; i < Math.min(start + CHUNK_SIZE, totalTx); i++) {
      const payload = makeStaffTxPayload(i, "tx_chunk5");
      chunkBatch.set(txCol.doc(payload.syncId), payload);
    }
    await assertSucceeds(chunkBatch.commit());
  }
});

test("offline product price update by owner rejects stale-price staff sync while accepting updated price and VIP harga_khusus", async () => {
  await seedDepotWithStaff();
  const oDb = ownerDb();
  const sDb = staffDb(true);
  const depotOwner = oDb.collection("depots").doc(DEPOT_ID);

  await assertSucceeds(
    depotOwner.collection("produk").doc("prod_ro_price_change").set({
      syncId: "prod_ro_price_change",
      nama_produk: "Galon RO 19L",
      harga: 6000,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertSucceeds(
    depotOwner.collection("pelanggan").doc("cust_regular_offline").set({
      syncId: "cust_regular_offline",
      nama: "Pak Budi",
      alamat: "Jl. Mawar",
      no_hp: "08111",
      sisa_kasbon: 0,
      harga_khusus: null,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
  await assertSucceeds(
    depotOwner.collection("pelanggan").doc("cust_vip_offline").set({
      syncId: "cust_vip_offline",
      nama: "Warung VIP",
      alamat: "Jl. Anggrek",
      no_hp: "08222",
      sisa_kasbon: 0,
      harga_khusus: 5500,
      updatedAt: 1700000000000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // While staff is offline, owner raises standard product price from Rp 6.000 -> Rp 7.000
  await assertSucceeds(
    depotOwner.collection("produk").doc("prod_ro_price_change").set({
      syncId: "prod_ro_price_change",
      nama_produk: "Galon RO 19L",
      harga: 7000,
      updatedAt: 1700000050000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  const txColStaff = sDb.collection("depots").doc(DEPOT_ID).collection("transaksi");

  // Staff comes back online and pushes stale Rp 6.000 sale for regular customer -> rejected by rules (routes to failed_sync)
  await assertFails(
    txColStaff.doc("tx_offline_stale_price").set({
      syncId: "tx_offline_stale_price",
      tanggal: 1700000060000,
      pelangganSyncId: "cust_regular_offline",
      produkSyncId: "prod_ro_price_change",
      jumlah: 2,
      harga_satuan: 6000,
      total_harga: 12000,
      total_komisi: 0,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000060000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Sale recorded with updated Rp 7.000 price succeeds
  await assertSucceeds(
    txColStaff.doc("tx_online_new_price").set({
      syncId: "tx_online_new_price",
      tanggal: 1700000070000,
      pelangganSyncId: "cust_regular_offline",
      produkSyncId: "prod_ro_price_change",
      jumlah: 2,
      harga_satuan: 7000,
      total_harga: 14000,
      total_komisi: 0,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000070000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );

  // Offline VIP sale with customer's fixed harga_khusus (Rp 5.500) still succeeds despite standard product price increase
  await assertSucceeds(
    txColStaff.doc("tx_offline_vip_unaffected").set({
      syncId: "tx_offline_vip_unaffected",
      tanggal: 1700000080000,
      pelangganSyncId: "cust_vip_offline",
      produkSyncId: "prod_ro_price_change",
      jumlah: 2,
      harga_satuan: 5500,
      total_harga: 11000,
      total_komisi: 0,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000080000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    })
  );
});

test("super admin has strictly read-only monitoring access across depots, users, staff_links, and usage counts", async () => {
  await seedDepotWithStaff();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      email: OWNER_EMAIL,
      depotName: "Santoya RO",
      ownerName: "Pemilik Test",
      role: "OWNER",
      subscriptionTier: "FREE",
      appVersion: "1.0.0",
      registeredAt: ts(),
      lastActiveAt: ts(),
    });
    await db.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_sa_1").set({
      syncId: "prod_sa_1",
      nama_produk: "Galon RO",
      harga: 6000,
      updatedAt: 1700000010000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    });
    await db.collection("depots").doc(DEPOT_ID).collection("kurir").doc("kurir_sa_1").set({
      syncId: "kurir_sa_1",
      nama: "Budi",
      email: STAFF_EMAIL,
      aktif: true,
      updatedAt: 1700000010000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    });
    await db.collection("depots").doc(DEPOT_ID).collection("pelanggan").doc("pel_sa_1").set({
      syncId: "pel_sa_1",
      nama: "Pelanggan A",
      updatedAt: 1700000010000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    });
    await db.collection("depots").doc(DEPOT_ID).collection("transaksi").doc("tx_sa_1").set({
      syncId: "tx_sa_1",
      tanggal: 1700000010000,
      pelangganSyncId: "pel_sa_1",
      produkSyncId: "prod_sa_1",
      jumlah: 1,
      harga_satuan: 6000,
      total_harga: 6000,
      total_komisi: 0,
      metode_bayar: "Cash",
      status: "Lunas",
      uangMuka: 0,
      sisaKasbon: 0,
      updatedAt: 1700000010000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    });
    await db.collection("depots").doc(DEPOT_ID).collection("pengeluaran").doc("exp_sa_1").set({
      syncId: "exp_sa_1",
      kategori: "Listrik",
      nominal: 50000,
      tanggal: 1700000010000,
      updatedAt: 1700000010000,
      isDeleted: false,
      serverUpdatedAt: ts(),
    });
  });

  const superAdmin = testEnv
    .authenticatedContext("super_admin_uid_1", {
      email: "FerryEffendy@gmail.com",
      email_verified: true,
    })
    .firestore();

  const unverifiedSuperAdmin = testEnv
    .authenticatedContext("super_admin_uid_unverified", {
      email: "ferryeffendy@gmail.com",
      email_verified: false,
    })
    .firestore();

  // Verified super admin can list/count all 8 depot subcollections for Firestore quota analytics
  await assertSucceeds(superAdmin.collection("users").get());
  await assertSucceeds(superAdmin.collection("users").doc(OWNER_UID).get());
  await assertSucceeds(superAdmin.collection("depots").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).get());
  await assertSucceeds(superAdmin.collection("staff_links").get());
  await assertSucceeds(superAdmin.collection("staff_links").doc(STAFF_EMAIL).get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("produk").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("kurir").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("pelanggan").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("transaksi").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("kasbon_logs").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("pengeluaran").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("perawatan_jadwal").get());
  await assertSucceeds(superAdmin.collection("depots").doc(DEPOT_ID).collection("perawatan_log").get());

  // Super admin CANNOT get individual private subcollection docs directly or mutate/delete another depot's data
  await assertFails(superAdmin.collection("depots").doc(DEPOT_ID).collection("pengeluaran").doc("exp_sa_1").get());
  await assertFails(superAdmin.collection("depots").doc(DEPOT_ID).collection("pengeluaran").doc("exp_sa_1").delete());
  await assertFails(superAdmin.collection("depots").doc(DEPOT_ID).update({ name: "Hacked" }));
  await assertFails(superAdmin.collection("depots").doc(DEPOT_ID).delete());
  await assertFails(superAdmin.collection("users").doc(OWNER_UID).update({ role: "STAFF" }));
  await assertFails(superAdmin.collection("staff_links").doc(STAFF_EMAIL).update({ active: false }));
  await assertFails(
    superAdmin.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_sa_1").update({ harga: 100 })
  );
  await assertFails(
    superAdmin.collection("depots").doc(DEPOT_ID).collection("produk").doc("prod_sa_1").delete()
  );

  // Unverified super admin email, normal owner, staff, and outsider CANNOT list global collections
  for (const db of [unverifiedSuperAdmin, ownerDb(), staffDb(), outsiderDb()]) {
    await assertFails(db.collection("users").get());
    await assertFails(db.collection("depots").get());
    await assertFails(db.collection("staff_links").get());
  }
});




