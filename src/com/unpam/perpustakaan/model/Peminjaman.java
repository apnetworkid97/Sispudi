package com.unpam.perpustakaan.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Peminjaman {
    private int id;
    private String kodeTransaksi;
    private int anggotaId;
    private int bukuId;
    private LocalDate tanggalPinjam;
    private LocalDate tanggalJatuhTempo;
    private LocalDate tanggalKembali;
    private int jumlahPerpanjangan;
    private BigDecimal biayaSewaPerpanjangan;
    private String kondisiKembali;
    private int hariTerlambat;
    private BigDecimal dendaKeterlambatan;
    private BigDecimal dendaKerusakan;
    private BigDecimal totalDenda;
    private String statusDenda;
    private String status;
    private String catatan;

    private String kodeAnggota;
    private String namaAnggota;
    private String barcodeBuku;
    private String judulBuku;
    private BigDecimal hargaGantiBuku;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getKodeTransaksi() { return kodeTransaksi; }
    public void setKodeTransaksi(String kodeTransaksi) { this.kodeTransaksi = kodeTransaksi; }

    public int getAnggotaId() { return anggotaId; }
    public void setAnggotaId(int anggotaId) { this.anggotaId = anggotaId; }

    public int getBukuId() { return bukuId; }
    public void setBukuId(int bukuId) { this.bukuId = bukuId; }

    public LocalDate getTanggalPinjam() { return tanggalPinjam; }
    public void setTanggalPinjam(LocalDate tanggalPinjam) { this.tanggalPinjam = tanggalPinjam; }

    public LocalDate getTanggalJatuhTempo() { return tanggalJatuhTempo; }
    public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) { this.tanggalJatuhTempo = tanggalJatuhTempo; }

    public LocalDate getTanggalKembali() { return tanggalKembali; }
    public void setTanggalKembali(LocalDate tanggalKembali) { this.tanggalKembali = tanggalKembali; }

    public int getJumlahPerpanjangan() { return jumlahPerpanjangan; }
    public void setJumlahPerpanjangan(int jumlahPerpanjangan) { this.jumlahPerpanjangan = jumlahPerpanjangan; }

    public BigDecimal getBiayaSewaPerpanjangan() { return biayaSewaPerpanjangan != null ? biayaSewaPerpanjangan : BigDecimal.ZERO; }
    public void setBiayaSewaPerpanjangan(BigDecimal biayaSewaPerpanjangan) { this.biayaSewaPerpanjangan = biayaSewaPerpanjangan; }

    public String getKondisiKembali() { return kondisiKembali; }
    public void setKondisiKembali(String kondisiKembali) { this.kondisiKembali = kondisiKembali; }

    public int getHariTerlambat() { return hariTerlambat; }
    public void setHariTerlambat(int hariTerlambat) { this.hariTerlambat = hariTerlambat; }

    public BigDecimal getDendaKeterlambatan() { return dendaKeterlambatan != null ? dendaKeterlambatan : BigDecimal.ZERO; }
    public void setDendaKeterlambatan(BigDecimal dendaKeterlambatan) { this.dendaKeterlambatan = dendaKeterlambatan; }

    public BigDecimal getDendaKerusakan() { return dendaKerusakan != null ? dendaKerusakan : BigDecimal.ZERO; }
    public void setDendaKerusakan(BigDecimal dendaKerusakan) { this.dendaKerusakan = dendaKerusakan; }

    public BigDecimal getTotalDenda() { return totalDenda != null ? totalDenda : BigDecimal.ZERO; }
    public void setTotalDenda(BigDecimal totalDenda) { this.totalDenda = totalDenda; }

    public String getStatusDenda() { return statusDenda; }
    public void setStatusDenda(String statusDenda) { this.statusDenda = statusDenda; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getKodeAnggota() { return kodeAnggota; }
    public void setKodeAnggota(String kodeAnggota) { this.kodeAnggota = kodeAnggota; }

    public String getNamaAnggota() { return namaAnggota; }
    public void setNamaAnggota(String namaAnggota) { this.namaAnggota = namaAnggota; }

    public String getBarcodeBuku() { return barcodeBuku; }
    public void setBarcodeBuku(String barcodeBuku) { this.barcodeBuku = barcodeBuku; }

    public String getJudulBuku() { return judulBuku; }
    public void setJudulBuku(String judulBuku) { this.judulBuku = judulBuku; }

    public BigDecimal getHargaGantiBuku() { return hargaGantiBuku != null ? hargaGantiBuku : BigDecimal.valueOf(75000); }
    public void setHargaGantiBuku(BigDecimal hargaGantiBuku) { this.hargaGantiBuku = hargaGantiBuku; }
}
