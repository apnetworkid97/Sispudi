package com.unpam.perpustakaan.util;

import com.unpam.perpustakaan.model.Anggota;
import com.unpam.perpustakaan.model.Buku;
import com.unpam.perpustakaan.model.Peminjaman;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Menyimpan konteks simulasi lintas fase (tanpa sistem login):
 * - Tanggal simulasi ("hari ini") untuk menguji jatuh tempo, perpanjangan, & denda
 * - Anggota aktif yang masuk ke katalog/meja sirkulasi
 * - Buku terpilih dari OPAC (Fase 1 -> Fase 2)
 * - Peminjaman aktif terpilih (Fase 3 -> Fase 4)
 */
public class SimulationState {
    private LocalDate simDate = LocalDate.now();
    private Anggota activeAnggota;
    private Buku selectedBuku;
    private Peminjaman selectedPeminjaman;
    private final List<Runnable> listeners = new ArrayList<>();

    public LocalDate getSimDate() {
        return simDate;
    }

    public void setSimDate(LocalDate simDate) {
        this.simDate = simDate != null ? simDate : LocalDate.now();
        notifyListeners();
    }

    public Anggota getActiveAnggota() {
        return activeAnggota;
    }

    public void setActiveAnggota(Anggota activeAnggota) {
        this.activeAnggota = activeAnggota;
        notifyListeners();
    }

    public Buku getSelectedBuku() {
        return selectedBuku;
    }

    public void setSelectedBuku(Buku selectedBuku) {
        this.selectedBuku = selectedBuku;
        notifyListeners();
    }

    public Peminjaman getSelectedPeminjaman() {
        return selectedPeminjaman;
    }

    public void setSelectedPeminjaman(Peminjaman selectedPeminjaman) {
        this.selectedPeminjaman = selectedPeminjaman;
        notifyListeners();
    }

    public void addChangeListener(Runnable listener) {
        listeners.add(listener);
    }

    public void notifyListeners() {
        for (Runnable r : listeners) {
            r.run();
        }
    }
}
