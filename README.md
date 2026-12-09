<div align="center">
  <img src="docs/banner.svg" alt="Accounting Software Template — Spring Boot, MongoDB, Thymeleaf, Tailwind CSS" width="100%"/>

  <p>
    <a href="https://spring.io/projects/spring-boot"><img alt="Spring Boot 3.4" src="https://img.shields.io/badge/Spring_Boot-3.4.4-6DB33F?logo=springboot&logoColor=white"/></a>
    <a href="https://adoptium.net/"><img alt="Java 21" src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white"/></a>
    <a href="https://www.mongodb.com/"><img alt="MongoDB" src="https://img.shields.io/badge/MongoDB-Database-47A248?logo=mongodb&logoColor=white"/></a>
    <a href="https://www.thymeleaf.org/"><img alt="Thymeleaf" src="https://img.shields.io/badge/Thymeleaf-3-005F0F?logo=thymeleaf&logoColor=white"/></a>
    <a href="https://tailwindcss.com/"><img alt="Tailwind CSS" src="https://img.shields.io/badge/Tailwind_CSS-3.4-06B6D4?logo=tailwindcss&logoColor=white"/></a>
    <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/License-MIT-E8A33D"/></a>
  </p>

  <p><strong>Template aplikasi akuntansi &amp; operasional yang sudah terbukti di 7 proyek nyata.</strong><br/>
  Stok, bon, perjalanan, tagihan, dan laporan keuangan — dalam satu aplikasi yang bisa Anda rebrand.</p>

  <p>
    <a href="#-fitur">Fitur</a> ·
    <a href="#-tech-stack">Tech stack</a> ·
    <a href="#-mulai-cepat">Mulai cepat</a> ·
    <a href="#-pakai-untuk-proyek-anda">Kustomisasi</a> ·
    <a href="#-integrasi-ke-aplikasi-lain">Integrasi</a> ·
    <a href="#-faq">FAQ</a>
  </p>
</div>

---

## 📊 Sekilas

| Angka | Arti |
|:---:|---|
| **7** | Proyek nyata dari berbagai jenis usaha yang memakai fondasi kode ini |
| **73** | Permission RBAC granular, dikelompokkan ke 3 role bawaan |
| **111** | Endpoint MVC (halaman, aksi, export, cetak) |
| **40** | File template Thymeleaf |
| **0** | Data contoh — aplikasi dimulai benar-benar kosong |

> Template ini lahir dari kebutuhan operasional nyata, bukan dari proyek demo. Basis kode yang sama sudah dipakai di **7 proyek dari berbagai jenis usaha**; yang berbeda hanya konfigurasi domain, warna, dan modul yang diaktifkan.

---

## ✨ Fitur

<details>
<summary><strong>📦 Gudang &amp; stok</strong></summary>

- Stok masuk per **batch**, lengkap dengan foto dan catatan.
- Verifikasi bertahap: item bagus, rusak, susut, dan revisi.
- Stok tersedia dihitung otomatis dalam **kemasan** dan **unit**.
- Tracking alur barang dari batch masuk → bon → perjalanan.
- Katalog stok per jenis dan kategori, dengan export Excel.

</details>

<details>
<summary><strong>🧾 Bon, tagihan &amp; pembayaran</strong></summary>

- Bon penjualan per mitra/toko dengan item, harga, dan diskon.
- Status pembayaran: belum, sebagian, menunggu verifikasi, lunas, dibatalkan.
- Verifikasi pelunasan beserta bukti transfer/foto bon fisik.
- Revisi bon terkontrol dengan log perubahan.
- Cetak bon **PDF** dan export daftar tagihan ke **Excel**.

</details>

<details>
<summary><strong>🚚 Perjalanan, rute &amp; biaya operasional</strong></summary>

- Perencanaan perjalanan pengantaran multi-toko.
- Estimasi jarak otomatis memakai **OSRM/OpenStreetMap**.
- Optimasi urutan kunjungan (nearest-neighbor + 2-opt + Or-opt, multi-start).
- Pencatatan BBM, biaya lain, dokumentasi, dan verifikasi perjalanan.
- Laporan rute beserta export Excel.

