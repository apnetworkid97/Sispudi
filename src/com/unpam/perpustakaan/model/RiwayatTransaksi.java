package com.unpam.perpustakaan.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RiwayatTransaksi {
    private int id;
    private LocalDateTime waktu;
    private String fase;
    private String jenisAktivitas;
    private String kodeReferensi;
    private Integer anggotaId;
    private Integer bukuId;
    private BigDecimal nominal;
    private String keterangan;

    private String namaAnggota;
    private String judulBuku;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }

    public String getFase() { return fase; }
    public void setFase(String fase) { this.fase = fase; }

    public String getJenisAktivitas() { return jenisAktivitas; }
    public void setJenisAktivitas(String jenisAktivitas) { this.jenisAktivitas = jenisAktivitas; }

    public String getKodeReferensi() { return kodeReferensi; }
    public void setKodeReferensi(String kodeReferensi) { this.kodeReferensi = kodeReferensi; }

    public Integer getAnggotaId() { return anggotaId; }
    public void setAnggotaId(Integer anggotaId) { this.anggotaId = anggotaId; }

    public Integer getBukuId() { return bukuId; }
    public void setBukuId(Integer bukuId) { this.bukuId = bukuId; }

    public BigDecimal getNominal() { return nominal != null ? nominal : BigDecimal.ZERO; }
    public void setNominal(BigDecimal nominal) { this.nominal = nominal; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public String getNamaAnggota() { return namaAnggota; }
    public void setNamaAnggota(String namaAnggota) { this.namaAnggota = namaAnggota; }

    public String getJudulBuku() { return judulBuku; }
    public void setJudulBuku(String judulBuku) { this.judulBuku = judulBuku; }
}
