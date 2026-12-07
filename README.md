# Simulasi Sistem Perpustakaan UNPAM (Java Swing Desktop + MySQL)

Aplikasi desktop simulasi pelayanan perpustakaan sesuai 4 fase pada flowchart (**tanpa sistem login / autentikasi**):

1. **Fase 1: Keanggotaan & Pencarian**
   - Decision _Sudah Jadi Anggota?_ (`Belum`: Registrasi Anggota Baru & Verifikasi/Cetak Kartu | `Sudah`: Pilih anggota & masuk katalog tanpa login)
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
   - Decision _Terlambat atau Buku Rusak?_ (`Ya`: Hitung & Bayar Denda Keterlambatan / Ganti Rugi | `Tidak`: Langsung update stok)
   - _Update Status Buku Tersedia di Sistem_ (otomatis menaikkan antrean booking `SIAP_DIAMBIL`) & _Simpan Riwayat Transaksi_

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
