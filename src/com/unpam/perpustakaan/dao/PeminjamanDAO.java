package com.unpam.perpustakaan.dao;

import com.unpam.perpustakaan.config.DatabaseManager;
import com.unpam.perpustakaan.model.Peminjaman;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class PeminjamanDAO {
    public static final int MAX_PINJAMAN_AKTIF = 3;
    public static final int MAX_PERPANJANGAN = 2;

    public List<Peminjaman> findAll(String statusFilter) throws SQLException {
        boolean filter = statusFilter != null && !statusFilter.isBlank() && !"SEMUA".equalsIgnoreCase(statusFilter);
        String sql = """
                SELECT p.*, a.kode_anggota, a.nama AS nama_anggota, b.barcode AS barcode_buku, b.judul AS judul_buku, b.harga_ganti
                FROM peminjaman p
                JOIN anggota a ON p.anggota_id = a.id
                JOIN buku b ON p.buku_id = b.id
                """ + (filter ? " WHERE p.status = ? " : "") + " ORDER BY p.id DESC";

        List<Peminjaman> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filter) {
                ps.setString(1, statusFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Peminjaman findActiveByBarcode(String barcode) throws SQLException {
        String sql = """
                SELECT p.*, a.kode_anggota, a.nama AS nama_anggota, b.barcode AS barcode_buku, b.judul AS judul_buku, b.harga_ganti
                FROM peminjaman p
                JOIN anggota a ON p.anggota_id = a.id
                JOIN buku b ON p.buku_id = b.id
                WHERE b.barcode = ? AND p.status = 'DIPINJAM'
                ORDER BY p.id ASC
                LIMIT 1
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barcode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public int countActiveLoansByAnggota(int anggotaId) throws SQLException {
        try (Connection conn = DatabaseManager.getConnection()) {
            return countActiveLoans(conn, anggotaId, null);
        }
    }

    public int countOverdueLoansByAnggota(int anggotaId, LocalDate simDate) throws SQLException {
        try (Connection conn = DatabaseManager.getConnection()) {
            return countActiveLoans(conn, anggotaId, simDate);
        }
    }

    private int countActiveLoans(Connection conn, int anggotaId, LocalDate overdueAt) throws SQLException {
        String sql = "SELECT COUNT(*) FROM peminjaman WHERE anggota_id = ? AND status = 'DIPINJAM'";
        if (overdueAt != null) sql += " AND tanggal_jatuh_tempo < ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, anggotaId);
            if (overdueAt != null) ps.setDate(2, Date.valueOf(overdueAt));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Fase 2: Input Transaksi Peminjaman & Tentukan Tanggal Jatuh Tempo.
     */
    public Peminjaman createLoan(int anggotaId, int bukuId, LocalDate tglPinjam, LocalDate tglJatuhTempo, String catatan) throws SQLException {
        String kode = "PJM-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String checkStockSql = "SELECT stok_tersedia FROM buku WHERE id = ? FOR UPDATE";
        String decStockSql = "UPDATE buku SET stok_tersedia = stok_tersedia - 1 WHERE id = ? AND stok_tersedia > 0";
        String insertSql = """
                INSERT INTO peminjaman (kode_transaksi, anggota_id, buku_id, tanggal_pinjam, tanggal_jatuh_tempo, status_denda, status, catatan)
                VALUES (?, ?, ?, ?, ?, 'TIDAK_ADA', 'DIPINJAM', ?)
                """;
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                validateBorrower(conn, anggotaId, tglPinjam);
                try (PreparedStatement checkPs = conn.prepareStatement(checkStockSql)) {
                    checkPs.setInt(1, bukuId);
                    try (ResultSet rs = checkPs.executeQuery()) {
                        if (!rs.next() || rs.getInt("stok_tersedia") <= 0) {
                            throw new SQLException("Stok buku tersedia sudah habis.");
                        }
                    }
                }
                try (PreparedStatement decPs = conn.prepareStatement(decStockSql)) {
                    decPs.setInt(1, bukuId);
                    if (decPs.executeUpdate() == 0) {
                        throw new SQLException("Gagal mengurangi stok buku.");
                    }
                }
                int id = 0;
                try (PreparedStatement insPs = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    insPs.setString(1, kode);
                    insPs.setInt(2, anggotaId);
                    insPs.setInt(3, bukuId);
                    insPs.setDate(4, Date.valueOf(tglPinjam));
                    insPs.setDate(5, Date.valueOf(tglJatuhTempo));
                    insPs.setString(6, catatan != null ? catatan : "");
                    insPs.executeUpdate();
                    try (ResultSet keys = insPs.getGeneratedKeys()) {
                        if (keys.next()) {
                            id = keys.getInt(1);
                        }
                    }
                }
                RiwayatDAO.insert(conn, "FASE 2", "Peminjaman Buku", kode,
                        anggotaId, bukuId, BigDecimal.ZERO,
                        "Pinjam buku s.d. " + tglJatuhTempo);
                conn.commit();

                return findById(id);
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    private void validateBorrower(Connection conn, int anggotaId, LocalDate tglPinjam) throws SQLException {
        String sql = "SELECT status_verifikasi, tunggakan FROM anggota WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, anggotaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !"TERVERIFIKASI".equals(rs.getString("status_verifikasi"))) {
                    throw new SQLException("Anggota harus terverifikasi.");
                }
                if (rs.getBigDecimal("tunggakan").signum() > 0) {
                    throw new SQLException("Anggota masih memiliki tunggakan.");
                }
            }
        }
        if (countActiveLoans(conn, anggotaId, tglPinjam) > 0) {
            throw new SQLException("Anggota masih memiliki pinjaman yang lewat jatuh tempo.");
        }
        if (countActiveLoans(conn, anggotaId, null) >= MAX_PINJAMAN_AKTIF) {
            throw new SQLException("Batas pinjaman aktif sudah tercapai.");
        }
    }

    /**
     * Fase 3: Validasi & Update Tanggal Jatuh Tempo Baru (+ Konfirmasi & Bayar Tempo Baru jika ada sewa).
     */
    public Peminjaman extendLoan(int peminjamanId, LocalDate jatuhTempoBaru, BigDecimal biayaSewa) throws SQLException {
        String updateSql = """
                UPDATE peminjaman
                SET tanggal_jatuh_tempo = ?,
                    jumlah_perpanjangan = jumlah_perpanjangan + 1,
                    biaya_sewa_perpanjangan = biaya_sewa_perpanjangan + ?
                WHERE id = ? AND status = 'DIPINJAM' AND jumlah_perpanjangan = ?
                """;
        BigDecimal fee = biayaSewa != null ? biayaSewa : BigDecimal.ZERO;
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Peminjaman current = findById(peminjamanId);
                if (current == null || !"DIPINJAM".equals(current.getStatus())) {
                    throw new SQLException("Transaksi peminjaman aktif tidak ditemukan.");
                }
                if (current.getJumlahPerpanjangan() >= MAX_PERPANJANGAN
                        || !jatuhTempoBaru.isAfter(current.getTanggalJatuhTempo())) {
                    throw new SQLException("Batas perpanjangan tercapai atau jatuh tempo baru sudah berubah.");
                }
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setDate(1, Date.valueOf(jatuhTempoBaru));
                    ps.setBigDecimal(2, fee);
                    ps.setInt(3, peminjamanId);
                    ps.setInt(4, current.getJumlahPerpanjangan());
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Data pinjaman berubah. Muat ulang sebelum memperpanjang.");
                    }
                }
                String aktivitas = fee.compareTo(BigDecimal.ZERO) > 0
                        ? "Perpanjangan Pinjam & Bayar Sewa Tempo Baru"
                        : "Perpanjangan Pinjam (Tanpa Biaya Sewa)";
                RiwayatDAO.insert(conn, "FASE 3", aktivitas, current.getKodeTransaksi(),
                        current.getAnggotaId(), current.getBukuId(), fee,
                        "Jatuh tempo baru: " + jatuhTempoBaru);
                conn.commit();
                return findById(peminjamanId);
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Fase 4: Pengembalian, Perhitungan Denda/Ganti Rugi, Update Status Buku Tersedia, dan Cek Antrean Booking.
     * @return Kode booking teratas yang statusnya naik menjadi SIAP_DIAMBIL, atau null jika tidak ada antrean.
     */
    public String returnLoan(int peminjamanId, LocalDate tglKembali, String kondisi,
                             int hariTerlambat, BigDecimal dendaTelat, BigDecimal dendaRusak,
                             boolean bayarLunasSekarang, String catatan) throws SQLException {
        BigDecimal totalDenda = dendaTelat.add(dendaRusak);
        String statusDenda;
        if (totalDenda.compareTo(BigDecimal.ZERO) <= 0) {
            statusDenda = "TIDAK_ADA";
        } else {
            statusDenda = bayarLunasSekarang ? "LUNAS" : "BELUM_BAYAR";
        }

        String updateLoanSql = """
                UPDATE peminjaman
                SET tanggal_kembali = ?,
                    kondisi_kembali = ?,
                    hari_terlambat = ?,
                    denda_keterlambatan = ?,
                    denda_kerusakan = ?,
                    total_denda = ?,
                    status_denda = ?,
                    status = 'DIKEMBALIKAN',
                    catatan = ?
                WHERE id = ? AND status = 'DIPINJAM' AND tanggal_jatuh_tempo = ?
                """;
        String restoreStockSql = "UPDATE buku SET stok_tersedia = LEAST(stok_total, stok_tersedia + 1) WHERE id = ?";
        String reduceTotalIfLostSql = "UPDATE buku SET stok_total = GREATEST(0, stok_total - 1) WHERE id = ?";
        String addTunggakanSql = "UPDATE anggota SET tunggakan = tunggakan + ? WHERE id = ?";
        String nextQueueSql = "SELECT id, kode_booking FROM booking_antrean WHERE buku_id = ? AND status = 'MENUNGGU' ORDER BY tanggal_booking ASC LIMIT 1";
        String markReadySql = "UPDATE booking_antrean SET status = 'SIAP_DIAMBIL' WHERE id = ?";

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Peminjaman current = findById(peminjamanId);
                if (current == null || !"DIPINJAM".equals(current.getStatus())) {
                    throw new SQLException("Transaksi peminjaman aktif tidak ditemukan.");
                }
                if (tglKembali.isBefore(current.getTanggalPinjam())) {
                    throw new SQLException("Tanggal kembali mendahului tanggal pinjam.");
                }
                if (hariTerlambat != Math.max(0, ChronoUnit.DAYS.between(current.getTanggalJatuhTempo(), tglKembali))) {
                    throw new SQLException("Jatuh tempo berubah. Muat ulang untuk menghitung denda.");
                }

                try (PreparedStatement ps = conn.prepareStatement(updateLoanSql)) {
                    ps.setDate(1, Date.valueOf(tglKembali));
                    ps.setString(2, kondisi);
                    ps.setInt(3, hariTerlambat);
                    ps.setBigDecimal(4, dendaTelat);
                    ps.setBigDecimal(5, dendaRusak);
                    ps.setBigDecimal(6, totalDenda);
                    ps.setString(7, statusDenda);
                    ps.setString(8, catatan != null ? catatan : "");
                    ps.setInt(9, peminjamanId);
                    ps.setDate(10, Date.valueOf(current.getTanggalJatuhTempo()));
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Data pinjaman berubah. Muat ulang sebelum mengembalikan buku.");
                    }
                }

                if ("HILANG".equalsIgnoreCase(kondisi)) {
                    try (PreparedStatement ps = conn.prepareStatement(reduceTotalIfLostSql)) {
                        ps.setInt(1, current.getBukuId());
                        ps.executeUpdate();
                    }
                } else {
                    try (PreparedStatement ps = conn.prepareStatement(restoreStockSql)) {
                        ps.setInt(1, current.getBukuId());
                        ps.executeUpdate();
                    }
                }

                if (totalDenda.compareTo(BigDecimal.ZERO) > 0 && !bayarLunasSekarang) {
                    try (PreparedStatement ps = conn.prepareStatement(addTunggakanSql)) {
                        ps.setBigDecimal(1, totalDenda);
                        ps.setInt(2, current.getAnggotaId());
                        ps.executeUpdate();
                    }
                }

                String readyBookingCode = null;
                if (!"HILANG".equalsIgnoreCase(kondisi)) {
                    try (PreparedStatement qPs = conn.prepareStatement(nextQueueSql)) {
                        qPs.setInt(1, current.getBukuId());
                        try (ResultSet rs = qPs.executeQuery()) {
                            if (rs.next()) {
                                int bookingId = rs.getInt("id");
                                readyBookingCode = rs.getString("kode_booking");
                                try (PreparedStatement uPs = conn.prepareStatement(markReadySql)) {
                                    uPs.setInt(1, bookingId);
                                    uPs.executeUpdate();
                                }
                            }
                        }
                    }
                }

                String ket = String.format("Pengembalian (%s), telat %d hari, status denda: %s",
                        kondisi, hariTerlambat, statusDenda);
                RiwayatDAO.insert(conn, "FASE 4", "Pengembalian & Denda", current.getKodeTransaksi(),
                        current.getAnggotaId(), current.getBukuId(),
                        bayarLunasSekarang ? totalDenda : BigDecimal.ZERO, ket);

                conn.commit();
                return readyBookingCode;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public Peminjaman findById(int id) throws SQLException {
        String sql = """
                SELECT p.*, a.kode_anggota, a.nama AS nama_anggota, b.barcode AS barcode_buku, b.judul AS judul_buku, b.harga_ganti
                FROM peminjaman p
                JOIN anggota a ON p.anggota_id = a.id
                JOIN buku b ON p.buku_id = b.id
                WHERE p.id = ?
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    private Peminjaman mapRow(ResultSet rs) throws SQLException {
        Peminjaman p = new Peminjaman();
        p.setId(rs.getInt("id"));
        p.setKodeTransaksi(rs.getString("kode_transaksi"));
        p.setAnggotaId(rs.getInt("anggota_id"));
        p.setBukuId(rs.getInt("buku_id"));
        Date tPinjam = rs.getDate("tanggal_pinjam");
        Date tTempo = rs.getDate("tanggal_jatuh_tempo");
        Date tKembali = rs.getDate("tanggal_kembali");
        p.setTanggalPinjam(tPinjam != null ? tPinjam.toLocalDate() : null);
        p.setTanggalJatuhTempo(tTempo != null ? tTempo.toLocalDate() : null);
        p.setTanggalKembali(tKembali != null ? tKembali.toLocalDate() : null);
        p.setJumlahPerpanjangan(rs.getInt("jumlah_perpanjangan"));
        p.setBiayaSewaPerpanjangan(rs.getBigDecimal("biaya_sewa_perpanjangan"));
        p.setKondisiKembali(rs.getString("kondisi_kembali"));
        p.setHariTerlambat(rs.getInt("hari_terlambat"));
        p.setDendaKeterlambatan(rs.getBigDecimal("denda_keterlambatan"));
        p.setDendaKerusakan(rs.getBigDecimal("denda_kerusakan"));
        p.setTotalDenda(rs.getBigDecimal("total_denda"));
        p.setStatusDenda(rs.getString("status_denda"));
        p.setStatus(rs.getString("status"));
        p.setCatatan(rs.getString("catatan"));
        p.setKodeAnggota(rs.getString("kode_anggota"));
        p.setNamaAnggota(rs.getString("nama_anggota"));
        p.setBarcodeBuku(rs.getString("barcode_buku"));
        p.setJudulBuku(rs.getString("judul_buku"));
        p.setHargaGantiBuku(rs.getBigDecimal("harga_ganti"));
        return p;
    }
}