</details>

<details>
<summary><strong>💰 Laporan keuangan</strong></summary>

- Buku kas, laba rugi, dan rekap tagihan per periode.
- Pencatatan modal dan transaksi kas.
- Monitoring aktivitas akun (heartbeat login).
- Export laporan ke Excel.

</details>

<details>
<summary><strong>👥 Master data &amp; administrasi</strong></summary>

- Mitra/toko dengan kategori, kontak, dan koordinat.
- Jenis harga jual per kategori barang.
- Pengguna, role, dan permission granular (73 permission).
- Log login, log aktivitas, dan log cron job.
- Notifikasi, reminder jatuh tempo, dan customer care.
- Backup data, browser upload, serta pembersihan file terjadwal.

</details>

<details>
<summary><strong>🎨 UI &amp; pengalaman pengguna</strong></summary>

- Thymeleaf server-rendered — cepat, SEO-friendly, tanpa build frontend.
- Tailwind CSS dibangun lokal (tanpa CDN), hasil build ikut di-commit.
- Tema kertas hangat, angka tabular, badge status, dan stempel lunas.
- Responsif untuk ponsel, tablet, dan desktop.
- Menghormati `prefers-reduced-motion` dan target sentuh 44px.

</details>

---

## 🧱 Tech stack

| Lapisan | Teknologi |
|---|---|
| Bahasa & runtime | Java 21 |
| Framework | Spring Boot 3.4.4 (MVC, Security, Validation, Data MongoDB) |
| Database | MongoDB |
| Template | Thymeleaf + thymeleaf-extras-springsecurity6 |
| Autentikasi | Spring Security, BCrypt, session-based, CSRF aktif |
| CSS | Tailwind CSS 3.4.17 + `@tailwindcss/forms` (build lokal) |
| PDF | OpenPDF 1.3.39 |
| Excel | Apache POI 5.4.1 |
| Utilitas | Lombok, Spring Boot DevTools |
| Peta & rute | Nominatim + OSRM (OpenStreetMap) |

---

## 🏗️ Arsitektur

```mermaid
flowchart TB
    B["Browser<br/>Thymeleaf"] --> C["Controller MVC"]
    C --> P["RBAC<br/>PermissionInterceptor"]
    C --> S["Service<br/>aturan bisnis"]
    S --> R["Repository<br/>Spring Data MongoDB"]
    R --> M[("MongoDB")]
    S --> X["Export<br/>PDF · Excel"]
    S --> O["OSRM / Nominatim<br/>jarak & rute"]
    C --> T["40 template<br/>Thymeleaf"]
```

- **Controller** hanya mengatur request, model, dan view.
- **Service** memegang aturan bisnis, perhitungan stok, pembayaran, dan rute.
- **Repository** memakai Spring Data MongoDB; tidak ada SQL.
- **RBAC** dicek di interceptor berdasarkan `Permission` + role pengguna.
- **GlobalModelAttributes** menyuntikkan daftar jenis barang, ukuran, kategori toko, dan notifikasi ke semua halaman.

---

## 🔄 Alur bisnis

```mermaid
flowchart LR
    A["Stok masuk<br/>per batch"] --> B["Verifikasi gudang"]
    B --> C["Stok tersedia"]
    C --> D["Bon / tagihan"]
    D --> E["Perjalanan<br/>& rute"]
    E --> F["Pembayaran"]
    F --> G["Laporan keuangan"]
    G --> H["Export PDF / Excel"]
```

Urutan ini yang dipakai sehari-hari: barang masuk → diverifikasi → dijual lewat bon → diantar → dibayar → masuk laporan. Setiap perpindahan tercatat dan bisa dilacak.

---

## 🚀 Mulai cepat

**Prasyarat:** JDK 21, Maven 3.9+, dan MongoDB 6+ yang berjalan lokal (atau `MONGODB_URI`).

