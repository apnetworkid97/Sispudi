# Simulasi Sistem Perpustakaan Digital UNPAM (Java Swing Desktop + MySQL)

Aplikasi desktop simulasi pelayanan perpustakaan mengikuti empat fase pada [Flowchart.jpeg](Flowchart.jpeg). Login katalog disimulasikan dengan memilih anggota terdaftar dan menekan **Login Katalog**.

1. **Fase 1: Keanggotaan & Pencarian**
   - Anggota baru mendaftar, diverifikasi, dan mendapat pratinjau kartu anggota. Setelah itu, pilih anggota dan login ke katalog.
   - Pencarian katalog **OPAC** & decision _Stok Buku Tersedia?_ (`Tidak`: Booking / Antrean Buku | `Ya`: Ambil buku & lanjut ke Fase 2)
2. **Fase 2: Peminjaman Buku**
   - Info _Ambil Buku di Rak & Bawa ke Meja Sirkulasi_
   - _Scan Kartu Anggota & Barcode Buku_
   - Decision _Memenuhi Syarat Pinjam?_ (`Tidak`: Peminjaman Ditolak + opsi selesaikan tunggakan | `Ya`: Input Transaksi, Tentukan Tanggal Jatuh Tempo & Cetak Bukti Peminjaman)
3. **Fase 3: Masa Pinjam & Perpanjangan**
   - Pemantauan buku dipinjam & tanggal jatuh tempo terhadap **Tanggal Simulasi**
   - Decision _Ajukan Perpanjangan Pinjam?_ -> _Validasi & Update Tanggal Jatuh Tempo Baru_
   - Decision _Apakah Ada Perpanjangan Sewa?_ (`Ya`: Konfirmasi & Bayar Tempo Baru | `Tidak`: Perpanjangan tanpa biaya sewa)
4. **Fase 4: Pengembalian & Denda**
   - _Scan Barcode Buku & Cek Kondisi Fisik_ (`BAIK`, `RUSAK_RINGAN`, `RUSAK_BERAT`, `HILANG`)
   - Untuk keterlambatan atau kerusakan, sistem menghitung denda atau ganti rugi. Pengembalian dengan tagihan disimpan setelah petugas mengonfirmasi pembayaran simulasi.
   - _Update Status Buku Tersedia di Sistem_ (otomatis menaikkan antrean booking `SIAP_DIAMBIL`) & _Simpan Riwayat Transaksi_
   - Buku hilang mengurangi stok total dan tidak menambah stok tersedia.

Pada jendela lebar, panel tampil berdampingan. Pada jendela sempit, panel ditumpuk dan halaman dapat digulir. Tabel menyediakan gulir horizontal jika kolom melebihi lebar yang tersedia.

## Memakai scanner barcode

Gunakan scanner USB yang bekerja seperti keyboard. Tekan **Enter** setelah kode jika scanner tidak mengirim Enter otomatis. Kode juga bisa diketik langsung.

- **Peminjaman:** Pindai kode anggota atau ketik NIM. Setelah Enter, fokus pindah ke kolom buku. Pindai barcode inventaris atau ISBN terdaftar, lalu tekan Enter untuk mengecek syarat pinjam. Contoh data awal: `ANG-2026-001` dan `BK-004`.
- **Pengembalian:** Pindai barcode atau ISBN, lalu tekan Enter atau klik **Cari Pinjaman**. Jika beberapa transaksi aktif memakai kode buku yang sama, pilih transaksi yang benar dari tabel atau masukkan kode transaksinya, misalnya `PJM-2026-0002` untuk pinjaman awal buku `BK-003`.
- **Kartu anggota simulasi:** Kartu menampilkan kode anggota dalam bentuk teks. Ketik kode tersebut jika belum ada label barcode pada kartu.

## Ekspor data ke Excel

Buka **Riwayat & Data**, klik **Ekspor Excel**, lalu pilih lokasi simpan. File `.xlsx` berisi empat lembar: **Riwayat Transaksi**, **Antrean Booking**, **Peminjaman**, dan **Anggota**. Lembar riwayat mengikuti **Filter Fase** yang sedang dipilih. Nominal disimpan sebagai angka agar bisa dijumlahkan. NIM/NIK dan nomor HP disimpan sebagai teks agar angka nol di depan tetap ada.

Ekspor memakai Swing untuk dialog simpan, `java.util.zip` untuk arsip, dan `javax.xml.stream` untuk menulis XML workbook. Semua bagian ekspor memakai library bawaan JDK.

## Data dummy tambahan

Saat aplikasi dibuka, MySQL memuat 25 baris contoh tambahan yang terdiri dari 5 anggota, 4 buku, 5 peminjaman, 2 antrean, dan 9 riwayat. Kodenya diawali `SIM-` dan data yang sudah ada tetap tersimpan saat aplikasi dibuka lagi. Gunakan `SIM-BK-001` untuk mencoba stok habis dan antrean, atau `SIM-BK-002` untuk mencoba memilih salah satu dari dua pinjaman aktif dengan barcode yang sama.

## Prasyarat & Menjalankan

- JDK 26 (`C:\Program Files\Java\jdk-26.0.2.1`)
- MySQL 8.4.3 (Laragon) aktif pada `127.0.0.1:3306` (konfigurasi di `config/db.properties`)
- Driver JDBC sudah tersedia di `lib/mysql-connector-j-8.4.0.jar`
- Buat terlebih dahulu database dengan nama `perpustakaan_unpam`
- Skema database & data simulasi awal ada di `db/schema.sql` (dijalankan otomatis saat aplikasi dibuka)

