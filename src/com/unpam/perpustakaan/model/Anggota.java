package com.unpam.perpustakaan.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Anggota {
    private int id;
    private String kodeAnggota;
    private String nimNik;
    private String nama;
    private String prodiUnit;
    private String noHp;
    private String email;
    private String alamat;
    private String statusVerifikasi;
    private BigDecimal tunggakan;
    private LocalDate tanggalDaftar;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getKodeAnggota() { return kodeAnggota; }
    public void setKodeAnggota(String kodeAnggota) { this.kodeAnggota = kodeAnggota; }

    public String getNimNik() { return nimNik; }
    public void setNimNik(String nimNik) { this.nimNik = nimNik; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getProdiUnit() { return prodiUnit; }
    public void setProdiUnit(String prodiUnit) { this.prodiUnit = prodiUnit; }

    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = noHp; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    public String getStatusVerifikasi() { return statusVerifikasi; }
    public void setStatusVerifikasi(String statusVerifikasi) { this.statusVerifikasi = statusVerifikasi; }

    public BigDecimal getTunggakan() { return tunggakan != null ? tunggakan : BigDecimal.ZERO; }
    public void setTunggakan(BigDecimal tunggakan) { this.tunggakan = tunggakan; }

    public LocalDate getTanggalDaftar() { return tanggalDaftar; }
    public void setTanggalDaftar(LocalDate tanggalDaftar) { this.tanggalDaftar = tanggalDaftar; }

    @Override
    public String toString() {
        return kodeAnggota + " - " + nama + " (" + prodiUnit + ")";
    }
}