```bash
# 1. Clone
git clone https://github.com/binaryluxx/accounting-software-template.git
cd accounting-software-template

# 2. Jalankan (default MongoDB: mongodb://localhost:27017/accounting_template)
mvn spring-boot:run
```

Buka **http://localhost:8080**.

### Login pertama

| Username | Password |
|---|---|
| `admin` | `admin123` |

Akun ini dibuat **otomatis hanya sekali**, saat koleksi `pengguna` masih kosong.

> ⚠️ Ganti password default sebelum dipakai produksi. Bisa lewat menu **Profil**, atau atur `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD` sebelum menjalankan aplikasi pertama kali.

### Build produksi

```bash
mvn clean package -DskipTests
java -jar target/accounting-software-template-1.0.0.jar
```

Contoh menjalankan dengan environment variable:

```bash
SERVER_PORT=8080 \
MONGODB_URI="mongodb+srv://user:pass@cluster/accounting_template" \
APP_ADMIN_USERNAME=owner \
APP_ADMIN_PASSWORD='password-kuat' \
APP_ORIGIN_LATITUDE=-3.5952 \
APP_ORIGIN_LONGITUDE=98.6722 \
java -jar target/accounting-software-template-1.0.0.jar
```

### Mengubah CSS

Hasil build Tailwind sudah di-commit, jadi Node **tidak dibutuhkan** hanya untuk menjalankan aplikasi.

```bash
npm install
npm run build:css
```

Setelah build, naikkan `v=` pada link `/css/app.css` di `src/main/resources/templates/fragments/head.html` agar browser tidak memakai cache lama.

---

## 🧹 Aplikasi mulai dari nol

Template ini sengaja **tidak menyertakan data contoh**:

- Tidak ada stok, barang, mitra, bon, atau transaksi awal.
- Yang dibuat otomatis hanya **akun admin pertama** dan **definisi role**.
- Semua angka di dashboard dimulai dari 0.

Urutan pengisian yang disarankan:

1. **Jenis harga** & kategori barang.
2. **Mitra/toko**.
3. **Stok masuk** per batch.
4. **Verifikasi** stok oleh gudang.
5. **Bon** dan pengiriman.
6. **Pembayaran** dan verifikasi pelunasan.
7. **Laporan keuangan** per periode.

Ingin memulai ulang dari kosong? Hentikan aplikasi, drop database `accounting_template`, lalu jalankan lagi.

---

## 🧩 Pakai untuk proyek Anda

### Checklist rebrand

| Yang diubah | Lokasi |
|---|---|
| Nama aplikasi, judul halaman, teks login | `templates/fragments/head.html`, `templates/layout/main.html`, `templates/auth/login.html` |
| Logo & favicon | `static/favicon.svg`, `static/images/accounting-software.png` (opsional untuk PDF) |
| Warna & radius | `tailwind.config.js`, lalu `npm run build:css` |
| Kategori barang | `constant/JenisBarang.java` |
| Ukuran / kemasan | `constant/UkuranBarang.java` |
| Kategori mitra | `constant/KategoriToko.java` |
| Nama brand di PDF | `service/BonInvoicePdfService.java` |
| Package Java | rename `com.accounting.template` lewat IDE (Refactor → Rename) |
| Artifact & nama Maven | `pom.xml` |
| Role & permission | `rbac/Permission.java`, `rbac/AppRole.java` |

### Langkah singkat

1. **Fork** repo ini (atau klik *Use this template* di GitHub).
2. Ganti identitas aplikasi dan package sesuai nama proyek.
3. Sesuaikan `JenisBarang`, `UkuranBarang`, dan `KategoriToko` dengan domain bisnis.
4. Atur warna dan logo, lalu build ulang CSS.
5. Jalankan dengan MongoDB baru — aplikasi otomatis mulai dari kosong.
6. Buat akun pengguna dan role sesuai struktur tim.

