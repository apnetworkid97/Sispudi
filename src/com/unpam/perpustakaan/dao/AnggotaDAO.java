package com.unpam.perpustakaan.dao;

import com.unpam.perpustakaan.config.DatabaseManager;
import com.unpam.perpustakaan.model.Anggota;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AnggotaDAO {

    public List<Anggota> findAll() throws SQLException {
        String sql = "SELECT * FROM anggota ORDER BY id DESC";
        List<Anggota> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Anggota findById(int id) throws SQLException {
        String sql = "SELECT * FROM anggota WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Anggota findByKodeOrNim(String query) throws SQLException {
        String sql = "SELECT * FROM anggota WHERE kode_anggota = ? OR nim_nik = ? LIMIT 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, query.trim());
            ps.setString(2, query.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public String generateNextKode() throws SQLException {
        String sql = "SELECT COUNT(*) + 1 AS next_num FROM anggota";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int nextNum = rs.next() ? rs.getInt("next_num") : 1;
            int year = LocalDate.now().getYear();
            String candidate = String.format("ANG-%d-%03d", year, nextNum);
            while (findByKodeOrNim(candidate) != null) {
                nextNum++;
                candidate = String.format("ANG-%d-%03d", year, nextNum);
            }
            return candidate;
        }
    }

    public Anggota insertAndVerify(Anggota anggota) throws SQLException {
        if (anggota.getKodeAnggota() == null || anggota.getKodeAnggota().isBlank()) {
            anggota.setKodeAnggota(generateNextKode());
        }
        if (anggota.getTanggalDaftar() == null) {
            anggota.setTanggalDaftar(LocalDate.now());
        }
        if (anggota.getStatusVerifikasi() == null || anggota.getStatusVerifikasi().isBlank()) {
            anggota.setStatusVerifikasi("TERVERIFIKASI");
        }

        String sql = """
                INSERT INTO anggota (kode_anggota, nim_nik, nama, prodi_unit, no_hp, email, alamat, status_verifikasi, tunggakan, tanggal_daftar)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, anggota.getKodeAnggota());
                ps.setString(2, anggota.getNimNik());
                ps.setString(3, anggota.getNama());
                ps.setString(4, anggota.getProdiUnit());
                ps.setString(5, anggota.getNoHp());
                ps.setString(6, anggota.getEmail() != null ? anggota.getEmail() : "");
                ps.setString(7, anggota.getAlamat() != null ? anggota.getAlamat() : "");
                ps.setString(8, anggota.getStatusVerifikasi());
                ps.setBigDecimal(9, anggota.getTunggakan());
                ps.setDate(10, Date.valueOf(anggota.getTanggalDaftar()));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        anggota.setId(keys.getInt(1));
                    }
                }
                RiwayatDAO.insert(conn, "FASE 1", "Registrasi & Verifikasi Anggota",
                        anggota.getKodeAnggota(), anggota.getId(), null, BigDecimal.ZERO,
                        "Registrasi anggota baru & cetak kartu: " + anggota.getNama());
                conn.commit();
                return anggota;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public void lunasiTunggakan(int anggotaId, BigDecimal nominalBayar) throws SQLException {
        String updateSql = "UPDATE anggota SET tunggakan = 0.00 WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setInt(1, anggotaId);
                ps.executeUpdate();
                Anggota a = findById(anggotaId);
                String kode = a != null ? a.getKodeAnggota() : ("ID-" + anggotaId);
                String nama = a != null ? a.getNama() : "";
                RiwayatDAO.insert(conn, "FASE 2", "Pelunasan Tunggakan", kode, anggotaId, null,
                        nominalBayar, "Penyelesaian tunggakan anggota: " + nama);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    private Anggota mapRow(ResultSet rs) throws SQLException {
        Anggota a = new Anggota();
        a.setId(rs.getInt("id"));
        a.setKodeAnggota(rs.getString("kode_anggota"));
        a.setNimNik(rs.getString("nim_nik"));
        a.setNama(rs.getString("nama"));
        a.setProdiUnit(rs.getString("prodi_unit"));
        a.setNoHp(rs.getString("no_hp"));
        a.setEmail(rs.getString("email"));
        a.setAlamat(rs.getString("alamat"));
        a.setStatusVerifikasi(rs.getString("status_verifikasi"));
        a.setTunggakan(rs.getBigDecimal("tunggakan"));
        Date tgl = rs.getDate("tanggal_daftar");
        a.setTanggalDaftar(tgl != null ? tgl.toLocalDate() : LocalDate.now());
        return a;
    }
}