Jalankan dengan double-click `build_and_run.bat` atau via terminal:

```bat
build_and_run.bat
```

## Catatan

Jika ingin compile secara manual, jalankan perintah dibawah ini pada terminal Anda:

```bash
New-Item -ItemType Directory -Force out
javac -encoding UTF-8 -d out (Get-ChildItem -Path src -Filter *.java -Recurse).FullName
java -cp "out;lib/*" com.unpam.perpustakaan.Main
```

## Library dan Teknologi yang Digunakan

Aplikasi **Sistem Perpustakaan UNPAM** dikembangkan menggunakan bahasa pemrograman Java dengan antarmuka desktop berbasis Java Swing serta database MySQL. Proyek ini dibuat tanpa menggunakan framework tambahan seperti Spring Boot, Hibernate, atau JavaFX.

### 1. Library Bawaan Java (JDK)

Library bawaan dari Java Development Kit (JDK), sehingga tidak memerlukan instalasi dependency tambahan.

| Library / Package | Fungsi |
|---|---|
| `javax.swing.*` | Membuat antarmuka desktop seperti JFrame, JPanel, JButton, JTable, JTextField, dan JOptionPane. |
| `javax.swing.table.*` | Mengatur dan menampilkan data dalam tabel menggunakan JTable dan DefaultTableModel. |
| `javax.swing.border.*` | Mengatur border atau garis tepi komponen GUI. |
| `java.awt.*` | Mengatur tata letak, warna, font, dan tampilan antarmuka. |
| `java.awt.event.*` | Menangani interaksi pengguna seperti klik tombol dan pemilihan menu. |
| `java.awt.print.*` | Mendukung proses pencetakan dokumen atau bukti transaksi. |
| `java.sql.*` | Mengakses database melalui JDBC dan menjalankan perintah SQL. |
| `java.util.*` | Mengelola struktur data, konfigurasi, dan koleksi objek. |
| `java.time.*` | Mengelola tanggal peminjaman, jatuh tempo, perpanjangan, dan pengembalian. |
| `java.io.*` | Menangani input/output serta membaca file konfigurasi. |
| `java.nio.*` | Mengelola lokasi dan pembacaan file. |
| `java.math.*` | Mendukung perhitungan nominal denda dengan presisi desimal. |
| `java.text.*` | Memformat angka dan nilai mata uang. |

### 2. Library Eksternal

#### MySQL Connector/J

MySQL Connector/J adalah driver JDBC yang digunakan untuk menghubungkan aplikasi Java dengan database MySQL.

- **Nama library:** MySQL Connector/J
- **Contoh file:** `mysql-connector-j-8.4.0.jar`
- **Fungsi:** Mendukung koneksi database dan menjalankan operasi CRUD (Create, Read, Update, Delete).
- **Lokasi penyimpanan:** Folder `lib/`
- **Website resmi:** https://dev.mysql.com/downloads/connector/j/

Library ini harus tersedia saat menjalankan aplikasi. Versi file JAR dapat disesuaikan dengan versi yang digunakan pada komputer.

### 3. Teknologi Pengembangan

| Komponen | Teknologi |
|---|---|
| Bahasa pemrograman | Java |
| Antarmuka desktop | Java Swing dan AWT |
| Database | MySQL |
| Koneksi database | JDBC |
| Editor kode | Visual Studio Code |
| Compiler | Java Compiler (`javac`) |
| Runtime | Java Virtual Machine (JVM) |
| Arsitektur proyek | Model, DAO, UI, Config, dan Util |

### 4. Struktur Package

Proyek menggunakan pemisahan package berdasarkan tanggung jawab masing-masing komponen:

- **`model`** — Merepresentasikan data seperti buku, anggota, peminjaman, booking, dan riwayat transaksi.
- **`dao`** — Menangani akses database MySQL dan operasi CRUD menggunakan JDBC.
- **`ui`** — Menangani tampilan GUI dan interaksi pengguna.
- **`config`** — Mengatur konfigurasi serta koneksi database.
- **`util`** — Menyediakan fungsi pendukung, seperti tampilan nota dan pengaturan antarmuka.

### 5. Kompilasi dan Menjalankan Program

Program dapat dikompilasi dan dijalankan secara manual melalui terminal VS Code tanpa menggunakan Maven ataupun NetBeans.

**Compile program (Windows PowerShell):**

```powershell
New-Item -ItemType Directory -Force out
javac -encoding UTF-8 -d out (Get-ChildItem -Path src -Filter *.java -Recurse).FullName
```

**Jalankan program:**

```powershell
java -cp "out;lib/*" com.unpam.perpustakaan.Main
```

**Catatan:** Sebelum menjalankan aplikasi, pastikan MySQL Server aktif, database sudah dibuat dan diimport (file database ada di folder `db/schema.sql`), file MySQL Connector/J tersedia pada folder `lib/`, dan konfigurasi koneksi sudah sesuai.

### 6. Dependency dan Framework

Aplikasi ini tidak menggunakan Maven, Gradle, Spring Boot, Hibernate, maupun JavaFX.

Seluruh kebutuhan utama disediakan oleh library standar Java (JDK), dengan satu dependency eksternal yaitu **MySQL Connector/J** untuk menghubungkan aplikasi ke MySQL.