> Semua daftar jenis barang dan ukuran tersedia di semua jenis, sehingga template tetap fleksibel untuk retail, grosir, distribusi, fashion, elektronik, dan sebagainya. Ubah enum-nya bila butuh pasangan jenis–ukuran yang berbeda.

---

## 🔌 Integrasi ke aplikasi lain

Template ini adalah **aplikasi utuh**, bukan library. Ada tiga cara memakainya:

### A. Basis proyek baru (disarankan)

Cara paling aman: fork/clone, rebrand, lalu kembangkan di repo sendiri. Semua modul, RBAC, dan tampilan sudah terhubung.

### B. Ambil modul tertentu ke aplikasi Spring Boot yang sudah ada

Modul relatif lepas-pasang:

| Modul | File utama | Template | Catatan saat dilepas |
|---|---|---|---|
| Perjalanan & rute | `PerjalananController`, `RuteController`, `EstimasiJarakService`, `OptimasiRuteService` | `perjalanan/`, `rute/` | Hapus menu & permission terkait |
| Customer care | `CustomerCareController`, `CustomerCareService` | `customer-care/` | Butuh model + repository |
| Reminder | `ReminderController`, `ReminderService` | `reminder/` | Ada cron job jatuh tempo |
| Backup & browser upload | `BackupArsipController`, `UploadBrowserService`, `UploadStorageService` | `backup/` | Butuh folder `uploads/` |
| Log & audit | `LoginLogController`, `LogAktivitasController`, `CronJobLogController` | `login-log/`, `log/`, `log-cron/` | Hapus pemanggilan log bila tidak dipakai |

Yang perlu diperhatikan saat menyalin ke aplikasi lain:

- Jangan salin `SecurityConfig` mentah-mentah bila aplikasi tujuan sudah punya autentikasi sendiri.
- Gabungkan `Permission` dan `AppRole` dengan RBAC yang sudah ada.
- `GlobalModelAttributes` dan `WebMvcConfig` hanya boleh ada satu; gabungkan isinya.
- Salin juga repository, model, DTO, dan template yang saling bergantung.
- Template memakai Thymeleaf; pastikan view resolver aplikasi tujuan kompatibel.

### C. Backend untuk SPA / aplikasi mobile

Template ini **server-rendered (Thymeleaf)**, belum menyediakan REST API. Service layer sudah terpisah rapi, jadi menambahkan API cukup dengan membuat `@RestController` baru yang memanggil service yang sudah ada — tanpa mengubah aturan bisnis.

---

## ⚙️ Konfigurasi

Semua konfigurasi ada di `src/main/resources/application.properties` dan bisa ditimpa lewat environment variable.

| Environment variable | Default | Fungsi |
|---|---|---|
| `SERVER_PORT` | `8080` | Port aplikasi |
| `MONGODB_URI` | `mongodb://localhost:27017/accounting_template` | Koneksi MongoDB |
| `THYMELEAF_CACHE` | `true` | Set `false` saat mengembangkan template |
| `APP_ADMIN_USERNAME` | `admin` | Username admin pertama |
| `APP_ADMIN_PASSWORD` | `admin123` | Password admin pertama |
| `APP_ORIGIN_ALAMAT` | *(kosong)* | Alamat gudang untuk estimasi jarak |
| `APP_ORIGIN_LATITUDE` | `0` | Latitude gudang |
| `APP_ORIGIN_LONGITUDE` | `0` | Longitude gudang |

**Titik asal rute:** isi `APP_ORIGIN_ALAMAT` **atau** pasangan `APP_ORIGIN_LATITUDE` + `APP_ORIGIN_LONGITUDE`. Dipakai untuk menghitung estimasi jarak perjalanan lewat OSRM.

---

## 🗂️ Struktur proyek

