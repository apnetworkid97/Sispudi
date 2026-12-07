package com.unpam.perpustakaan.model;

import java.math.BigDecimal;

public class Buku {
    private int id;
    private String barcode;
    private String isbn;
    private String judul;
    private String penulis;
    private String penerbit;
    private int tahunTerbit;
    private String kategori;
    private String lokasiRak;
    private int stokTotal;
    private int stokTersedia;
    private BigDecimal hargaGanti;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }

    public String getJudul() { return judul; }
    public void setJudul(String judul) { this.judul = judul; }

    public String getPenulis() { return penulis; }
    public void setPenulis(String penulis) { this.penulis = penulis; }

    public String getPenerbit() { return penerbit; }
    public void setPenerbit(String penerbit) { this.penerbit = penerbit; }

    public int getTahunTerbit() { return tahunTerbit; }
    public void setTahunTerbit(int tahunTerbit) { this.tahunTerbit = tahunTerbit; }

    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }

    public String getLokasiRak() { return lokasiRak; }
    public void setLokasiRak(String lokasiRak) { this.lokasiRak = lokasiRak; }

    public int getStokTotal() { return stokTotal; }
    public void setStokTotal(int stokTotal) { this.stokTotal = stokTotal; }

    public int getStokTersedia() { return stokTersedia; }
    public void setStokTersedia(int stokTersedia) { this.stokTersedia = stokTersedia; }

    public BigDecimal getHargaGanti() { return hargaGanti != null ? hargaGanti : BigDecimal.valueOf(75000); }
    public void setHargaGanti(BigDecimal hargaGanti) { this.hargaGanti = hargaGanti; }

    @Override
    public String toString() {
        return barcode + " - " + judul + " (Stok: " + stokTersedia + ")";
    }
}
