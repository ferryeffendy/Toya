# TOYA (Santoya RO)

Aplikasi kasir dan pencatatan depot air minum isi ulang (RO & Mineral) untuk Android (`applicationId = "id.toya.pos"`).
Data disimpan secara *offline-first* di database lokal Room (SQLite) dan disinkronkan secara *real-time* ke Google Cloud Firestore agar bisa dipakai beberapa perangkat dalam satu depot.

## Fitur utama

- Kasir cepat (tunai, transfer/QRIS, bayar sebagian/DP, kasbon) dan cetak struk termal Bluetooth.
- Pelanggan, harga khusus, piutang kasbon, cicilan/pelunasan, serta pengingat jadwal isi ulang (CRM).
- Kurir/karyawan, komisi per galon, dan laporan komisi historis.
- Jadwal perawatan mesin RO, kalkulator rejeksi TDS membran RO, dan kalkulator takaran pencucian kimia (CIP).
- Produk, pengeluaran operasional, laporan arus kas/omzet/laba bersih, serta ekspor PDF/CSV/JSON.
- Multi-perangkat dengan sinkronisasi *real-time* (`documentChanges`), antrean *offline* (`pending_sync`), dan tabel *dead-letter* (`failed_sync`) untuk item gagal kirim.
- Peran **Pemilik** dan **Karyawan**; karyawan hanya melihat data depot yang ditautkan.

## Prasyarat

- Android Studio (JDK 17) atau JDK 17 + Android SDK 36.
- JDK 21 diperlukan untuk menjalankan unit test Robolectric dengan SDK 36.
- Proyek Firebase dengan **Authentication (Google)** dan **Cloud Firestore** aktif.
- File `app/google-services.json` dari Firebase Console untuk `id.toya.pos`.

## Setup lokal

1. Clone repo, lalu buka di Android Studio.
2. Salin `app/google-services.json` dari Firebase Console untuk `id.toya.pos` ke folder `app/`.
   Untuk rilis Play Store, pastikan SHA-1 **Play App Signing** juga didaftarkan di Firebase Console agar Google Sign-In berjalan di build Play Store.
3. Build APK debug:

   ```bash
   ./gradlew assembleDebug
   ```

4. Jalankan seluruh unit test (Robolectric):

   ```bash
   ./gradlew testDebugUnitTest
   ```

5. Jalankan di perangkat/emulator. Masuk memakai akun Google yang sudah
   didaftarkan sebagai pemilik atau karyawan depot (atau gunakan Mode Offline).

## Setup Firebase

1. Aktifkan provider **Google** di Firebase Authentication.
2. Buat database Cloud Firestore (mode production).
3. Deploy aturan keamanan:

   ```bash
   firebase deploy --only firestore:rules
   ```

   Aturan ada di `firestore.rules` dan diuji melalui `firestore.test.js` serta `DepotFirestoreRuleTest.kt`. Pemilik depot hanya bisa mengakses
   `depots/{depotId}` miliknya; karyawan hanya bisa mengakses depot yang
   ditautkan lewat `staff_links/{email}`.

4. Struktur koleksi Firestore utama:

   ```text
   users/{uid}
   staff_links/{email}
   depots/{depotId}
     produk/{syncId}
     kurir/{syncId}
     pelanggan/{syncId}
     transaksi/{syncId}
     kasbon_logs/{syncId}
     pengeluaran/{syncId}
     perawatan_jadwal/{syncId}
     perawatan_log/{syncId}
   ```

## Peran dan keamanan

- **Pemilik**: akses penuh ke semua layar, termasuk pengeluaran, laporan, produk, jadwal perawatan RO, pengaturan depot, serta penghapusan akun & data cloud.
- **Karyawan**: hanya mengakses dashboard, transaksi, dan pelanggan pada depot tempatnya bertugas, serta tidak dapat mengubah harga khusus/kurir langganan pelanggan yang sudah ada.
- Jika pemilik menonaktifkan karyawan (`active=false`), aplikasi karyawan terkunci, data lokal dibersihkan, dan transaksi baru diblokir.
- Saat akun Google berganti di perangkat yang sama, seluruh data lokal dihapus sebelum depot baru dimuat.

## Build APK & AAB lewat GitHub Actions

- `.github/workflows/CompileCheck.yml`: Berjalan otomatis pada setiap push/PR, memvalidasi kompilasi APK debug dan menjalankan seluruh suite unit test (`testDebugUnitTest`).
- `.github/workflows/BuildAPK.yml`: Membuat APK debug dengan konfigurasi `GOOGLE_SERVICES_JSON` dari GitHub Secrets.
- `.github/workflows/ReleaseAAB.yml`: Memvalidasi seluruh unit test + tes emulator `firestore.rules`, lalu membangun Android App Bundle (`bundleRelease`) yang ditandatangani dengan keystore produksi (wajib mengisi secret `GOOGLE_SERVICES_JSON`, `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, dan `KEY_PASSWORD`; `keyAlias` tetap `"upload"`).

## Catatan migrasi database

Database Room saat ini berada di **versi 26** (`exportSchema = true` di `app/schemas/`). Semua perubahan skema sejak versi 4 hingga 26 wajib disertai
`Migration` eksplisit di `AppDatabase.kt` (`MIGRATION_4_5` s/d `MIGRATION_25_26`). `fallbackToDestructiveMigrationFrom(1, 2, 3)` hanya diterapkan untuk skema prototipe pra-rilis kuno (v1–v3), sedangkan `fallbackToDestructiveMigration()` penuh dilarang agar data pengguna tidak pernah terhapus otomatis.

## Struktur singkat

```text
app/src/main/java/com/example/
  data/          entity, DAO, repository delegates, AppDatabase (Room v26)
  ui/            layar Jetpack Compose, navigasi, tema, dan komponen
  util/          RealtimeSyncEngine, ekspor PDF/CSV/JSON, printer Bluetooth, kalkulator RO/CIP
  viewmodel/     ViewModel terpisah per domain (Toya, Transaksi, Pelanggan, Laporan, Perawatan)
firestore.rules  aturan keamanan Cloud Firestore
firestore.test.js suite pengujian aturan keamanan Firestore
```