```text
src/main/java/com/accounting/template/
├── config/        Security, Web MVC, data awal admin, cron job
├── constant/      JenisBarang, UkuranBarang, KategoriToko, dll.
├── controller/    22 controller MVC
├── dto/           request & response
├── exception/     handler error
├── model/         25 dokumen MongoDB
├── repository/    15 repository Spring Data
├── rbac/          Permission, AppRole, evaluator, interceptor
└── service/       32 service: stok, bon, pembayaran, rute, PDF, Excel

src/main/resources/
├── templates/     40 file Thymeleaf
├── static/        css hasil build, favicon, gambar
└── application.properties
```

---

## 🔐 Keamanan

- Password disimpan dengan **BCrypt**.
- **CSRF aktif** (default Spring Security) dan session-based auth.
- **RBAC granular**: 73 permission, 3 role bawaan (`SUPER_ADMIN`, `ADMIN`, `MANAJER`).
- **Tidak ada kredensial hardcoded** di source; akun admin pertama dibuat dari environment variable.
- Setiap login sukses/gagal dan aktivitas penting dicatat.
- Upload dibatasi di folder `uploads/` dengan validasi path (mencegah path traversal).
- Halaman dan aksi dicek di interceptor berdasarkan permission, bukan hanya menyembunyikan menu.

---

## ❓ FAQ

<details>
<summary><strong>Apakah ada data contoh saat pertama dibuka?</strong></summary>

Tidak. Database baru = dashboard kosong, stok 0, tanpa mitra atau bon. Yang dibuat otomatis hanya akun admin pertama dan definisi role.

</details>

<details>
<summary><strong>Apakah harus pakai MongoDB?</strong></summary>

Ya. Repository dibangun dengan Spring Data MongoDB. Memakai MySQL/PostgreSQL berarti menulis ulang seluruh layer repository dan model.

</details>

<details>
<summary><strong>Apakah ada REST API?</strong></summary>

Belum. Aplikasi ini server-rendered dengan Thymeleaf. Service layer sudah terpisah, jadi API bisa ditambahkan dengan `@RestController` baru yang memanggil service yang sama.

</details>

<details>
<summary><strong>CSS saya berubah tetapi tampilan tidak berubah?</strong></summary>

Jalankan `npm run build:css`, lalu naikkan parameter `v=` pada link `/css/app.css` di `fragments/head.html`.

</details>

<details>
<summary><strong>Bagaimana cara reset semua data?</strong></summary>

Hentikan aplikasi, drop database `accounting_template`, jalankan ulang. Aplikasi akan kembali kosong dan membuat akun admin pertama lagi.

</details>

<details>
<summary><strong>Apakah bisa dipakai untuk bahasa selain Indonesia?</strong></summary>

Bisa. Semua teks ada di template Thymeleaf dan pesan service. Ganti string-nya, atau tambahkan `messages.properties` untuk i18n.

</details>

<details>
<summary><strong>Butuh Node.js untuk menjalankan aplikasi?</strong></summary>

Tidak. CSS hasil build sudah di-commit. Node hanya dibutuhkan bila mengubah class Tailwind atau konfigurasi warna.

</details>

---

## 📈 Bukti: 7 proyek nyata

Template ini bukan hasil sekali pakai. Basis kode yang sama sudah dipakai di **7 proyek dari berbagai jenis usaha** — dari grosir dan distribusi sampai usaha jasa dan retail.

Pola yang terbukti:

- Mulai dari database kosong, lalu diisi sesuai alur bisnis masing-masing.
- Rebrand warna, logo, dan istilah tanpa menyentuh logika inti.
- Modul yang tidak dipakai dilepas; modul yang dibutuhkan ditambah.
- Satu fondasi: stok → bon → perjalanan → pembayaran → laporan.

---

## 🤝 Kontribusi

Issue dan pull request terbuka. Untuk perubahan besar, buka issue terlebih dahulu agar arahnya jelas. Pastikan `mvn test` tetap hijau dan CSS di-build ulang bila mengubah tampilan.

---

## 📄 Lisensi

Dirilis di bawah [MIT License](LICENSE). Bebas dipakai, dimodifikasi, dan dipakai untuk proyek komersial.
