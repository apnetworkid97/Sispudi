package com.unpam.perpustakaan.dao;

import com.unpam.perpustakaan.config.DatabaseManager;
import com.unpam.perpustakaan.model.RiwayatTransaksi;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RiwayatDAO {

    public static void insert(Connection conn, String fase, String jenisAktivitas, String kodeReferensi,
                              Integer anggotaId, Integer bukuId, BigDecimal nominal, String keterangan) throws SQLException {
        String sql = """
                INSERT INTO riwayat_transaksi (waktu, fase, jenis_aktivitas, kode_referensi, anggota_id, buku_id, nominal, keterangan)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(2, fase);
            ps.setString(3, jenisAktivitas);
            ps.setString(4, kodeReferensi != null ? kodeReferensi : "");
            if (anggotaId != null) ps.setInt(5, anggotaId); else ps.setNull(5, Types.INTEGER);
            if (bukuId != null) ps.setInt(6, bukuId); else ps.setNull(6, Types.INTEGER);
            ps.setBigDecimal(7, nominal != null ? nominal : BigDecimal.ZERO);
            ps.setString(8, keterangan != null ? keterangan : "");
            ps.executeUpdate();
        }
    }

    public List<RiwayatTransaksi> findAll(String faseFilter) throws SQLException {
        boolean filter = faseFilter != null && !faseFilter.isBlank() && !"SEMUA".equalsIgnoreCase(faseFilter);
        String sql = """
                SELECT r.*, a.nama AS nama_anggota, b.judul AS judul_buku
                FROM riwayat_transaksi r
                LEFT JOIN anggota a ON r.anggota_id = a.id
                LEFT JOIN buku b ON r.buku_id = b.id
                """ + (filter ? " WHERE r.fase = ? " : "") + " ORDER BY r.id DESC LIMIT 200";

        List<RiwayatTransaksi> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (filter) {
                ps.setString(1, faseFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RiwayatTransaksi r = new RiwayatTransaksi();
                    r.setId(rs.getInt("id"));
                    Timestamp ts = rs.getTimestamp("waktu");
                    r.setWaktu(ts != null ? ts.toLocalDateTime() : LocalDateTime.now());
                    r.setFase(rs.getString("fase"));
                    r.setJenisAktivitas(rs.getString("jenis_aktivitas"));
                    r.setKodeReferensi(rs.getString("kode_referensi"));
                    int aid = rs.getInt("anggota_id");
                    r.setAnggotaId(rs.wasNull() ? null : aid);
                    int bid = rs.getInt("buku_id");
                    r.setBukuId(rs.wasNull() ? null : bid);
                    r.setNominal(rs.getBigDecimal("nominal"));
                    r.setKeterangan(rs.getString("keterangan"));
                    r.setNamaAnggota(rs.getString("nama_anggota"));
                    r.setJudulBuku(rs.getString("judul_buku"));
                    list.add(r);
                }
            }
        }
        return list;
    }
}
