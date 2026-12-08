package com.unpam.perpustakaan.dao;

import com.unpam.perpustakaan.config.DatabaseManager;
import com.unpam.perpustakaan.model.BookingAntrean;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    public List<BookingAntrean> findAll() throws SQLException {
        String sql = """
                SELECT ba.*, a.kode_anggota, a.nama AS nama_anggota, b.barcode AS barcode_buku, b.judul AS judul_buku
                FROM booking_antrean ba
                JOIN anggota a ON ba.anggota_id = a.id
                JOIN buku b ON ba.buku_id = b.id
                ORDER BY ba.tanggal_booking DESC
                """;
        List<BookingAntrean> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public BookingAntrean createBooking(int anggotaId, int bukuId, String catatan) throws SQLException {
        String kode = "BKG-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String sql = """
                INSERT INTO booking_antrean (kode_booking, anggota_id, buku_id, tanggal_booking, status, catatan)
                VALUES (?, ?, ?, ?, 'MENUNGGU', ?)
                """;
        LocalDateTime now = LocalDateTime.now();
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                try (PreparedStatement stock = conn.prepareStatement("SELECT stok_tersedia FROM buku WHERE id = ? FOR UPDATE")) {
                    stock.setInt(1, bukuId);
                    try (ResultSet rs = stock.executeQuery()) {
                        if (!rs.next() || rs.getInt("stok_tersedia") > 0) {
                            throw new SQLException("Antrean hanya dapat dibuat untuk buku dengan stok habis.");
                        }
                    }
                }
                ps.setString(1, kode);
                ps.setInt(2, anggotaId);
                ps.setInt(3, bukuId);
                ps.setTimestamp(4, Timestamp.valueOf(now));
                ps.setString(5, catatan != null ? catatan : "Antrean stok kosong");
                ps.executeUpdate();
                int id = 0;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        id = keys.getInt(1);
                    }
                }
                RiwayatDAO.insert(conn, "FASE 1", "Booking / Antrean Buku", kode,
                        anggotaId, bukuId, BigDecimal.ZERO, "Booking antrean buku karena stok habis");
                conn.commit();

                BookingAntrean booking = new BookingAntrean();
                booking.setId(id);
                booking.setKodeBooking(kode);
                booking.setAnggotaId(anggotaId);
                booking.setBukuId(bukuId);
                booking.setTanggalBooking(now);
                booking.setStatus("MENUNGGU");
                booking.setCatatan(catatan);
                return booking;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public void updateStatus(int bookingId, String status) throws SQLException {
        String sql = "UPDATE booking_antrean SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, bookingId);
            ps.executeUpdate();
        }
    }

    private BookingAntrean mapRow(ResultSet rs) throws SQLException {
        BookingAntrean ba = new BookingAntrean();
        ba.setId(rs.getInt("id"));
        ba.setKodeBooking(rs.getString("kode_booking"));
        ba.setAnggotaId(rs.getInt("anggota_id"));
        ba.setBukuId(rs.getInt("buku_id"));
        Timestamp ts = rs.getTimestamp("tanggal_booking");
        ba.setTanggalBooking(ts != null ? ts.toLocalDateTime() : LocalDateTime.now());
        ba.setStatus(rs.getString("status"));
        ba.setCatatan(rs.getString("catatan"));
        ba.setKodeAnggota(rs.getString("kode_anggota"));
        ba.setNamaAnggota(rs.getString("nama_anggota"));
        ba.setBarcodeBuku(rs.getString("barcode_buku"));
        ba.setJudulBuku(rs.getString("judul_buku"));
        return ba;
    }
}
