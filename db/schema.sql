CREATE DATABASE IF NOT EXISTS perpustakaan_unpam
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE perpustakaan_unpam;

CREATE TABLE IF NOT EXISTS anggota (
  id INT AUTO_INCREMENT PRIMARY KEY,
  kode_anggota VARCHAR(20) NOT NULL UNIQUE,
  nim_nik VARCHAR(30) NOT NULL,
  nama VARCHAR(100) NOT NULL,
  prodi_unit VARCHAR(80) NOT NULL,
  no_hp VARCHAR(25) NOT NULL,
  email VARCHAR(100) DEFAULT '',
  alamat TEXT,
  status_verifikasi ENUM('TERVERIFIKASI', 'PENDING') NOT NULL DEFAULT 'TERVERIFIKASI',
  tunggakan DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  tanggal_daftar DATE NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS buku (
  id INT AUTO_INCREMENT PRIMARY KEY,
  barcode VARCHAR(30) NOT NULL UNIQUE,
  isbn VARCHAR(30) DEFAULT '',
  judul VARCHAR(200) NOT NULL,
  penulis VARCHAR(120) NOT NULL,
  penerbit VARCHAR(100) DEFAULT '',
  tahun_terbit INT DEFAULT 2024,
  kategori VARCHAR(60) NOT NULL,
  lokasi_rak VARCHAR(50) NOT NULL,
  stok_total INT NOT NULL DEFAULT 1,
  stok_tersedia INT NOT NULL DEFAULT 1,
  harga_ganti DECIMAL(12,2) NOT NULL DEFAULT 75000.00
);

CREATE TABLE IF NOT EXISTS booking_antrean (
  id INT AUTO_INCREMENT PRIMARY KEY,
  kode_booking VARCHAR(25) NOT NULL UNIQUE,
  anggota_id INT NOT NULL,
  buku_id INT NOT NULL,
  tanggal_booking DATETIME NOT NULL,
  status ENUM('MENUNGGU', 'SIAP_DIAMBIL', 'SELESAI', 'DIBATALKAN') NOT NULL DEFAULT 'MENUNGGU',
  catatan VARCHAR(255) DEFAULT '',
  CONSTRAINT fk_booking_anggota FOREIGN KEY (anggota_id) REFERENCES anggota(id) ON DELETE CASCADE,
  CONSTRAINT fk_booking_buku FOREIGN KEY (buku_id) REFERENCES buku(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS peminjaman (
  id INT AUTO_INCREMENT PRIMARY KEY,
  kode_transaksi VARCHAR(25) NOT NULL UNIQUE,
  anggota_id INT NOT NULL,
  buku_id INT NOT NULL,
  tanggal_pinjam DATE NOT NULL,
  tanggal_jatuh_tempo DATE NOT NULL,
  tanggal_kembali DATE NULL,
  jumlah_perpanjangan INT NOT NULL DEFAULT 0,
  biaya_sewa_perpanjangan DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  kondisi_kembali ENUM('BAIK', 'RUSAK_RINGAN', 'RUSAK_BERAT', 'HILANG') NULL,
  hari_terlambat INT NOT NULL DEFAULT 0,
  denda_keterlambatan DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  denda_kerusakan DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  total_denda DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  status_denda ENUM('TIDAK_ADA', 'BELUM_BAYAR', 'LUNAS') NOT NULL DEFAULT 'TIDAK_ADA',
  status ENUM('DIPINJAM', 'DIKEMBALIKAN') NOT NULL DEFAULT 'DIPINJAM',
  catatan TEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_pinjam_anggota FOREIGN KEY (anggota_id) REFERENCES anggota(id) ON DELETE CASCADE,
  CONSTRAINT fk_pinjam_buku FOREIGN KEY (buku_id) REFERENCES buku(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS riwayat_transaksi (
  id INT AUTO_INCREMENT PRIMARY KEY,
  waktu DATETIME NOT NULL,
  fase VARCHAR(30) NOT NULL,
  jenis_aktivitas VARCHAR(80) NOT NULL,
  kode_referensi VARCHAR(30) DEFAULT '',
  anggota_id INT NULL,
  buku_id INT NULL,
  nominal DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  keterangan TEXT,
  CONSTRAINT fk_riwayat_anggota FOREIGN KEY (anggota_id) REFERENCES anggota(id) ON DELETE SET NULL,
  CONSTRAINT fk_riwayat_buku FOREIGN KEY (buku_id) REFERENCES buku(id) ON DELETE SET NULL
);

INSERT IGNORE INTO anggota (id, kode_anggota, nim_nik, nama, prodi_unit, no_hp, email, alamat, status_verifikasi, tunggakan, tanggal_daftar) VALUES
(1, 'ANG-2026-001', '221011400101', 'Ahmad Fauzi', 'Teknik Informatika', '081234567890', 'ahmad.fauzi@unpam.ac.id', 'Jl. Surya Kencana No. 1, Pamulang', 'TERVERIFIKASI', 0.00, DATE_SUB(CURDATE(), INTERVAL 60 DAY)),
(2, 'ANG-2026-002', '221011400205', 'Siti Rahmawati', 'Sistem Informasi', '081298765432', 'siti.rahma@unpam.ac.id', 'Jl. Pajajaran No. 14, Pamulang', 'TERVERIFIKASI', 0.00, DATE_SUB(CURDATE(), INTERVAL 45 DAY)),
(3, 'ANG-2026-003', '221010500312', 'Budi Santoso', 'Manajemen', '085611223344', 'budi.santoso@unpam.ac.id', 'Jl. Puspitek Raya No. 8, Serpong', 'TERVERIFIKASI', 10000.00, DATE_SUB(CURDATE(), INTERVAL 30 DAY)),
(4, 'ANG-2026-004', '231011400418', 'Dewi Lestari', 'Teknik Informatika', '087755443322', 'dewi.lestari@unpam.ac.id', 'Jl. RE Martadinata No. 22, Ciputat', 'TERVERIFIKASI', 0.00, DATE_SUB(CURDATE(), INTERVAL 15 DAY));

INSERT IGNORE INTO buku (id, barcode, isbn, judul, penulis, penerbit, tahun_terbit, kategori, lokasi_rak, stok_total, stok_tersedia, harga_ganti) VALUES
(1, 'BK-001', '978-602-04-8912-1', 'Pemrograman Berorientasi Objek dengan Java', 'Budi Raharjo', 'Informatika Bandung', 2023, 'Pemrograman', 'Rak A-01', 4, 3, 95000.00),
(2, 'BK-002', '978-623-01-1234-5', 'Sistem Basis Data & MySQL Modern', 'Abdul Kadir', 'Andi Publisher', 2024, 'Basis Data', 'Rak A-02', 3, 2, 110000.00),
(3, 'BK-003', '978-602-87-5611-2', 'Rekayasa Perangkat Lunak Terstruktur', 'Rosa A.S. & M. Shalahuddin', 'Modula', 2022, 'RPL', 'Rak B-01', 1, 0, 85000.00),
(4, 'BK-004', '978-623-00-4455-8', 'Algoritma & Struktur Data Lengkap', 'Rinaldi Munir', 'Informatika Bandung', 2023, 'Algoritma', 'Rak A-03', 3, 3, 90000.00),
(5, 'BK-005', '978-602-62-3310-4', 'Jaringan Komputer & Keamanan Siber', 'Onno W. Purbo', 'Andi Publisher', 2024, 'Jaringan', 'Rak C-01', 2, 2, 105000.00),
(6, 'BK-006', '978-623-15-9901-7', 'Metodologi Penelitian Ilmu Komputer', 'Sugiyono', 'Alfabeta', 2023, 'Metodologi', 'Rak D-02', 2, 1, 80000.00);

INSERT IGNORE INTO peminjaman (id, kode_transaksi, anggota_id, buku_id, tanggal_pinjam, tanggal_jatuh_tempo, tanggal_kembali, jumlah_perpanjangan, biaya_sewa_perpanjangan, kondisi_kembali, hari_terlambat, denda_keterlambatan, denda_kerusakan, total_denda, status_denda, status, catatan) VALUES
(1, 'PJM-2026-0001', 1, 1, DATE_SUB(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 2 DAY), NULL, 0, 0.00, NULL, 0, 0.00, 0.00, 0.00, 'TIDAK_ADA', 'DIPINJAM', 'Peminjaman aktif simulasi (mendekati jatuh tempo)'),
(2, 'PJM-2026-0002', 2, 3, DATE_SUB(CURDATE(), INTERVAL 10 DAY), DATE_SUB(CURDATE(), INTERVAL 3 DAY), NULL, 0, 0.00, NULL, 0, 0.00, 0.00, 0.00, 'TIDAK_ADA', 'DIPINJAM', 'Peminjaman aktif simulasi (terlambat 3 hari, stok BK-003 habis)'),
(3, 'PJM-2026-0003', 4, 2, DATE_SUB(CURDATE(), INTERVAL 6 DAY), DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, 0, 0.00, NULL, 0, 0.00, 0.00, 0.00, 'TIDAK_ADA', 'DIPINJAM', 'Peminjaman aktif simulasi'),
(4, 'PJM-2026-0004', 2, 6, DATE_SUB(CURDATE(), INTERVAL 4 DAY), DATE_ADD(CURDATE(), INTERVAL 3 DAY), NULL, 0, 0.00, NULL, 0, 0.00, 0.00, 0.00, 'TIDAK_ADA', 'DIPINJAM', 'Peminjaman aktif simulasi');

INSERT IGNORE INTO riwayat_transaksi (id, waktu, fase, jenis_aktivitas, kode_referensi, anggota_id, buku_id, nominal, keterangan) VALUES
(1, NOW(), 'FASE 1', 'Verifikasi Anggota', 'ANG-2026-001', 1, NULL, 0.00, 'Data simulasi awal anggota terverifikasi'),
(2, NOW(), 'FASE 2', 'Peminjaman Buku', 'PJM-2026-0001', 1, 1, 0.00, 'Pinjam buku Pemrograman Berorientasi Objek dengan Java'),
(3, NOW(), 'FASE 2', 'Peminjaman Buku', 'PJM-2026-0002', 2, 3, 0.00, 'Pinjam buku Rekayasa Perangkat Lunak Terstruktur');

/* Data dummy tambahan untuk latihan katalog, sirkulasi, dan ekspor Excel. */
START TRANSACTION;

INSERT INTO anggota (kode_anggota, nim_nik, nama, prodi_unit, no_hp, email, status_verifikasi, tanggal_daftar) VALUES
('SIM-ANG-001', '202600000101', 'Alya Pramesti', 'Teknik Informatika', '08000000101', 'alya@example.test', 'TERVERIFIKASI', CURDATE() - INTERVAL 30 DAY),
('SIM-ANG-002', '202600000102', 'Bagas Wiratama', 'Sistem Informasi', '08000000102', 'bagas@example.test', 'TERVERIFIKASI', CURDATE() - INTERVAL 30 DAY),
('SIM-ANG-003', '202600000103', 'Citra Maheswari', 'Manajemen', '08000000103', 'citra@example.test', 'TERVERIFIKASI', CURDATE() - INTERVAL 25 DAY),
('SIM-ANG-004', '202600000104', 'Damar Saputra', 'Akuntansi', '08000000104', 'damar@example.test', 'TERVERIFIKASI', CURDATE() - INTERVAL 20 DAY),
('SIM-ANG-005', '202600000105', 'Elin Maharani', 'Ilmu Komunikasi', '08000000105', 'elin@example.test', 'PENDING', CURDATE() - INTERVAL 1 DAY)
ON DUPLICATE KEY UPDATE kode_anggota = anggota.kode_anggota;

INSERT INTO buku (barcode, judul, penulis, penerbit, tahun_terbit, kategori, lokasi_rak, stok_total, stok_tersedia, harga_ganti) VALUES
('SIM-BK-001', 'Latihan Java untuk Aplikasi Desktop', 'Maya Pradipta', 'Penerbit Simulasi', 2024, 'Pemrograman', 'Rak A-04', 1, 0, 90000.00),
('SIM-BK-002', 'Praktik Basis Data Relasional', 'Raka Adinata', 'Penerbit Simulasi', 2025, 'Basis Data', 'Rak A-05', 3, 1, 100000.00),
('SIM-BK-003', 'Dasar Analisis Sistem Informasi', 'Nara Kusuma', 'Penerbit Simulasi', 2023, 'Sistem Informasi', 'Rak B-02', 2, 1, 85000.00),
('SIM-BK-004', 'Pengantar Manajemen Proyek', 'Wira Anugerah', 'Penerbit Simulasi', 2024, 'Manajemen', 'Rak D-03', 2, 2, 80000.00)
ON DUPLICATE KEY UPDATE barcode = buku.barcode;

INSERT INTO peminjaman (
  kode_transaksi, anggota_id, buku_id, tanggal_pinjam, tanggal_jatuh_tempo, tanggal_kembali,
  jumlah_perpanjangan, biaya_sewa_perpanjangan, kondisi_kembali, hari_terlambat,
  denda_keterlambatan, denda_kerusakan, total_denda, status_denda, status, catatan
)
SELECT contoh.kode, a.id, b.id,
       DATE_ADD(CURDATE(), INTERVAL contoh.hari_pinjam DAY),
       DATE_ADD(CURDATE(), INTERVAL contoh.hari_tempo DAY),
       DATE_ADD(CURDATE(), INTERVAL contoh.hari_kembali DAY),
       contoh.perpanjangan, contoh.biaya_sewa, contoh.kondisi, contoh.telat,
       contoh.denda_telat, contoh.denda_rusak, contoh.denda_telat + contoh.denda_rusak,
       contoh.status_denda, contoh.status_pinjam, contoh.catatan
FROM (
  SELECT 'SIM-PJM-001' AS kode, 'SIM-ANG-001' AS anggota, 'SIM-BK-001' AS buku,
         -10 AS hari_pinjam, -3 AS hari_tempo, NULL AS hari_kembali,
         0 AS perpanjangan, 0.00 AS biaya_sewa, NULL AS kondisi, 0 AS telat,
         0.00 AS denda_telat, 0.00 AS denda_rusak, 'TIDAK_ADA' AS status_denda,
         'DIPINJAM' AS status_pinjam, 'Pinjaman aktif yang sudah lewat jatuh tempo' AS catatan
  UNION ALL SELECT 'SIM-PJM-002', 'SIM-ANG-002', 'SIM-BK-002', -6, 1, NULL,
         0, 0.00, NULL, 0, 0.00, 0.00, 'TIDAK_ADA', 'DIPINJAM', 'Pinjaman mendekati jatuh tempo'
  UNION ALL SELECT 'SIM-PJM-003', 'SIM-ANG-003', 'SIM-BK-003', -9, 5, NULL,
         1, 5000.00, NULL, 0, 0.00, 0.00, 'TIDAK_ADA', 'DIPINJAM', 'Sudah diperpanjang satu kali dengan biaya sewa'
  UNION ALL SELECT 'SIM-PJM-004', 'SIM-ANG-004', 'SIM-BK-002', 0, 7, NULL,
         0, 0.00, NULL, 0, 0.00, 0.00, 'TIDAK_ADA', 'DIPINJAM', 'Eksemplar kedua untuk latihan memilih transaksi'
  UNION ALL SELECT 'SIM-PJM-005', 'SIM-ANG-002', 'SIM-BK-004', -16, -9, -7,
         0, 0.00, 'RUSAK_RINGAN', 2, 4000.00, 20000.00, 'LUNAS', 'DIKEMBALIKAN', 'Pengembalian terlambat dengan denda yang sudah lunas'
) AS contoh
JOIN anggota a ON a.kode_anggota = contoh.anggota
JOIN buku b ON b.barcode = contoh.buku
ON DUPLICATE KEY UPDATE kode_transaksi = peminjaman.kode_transaksi;

INSERT INTO booking_antrean (kode_booking, anggota_id, buku_id, tanggal_booking, status, catatan)
SELECT contoh.kode, a.id, b.id, TIMESTAMP(CURDATE() - INTERVAL contoh.hari_lalu DAY, '10:00:00'),
       'MENUNGGU', 'Antrean simulasi karena stok buku habis'
FROM (
  SELECT 'SIM-BKG-001' AS kode, 'SIM-ANG-002' AS anggota, 4 AS hari_lalu
  UNION ALL SELECT 'SIM-BKG-002', 'SIM-ANG-004', 2
) AS contoh
JOIN anggota a ON a.kode_anggota = contoh.anggota
JOIN buku b ON b.barcode = 'SIM-BK-001'
ON DUPLICATE KEY UPDATE kode_booking = booking_antrean.kode_booking;

INSERT INTO riwayat_transaksi (waktu, fase, jenis_aktivitas, kode_referensi, anggota_id, buku_id, nominal, keterangan)
SELECT aktivitas.waktu, aktivitas.fase, aktivitas.jenis, aktivitas.kode, aktivitas.anggota_id,
       aktivitas.buku_id, aktivitas.nominal, aktivitas.keterangan
FROM (
  SELECT TIMESTAMP(p.tanggal_pinjam, '09:00:00') AS waktu, 'FASE 2' AS fase,
         'Peminjaman Buku' AS jenis, p.kode_transaksi AS kode, p.anggota_id, p.buku_id,
         0.00 AS nominal, 'Pencatatan peminjaman simulasi' AS keterangan
  FROM peminjaman p
  WHERE p.kode_transaksi IN ('SIM-PJM-001', 'SIM-PJM-002', 'SIM-PJM-003', 'SIM-PJM-004', 'SIM-PJM-005')
  UNION ALL
  SELECT b.tanggal_booking, 'FASE 1', 'Booking / Antrean Buku', b.kode_booking, b.anggota_id, b.buku_id,
         0.00, 'Booking antrean karena stok habis'
  FROM booking_antrean b
  WHERE b.kode_booking IN ('SIM-BKG-001', 'SIM-BKG-002')
  UNION ALL
  SELECT TIMESTAMP(p.tanggal_pinjam + INTERVAL 6 DAY, '11:00:00'), 'FASE 3', 'Perpanjangan Pinjam & Bayar Sewa Tempo Baru',
         p.kode_transaksi, p.anggota_id, p.buku_id, 5000.00, 'Perpanjangan pertama dengan pembayaran sewa'
  FROM peminjaman p
  WHERE p.kode_transaksi = 'SIM-PJM-003'
  UNION ALL
  SELECT TIMESTAMP(p.tanggal_kembali, '14:00:00'), 'FASE 4', 'Pengembalian & Denda',
         p.kode_transaksi, p.anggota_id, p.buku_id, 24000.00, 'Terlambat dua hari dan rusak ringan. Denda lunas.'
  FROM peminjaman p
  WHERE p.kode_transaksi = 'SIM-PJM-005'
) AS aktivitas
WHERE NOT EXISTS (
  SELECT 1 FROM riwayat_transaksi r
  WHERE r.kode_referensi = aktivitas.kode AND r.fase = aktivitas.fase AND r.jenis_aktivitas = aktivitas.jenis
);

COMMIT;
