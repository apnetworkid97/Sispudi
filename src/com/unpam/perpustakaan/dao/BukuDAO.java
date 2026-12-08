package com.unpam.perpustakaan.dao;

import com.unpam.perpustakaan.config.DatabaseManager;
import com.unpam.perpustakaan.model.Buku;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BukuDAO {

    public List<Buku> findAll(String keyword) throws SQLException {
        String kw = keyword == null ? "" : keyword.trim();
        boolean hasKw = !kw.isEmpty();
        String sql = hasKw
                ? "SELECT * FROM buku WHERE barcode LIKE ? OR judul LIKE ? OR penulis LIKE ? OR kategori LIKE ? OR isbn LIKE ? ORDER BY id ASC"
                : "SELECT * FROM buku ORDER BY id ASC";
        List<Buku> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasKw) {
                String pattern = "%" + kw + "%";
                for (int i = 1; i <= 5; i++) {
                    ps.setString(i, pattern);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Buku findById(int id) throws SQLException {
        String sql = "SELECT * FROM buku WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Buku findByBarcode(String barcode) throws SQLException {
        String sql = "SELECT * FROM buku WHERE barcode = ? LIMIT 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barcode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Buku findByScanCode(String code) throws SQLException {
        Buku buku = findByBarcode(code);
        if (buku != null) return buku;

        String isbn = code.replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
        if (!isbn.matches("[0-9]{13}|[0-9]{9}[0-9X]")) return null;

        String sql = "SELECT * FROM buku WHERE UPPER(REPLACE(REPLACE(isbn, '-', ''), ' ', '')) = ? LIMIT 2";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Buku hasil = mapRow(rs);
                if (rs.next()) {
                    throw new SQLException("ISBN ini terdaftar untuk beberapa buku. Gunakan barcode inventaris.");
                }
                return hasil;
            }
        }
    }

    public void insert(Buku buku) throws SQLException {
        String sql = """
                INSERT INTO buku (barcode, isbn, judul, penulis, penerbit, tahun_terbit, kategori, lokasi_rak, stok_total, stok_tersedia, harga_ganti)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, buku.getBarcode());
            ps.setString(2, buku.getIsbn());
            ps.setString(3, buku.getJudul());
            ps.setString(4, buku.getPenulis());
            ps.setString(5, buku.getPenerbit());
            ps.setInt(6, buku.getTahunTerbit());
            ps.setString(7, buku.getKategori());
            ps.setString(8, buku.getLokasiRak());
            ps.setInt(9, buku.getStokTotal());
            ps.setInt(10, buku.getStokTersedia());
            ps.setBigDecimal(11, buku.getHargaGanti());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    buku.setId(keys.getInt(1));
                }
            }
        }
    }

    public void updateStok(int bukuId, int stokTotal, int stokTersedia) throws SQLException {
        String sql = "UPDATE buku SET stok_total = ?, stok_tersedia = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stokTotal);
            ps.setInt(2, stokTersedia);
            ps.setInt(3, bukuId);
            ps.executeUpdate();
        }
    }

    private Buku mapRow(ResultSet rs) throws SQLException {
        Buku b = new Buku();
        b.setId(rs.getInt("id"));
        b.setBarcode(rs.getString("barcode"));
        b.setIsbn(rs.getString("isbn"));
        b.setJudul(rs.getString("judul"));
        b.setPenulis(rs.getString("penulis"));
        b.setPenerbit(rs.getString("penerbit"));
        b.setTahunTerbit(rs.getInt("tahun_terbit"));
        b.setKategori(rs.getString("kategori"));
        b.setLokasiRak(rs.getString("lokasi_rak"));
        b.setStokTotal(rs.getInt("stok_total"));
        b.setStokTersedia(rs.getInt("stok_tersedia"));
        b.setHargaGanti(rs.getBigDecimal("harga_ganti"));
        return b;
    }
}
