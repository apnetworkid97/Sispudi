package com.unpam.perpustakaan.model;

import java.time.LocalDateTime;

public class BookingAntrean {
    private int id;
    private String kodeBooking;
    private int anggotaId;
    private int bukuId;
    private LocalDateTime tanggalBooking;
    private String status;
    private String catatan;

    private String kodeAnggota;
    private String namaAnggota;
    private String barcodeBuku;
    private String judulBuku;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getKodeBooking() { return kodeBooking; }
    public void setKodeBooking(String kodeBooking) { this.kodeBooking = kodeBooking; }

    public int getAnggotaId() { return anggotaId; }
    public void setAnggotaId(int anggotaId) { this.anggotaId = anggotaId; }

    public int getBukuId() { return bukuId; }
    public void setBukuId(int bukuId) { this.bukuId = bukuId; }

    public LocalDateTime getTanggalBooking() { return tanggalBooking; }
    public void setTanggalBooking(LocalDateTime tanggalBooking) { this.tanggalBooking = tanggalBooking; }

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
}
