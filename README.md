# ifs25002-proyek-pbo2026-springboot-monitoringp3k

Sistem **Monitoring Stok Obat P3K Asrama & Rekomendasi Pengadaan Berbasis AI**.

Aplikasi web Clean Architecture dengan Java 25, Spring Boot 4.1.2, Vaadin 25.3.4, JDBC PostgreSQL,
integrasi AI OpenAI-compatible, testing JaCoCo 100%, pipeline Jenkins 8 stage, SonarQube, dan
deployment Delcom.

## Fitur

| Fitur | Keterangan |
| --- | --- |
| Autentikasi | Register, login, logout; sesi bertahan setelah refresh; password BCrypt (salted) |
| Katalog Obat | CRUD nama, jenis/kategori bebas (pilih atau ketik baru), satuan, stok, stok minimum, kedaluwarsa, gambar |
| Pergerakan Stok | IN/OUT + jumlah + catatan + bukti; perubahan stok atomik mencegah stok negatif dan kehilangan pembaruan saat transaksi bersamaan |
| Ringkasan | Total jenis, total unit, stok menipis (<= stok min), mendekati kedaluwarsa (<= 30 hari) |
| Cari/Filter/Urut | Cari nama, filter kategori, urut default terbaru di atas |
| Generate AI | Prompt -> ProgressBar async -> preview -> terapkan |
| AI Cek Gejala | Tulis keluhan -> AI menyarankan obat, dosis, alasan, peringatan, dan ketersediaan stok |
| Gambar | Klik thumbnail -> modal zoom 1.0x s/d 1.8x |
| Profil | Nama lengkap, password baru, foto profil |
| Admin | Daftar user + pergerakan user lain (read-only) |

Semua pengguna yang sudah login dapat menambah, mengubah, dan menghapus data obat. Fitur
AI Copilot pengadaan stok dan halaman admin tetap khusus ADMIN.

## Rute & Hak Akses

| Rute | Akses | Guard |
| --- | --- | --- |
| `/login`, `/register` | Anonim | Sudah login -> `/` |
| `/uploads/**` | Publik | - |
| `/`, `/profile`, `/ai-checker` | USER & ADMIN | Belum login -> `/login` |
| `/users`, `/user-movements` | ADMIN | USER -> `/` |

ID elemen uji login: `login-username`, `login-password`, `login-submit` (dipasang pada `<input>` native).

## Menjalankan

1. Buat database PostgreSQL sesuai `.env` (default `proyek_pbo2026_monitoringp3k`).
2. Salin `.env.example` menjadi `.env`, lalu sesuaikan `DB_*`, `ROOT_*`, dan `OPENAI_*`.
3. Jalankan:

```powershell
.\mvnw.cmd spring-boot:run
```

Buka `http://localhost:8080`.

Akun admin awal berasal dari `ROOT_USERNAME` / `ROOT_PASSWORD` (default `admin` / `admin`).
Skema dan 5 data obat contoh dibuat otomatis oleh `SchemaInitializer` (idempoten).

## Testing & Coverage

```powershell
.\mvnw.cmd clean verify
```

- Unit test domain/usecase memakai test double in-memory.
- Repository diuji terhadap H2 `MODE=PostgreSQL`.
- Adapter AI diuji memakai HTTP server lokal (tanpa memanggil API nyata).
- `AppTest` menjalankan aplikasi Spring Boot dengan profil `test`.
- JaCoCo 0.8.14 wajib 100% untuk INSTRUCTION, BRANCH, LINE, METHOD, CLASS
  (`**/framework/view/**` dan `**/framework/auth/**` dikecualikan).

## Arsitektur

```
src/main/java/org/delcom/ifs25002springbootmonitoringp3k/
├── App.java, DotEnv.java
├── config/AppConfig.java, WebConfig.java
├── domain/{entity,exception,port,repository}
├── usecase/
├── adapter/{ai,presenter,repository,storage}
└── framework/{auth,view}
```

Dependency Rule: `domain -> usecase -> adapter/framework`. Domain tidak mengimpor
Spring, Vaadin, JDBC, maupun HTTP.

## CI/CD

- `Jenkinsfile` 8 stage: Checkout, Build & Test, Trivy, SonarQube Analysis, Quality Gate,
  Package Application, Publish Application, Deploy Application.
- `sonar-project.properties` membaca laporan JaCoCo dan Surefire.
- `.env` tidak di-commit (lihat `.gitignore`); `.env.example` disediakan.

## Integrasi AI

- Port pengadaan: `MedicineAiService`; port konsultasi gejala: `SymptomAiService` (layer domain).
- Adapter HTTP: `OpenAiMedicineAiService` dan `OpenAiSymptomAiService` (endpoint OpenAI-compatible).
- Adapter lokal: `LocalMedicineAiService` dan `LocalSymptomAiService` dipakai otomatis bila
  `OPENAI_KEY` kosong, sehingga fitur AI tetap berjalan tanpa API key.
- Prompt pengadaan JSON-only: `name`, `category`, `unit`, `suggestedQuantity`, `reason`.
- Prompt gejala JSON-only: `name`, `category`, `unit`, `dosage`, `reason`, `warning`, `availableStock`.
- Markdown fence dibersihkan, item tidak valid dibuang, kegagalan menjadi `DomainException`.
- Panggilan async memakai `CompletableFuture` + `ui.access` agar ProgressBar tampil.
- Saran gejala selalu diselaraskan dengan stok asli di katalog; pengguna dapat langsung
  mencatat pemakaian (stok OUT) dari kartu rekomendasi.
