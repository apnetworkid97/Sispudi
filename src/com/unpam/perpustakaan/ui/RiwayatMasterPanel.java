package com.unpam.perpustakaan.ui;

import com.unpam.perpustakaan.dao.*;
import com.unpam.perpustakaan.model.*;
import com.unpam.perpustakaan.util.ExcelExporter;
import com.unpam.perpustakaan.util.SimulationState;
import com.unpam.perpustakaan.util.ResponsiveLayout;
import com.unpam.perpustakaan.util.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Panel Monitoring: Riwayat Transaksi, Antrean Booking, Rekap Peminjaman, & Tambah Buku Simulasi.
 */
public class RiwayatMasterPanel extends JPanel {
    private final SimulationState state;
    private final RiwayatDAO riwayatDAO = new RiwayatDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final PeminjamanDAO peminjamanDAO = new PeminjamanDAO();
    private final BukuDAO bukuDAO = new BukuDAO();
    private final AnggotaDAO anggotaDAO = new AnggotaDAO();

    private final JComboBox<String> cbFilterFase = new JComboBox<>(new String[]{"SEMUA", "FASE 1", "FASE 2", "FASE 3", "FASE 4"});
    private final DefaultTableModel riwayatModel = new DefaultTableModel(
            new Object[]{"Waktu", "Fase", "Aktivitas", "Kode Ref", "Anggota", "Buku", "Nominal (Rp)", "Keterangan"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel bookingModel = new DefaultTableModel(
            new Object[]{"ID", "Kode Booking", "Tanggal", "Anggota", "Buku", "Status", "Catatan"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel allLoansModel = new DefaultTableModel(
            new Object[]{"Kode", "Anggota", "Buku", "Pinjam", "Jatuh Tempo", "Kembali", "Perpanjangan (kali)", "Total Denda (Rp)", "Status Denda", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel anggotaModel = new DefaultTableModel(
            new Object[]{"Kode", "NIM/NIK", "Nama", "Prodi/Unit", "No. HP", "Verifikasi", "Tunggakan (Rp)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final JTable tblBooking = createTable(bookingModel, UITheme.FASE1_ACCENT);

    public RiwayatMasterPanel(SimulationState state) {
        this.state = state;
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(244, 246, 250));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.WRAP_TAB_LAYOUT);
        tabs.setFont(UITheme.FONT_SUBTITLE);
        tabs.addTab("Riwayat Transaksi (Audit)", buildRiwayatTab());
        tabs.addTab("Antrean Booking (Fase 1)", buildBookingTab());
        tabs.addTab("Semua Data Peminjaman", buildLoansTab());
        tabs.addTab("Anggota & Tambah Buku", buildMasterTab());

        JPanel actions = ResponsiveLayout.wrapRow(FlowLayout.RIGHT, 8, 4);
        JButton exportButton = UITheme.createButton("Ekspor Excel", UITheme.SUCCESS, Color.WHITE);
        exportButton.setToolTipText("Ekspor riwayat sesuai filter, antrean, peminjaman, dan anggota ke satu file .xlsx.");
        exportButton.addActionListener(e -> exportToExcel(exportButton));
        actions.add(exportButton);
        add(actions, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        refreshData();
    }

    private void exportToExcel(JButton button) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Data Perpustakaan ke Excel");
        chooser.setFileFilter(new FileNameExtensionFilter("Workbook Excel (*.xlsx)", "xlsx"));
        chooser.setSelectedFile(new File("data-perpustakaan-" + state.getSimDate() + ".xlsx"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        Path target;
        try {
            File selected = chooser.getSelectedFile();
            target = selected.toPath().toAbsolutePath();
            if (!selected.getName().toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
                target = target.resolveSibling(selected.getName() + ".xlsx");
            }
        } catch (InvalidPathException e) {
            JOptionPane.showMessageDialog(this, "Nama atau lokasi file tidak valid.", "Ekspor Excel", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (Files.isDirectory(target)) {
            JOptionPane.showMessageDialog(this, "Pilih nama file di dalam folder tujuan.", "Ekspor Excel", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean replace = Files.exists(target);
        if (replace && JOptionPane.showConfirmDialog(this,
                "File " + target.getFileName() + " sudah ada. Ganti file tersebut?",
                "Ekspor Excel", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }

        List<ExcelExporter.Sheet> sheets = List.of(
                ExcelExporter.Sheet.fromTable("Riwayat Transaksi", riwayatModel),
                ExcelExporter.Sheet.fromTable("Antrean Booking", bookingModel),
                ExcelExporter.Sheet.fromTable("Peminjaman", allLoansModel),
                ExcelExporter.Sheet.fromTable("Anggota", anggotaModel));
        Path destination = target;
        button.setEnabled(false);
        button.setText("Mengekspor...");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                ExcelExporter.write(destination, replace, sheets);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(RiwayatMasterPanel.this, "Workbook tersimpan di\n" + destination,
                            "Ekspor Excel", JOptionPane.INFORMATION_MESSAGE);
                } catch (ExecutionException e) {
                    JOptionPane.showMessageDialog(RiwayatMasterPanel.this, "Gagal mengekspor data.\n" + e.getCause().getMessage(),
                            "Ekspor Excel", JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    button.setText("Ekspor Excel");
                    button.setEnabled(true);
                }
            }
        }.execute();
    }

    private JTable createTable(DefaultTableModel model, Color accent) {
        JTable table = ResponsiveLayout.table(model);
        UITheme.styleTable(table, accent);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                String text = switch (value) {
                    case BigDecimal amount -> UITheme.rupiah(amount);
                    case LocalDate date -> UITheme.formatDate(date);
                    case LocalDateTime time -> UITheme.formatDateTime(time);
                    case null -> "-";
                    default -> value.toString();
                };
                setText(text);
            }
        });
        return table;
    }

    private JPanel buildRiwayatTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel top = ResponsiveLayout.wrapRow(FlowLayout.LEFT, 8, 4);
        top.add(new JLabel("Filter Fase:"));
        cbFilterFase.addActionListener(e -> loadRiwayat());
        top.add(cbFilterFase);
        JButton btnRefresh = UITheme.createButton("Refresh", UITheme.HEADER_BG, Color.WHITE);
        btnRefresh.addActionListener(e -> refreshData());
        top.add(btnRefresh);
        p.add(top, BorderLayout.NORTH);

        JTable tbl = createTable(riwayatModel, UITheme.HEADER_BG);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildBookingTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(new EmptyBorder(8, 8, 8, 8));

        tblBooking.getColumnModel().getColumn(0).setMaxWidth(45);
        p.add(new JScrollPane(tblBooking), BorderLayout.CENTER);

        JPanel actions = ResponsiveLayout.wrapRow(FlowLayout.RIGHT, 8, 4);
        JButton btnDone = UITheme.createButton("Tandai SELESAI", UITheme.SUCCESS, Color.WHITE);
        btnDone.addActionListener(e -> updateBookingStatus("SELESAI"));
        JButton btnCancel = UITheme.createButton("Batalkan Antrean", UITheme.DANGER, Color.WHITE);
        btnCancel.addActionListener(e -> updateBookingStatus("DIBATALKAN"));
        actions.add(btnCancel);
        actions.add(btnDone);
        p.add(actions, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildLoansTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(new EmptyBorder(8, 8, 8, 8));
        JTable tbl = createTable(allLoansModel, UITheme.FASE2_ACCENT);
        p.add(new JScrollPane(tbl), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildMasterTab() {
        JPanel left = UITheme.createCard("Daftar Anggota & Tunggakan", UITheme.HEADER_BG);
        JTable tblA = createTable(anggotaModel, UITheme.HEADER_BG);
        left.add(new JScrollPane(tblA), BorderLayout.CENTER);

        JPanel right = UITheme.createCard("Tambah Buku Baru ke Katalog OPAC", UITheme.FASE1_ACCENT);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;

        JTextField txtBarcode = new JTextField();
        JTextField txtJudul = new JTextField();
        JTextField txtPenulis = new JTextField();
        JTextField txtKategori = new JTextField("Umum");
        JTextField txtRak = new JTextField("Rak E-01");
        JTextField txtStok = new JTextField("2");
        JTextField txtHarga = new JTextField("85000");

        addField(form, g, 0, "Barcode *", txtBarcode);
        addField(form, g, 1, "Judul Buku *", txtJudul);
        addField(form, g, 2, "Penulis *", txtPenulis);
        addField(form, g, 3, "Kategori", txtKategori);
        addField(form, g, 4, "Lokasi Rak *", txtRak);
        addField(form, g, 5, "Jumlah Stok *", txtStok);
        addField(form, g, 6, "Harga Ganti (Rp)", txtHarga);

        g.gridx = 0; g.gridy = 7; g.gridwidth = 2;
        JButton btnAdd = UITheme.createButton("Simpan Buku ke MySQL", UITheme.FASE1_ACCENT, Color.WHITE);
        btnAdd.addActionListener(e -> {
            if (txtBarcode.getText().isBlank() || txtJudul.getText().isBlank() || txtPenulis.getText().isBlank()) {
                JOptionPane.showMessageDialog(this, "Barcode, Judul, dan Penulis wajib diisi.", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                int stok = Integer.parseInt(txtStok.getText().trim());
                BigDecimal harga = new BigDecimal(txtHarga.getText().trim());
                Buku b = new Buku();
                b.setBarcode(txtBarcode.getText().trim());
                b.setJudul(txtJudul.getText().trim());
                b.setPenulis(txtPenulis.getText().trim());
                b.setKategori(txtKategori.getText().trim());
                b.setLokasiRak(txtRak.getText().trim());
                b.setStokTotal(stok);
                b.setStokTersedia(stok);
                b.setHargaGanti(harga);
                b.setPenerbit("-");
                b.setTahunTerbit(2026);
                b.setIsbn("-");
                bukuDAO.insert(b);
                txtBarcode.setText(""); txtJudul.setText(""); txtPenulis.setText("");
                state.notifyListeners();
                JOptionPane.showMessageDialog(this, "Buku berhasil ditambahkan ke katalog OPAC!", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal menambah buku: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        form.add(btnAdd, g);

        g.gridy = 8; g.weighty = 1.0;
        form.add(Box.createVerticalGlue(), g);

        right.add(form, BorderLayout.CENTER);
        JPanel panel = ResponsiveLayout.columns(left, right);
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints g, int row, String label, JTextField field) {
        g.gridx = 0; g.gridy = row; g.weightx = 0.35; g.gridwidth = 1;
        panel.add(new JLabel(label), g);
        g.gridx = 1; g.weightx = 0.65;
        panel.add(field, g);
    }

    private void updateBookingStatus(String status) {
        int row = tblBooking.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris antrean terlebih dahulu.", "Info", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = (int) bookingModel.getValueAt(row, 0);
        try {
            bookingDAO.updateStatus(id, status);
            refreshData();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal update status booking: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public final void refreshData() {
        loadRiwayat();
        loadBooking();
        loadAllLoans();
        loadAnggota();
    }

    private void loadRiwayat() {
        try {
            String filter = (String) cbFilterFase.getSelectedItem();
            List<RiwayatTransaksi> list = riwayatDAO.findAll(filter);
            riwayatModel.setRowCount(0);
            for (RiwayatTransaksi r : list) {
                riwayatModel.addRow(new Object[]{
                        r.getWaktu(),
                        r.getFase(),
                        r.getJenisAktivitas(),
                        r.getKodeReferensi(),
                        r.getNamaAnggota() != null ? r.getNamaAnggota() : "-",
                        r.getJudulBuku() != null ? r.getJudulBuku() : "-",
                        r.getNominal(),
                        r.getKeterangan()
                });
            }
        } catch (SQLException ignored) {
        }
    }

    private void loadBooking() {
        try {
            List<BookingAntrean> list = bookingDAO.findAll();
            bookingModel.setRowCount(0);
            for (BookingAntrean b : list) {
                bookingModel.addRow(new Object[]{
                        b.getId(), b.getKodeBooking(), b.getTanggalBooking(),
                        b.getNamaAnggota() + " (" + b.getKodeAnggota() + ")",
                        b.getJudulBuku() + " (" + b.getBarcodeBuku() + ")",
                        b.getStatus(), b.getCatatan()
                });
            }
        } catch (SQLException ignored) {
        }
    }

    private void loadAllLoans() {
        try {
            List<Peminjaman> list = peminjamanDAO.findAll("SEMUA");
            allLoansModel.setRowCount(0);
            for (Peminjaman p : list) {
                allLoansModel.addRow(new Object[]{
                        p.getKodeTransaksi(), p.getNamaAnggota(), p.getJudulBuku(),
                        p.getTanggalPinjam(),
                        p.getTanggalJatuhTempo(),
                        p.getTanggalKembali(),
                        p.getJumlahPerpanjangan(),
                        p.getTotalDenda(),
                        p.getStatusDenda(),
                        p.getStatus()
                });
            }
        } catch (SQLException ignored) {
        }
    }

    private void loadAnggota() {
        try {
            List<Anggota> list = anggotaDAO.findAll();
            anggotaModel.setRowCount(0);
            for (Anggota a : list) {
                anggotaModel.addRow(new Object[]{
                        a.getKodeAnggota(), a.getNimNik(), a.getNama(), a.getProdiUnit(),
                        a.getNoHp(), a.getStatusVerifikasi(), a.getTunggakan()
                });
            }
        } catch (SQLException ignored) {
        }
    }
}
