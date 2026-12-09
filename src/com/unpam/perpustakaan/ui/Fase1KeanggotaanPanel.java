package com.unpam.perpustakaan.ui;

import com.unpam.perpustakaan.dao.AnggotaDAO;
import com.unpam.perpustakaan.dao.BookingDAO;
import com.unpam.perpustakaan.dao.BukuDAO;
import com.unpam.perpustakaan.model.Anggota;
import com.unpam.perpustakaan.model.BookingAntrean;
import com.unpam.perpustakaan.model.Buku;
import com.unpam.perpustakaan.util.ReceiptDialog;
import com.unpam.perpustakaan.util.SimulationState;
import com.unpam.perpustakaan.util.ResponsiveLayout;
import com.unpam.perpustakaan.util.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * FASE 1: KEANGGOTAAN & PENCARIAN
 * Mulai -> Sudah Jadi Anggota? (Belum: Registrasi & Cetak Kartu | Sudah)
 * -> Login Katalog (Simulasi) -> Cari & Pilih Buku (OPAC)
 * -> Stok Buku Tersedia? (Tidak: Booking/Antrean -> Selesai | Ya -> Lanjut Fase 2)
 */
public class Fase1KeanggotaanPanel extends JPanel {
    private final SimulationState state;
    private final Consumer<String> navigateToPhase;
    private final AnggotaDAO anggotaDAO = new AnggotaDAO();
    private final BukuDAO bukuDAO = new BukuDAO();
    private final BookingDAO bookingDAO = new BookingDAO();

    private final JRadioButton rbSudah = new JRadioButton("Sudah Jadi Anggota", true);
    private final JRadioButton rbBelum = new JRadioButton("Belum Jadi Anggota (Registrasi Baru)");
    private final CardLayout memberCardLayout = new CardLayout();
    private final JPanel memberCardPanel = new JPanel(memberCardLayout);
    private final CardLayout catalogLayout = new CardLayout();
    private final JPanel catalogPanel = new JPanel(catalogLayout);

    private final JComboBox<Anggota> cbAnggota = new JComboBox<>();
    private final JLabel lblInfoAnggota = new JLabel(" ");

    private final JTextField txtNim = new JTextField();
    private final JTextField txtNama = new JTextField();
    private final JTextField txtProdi = new JTextField();
    private final JTextField txtHp = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JTextField txtAlamat = new JTextField();

    private final JTextField txtSearchBuku = new JTextField();
    private final DefaultTableModel bukuTableModel = new DefaultTableModel(
            new Object[]{"ID", "Barcode", "Judul Buku", "Penulis", "Kategori", "Lokasi Rak", "Stok"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tblBuku = ResponsiveLayout.table(bukuTableModel);
    private List<Buku> currentBukuList = new ArrayList<>();

    private final JLabel lblSelectedBookInfo = new JLabel("Pilih buku di tabel OPAC untuk melihat status ketersediaan stok.");
    private final JButton btnActionStockYes = UITheme.createButton("Ambil Buku → Fase 2", UITheme.FASE2_ACCENT, Color.WHITE);
    private final JButton btnActionStockNo = UITheme.createButton("Booking / Antrean", UITheme.FASE1_ACCENT, Color.WHITE);

    public Fase1KeanggotaanPanel(SimulationState state, Consumer<String> navigateToPhase) {
        this.state = state;
        this.navigateToPhase = navigateToPhase;
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.FASE1_BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // add(UITheme.createFlowStrip(
        //         UITheme.FASE1_BG,
        //         UITheme.FASE1_ACCENT,
        //         "Mulai",
        //         "Sudah Jadi Anggota?",
        //         "Belum: Daftar & Cetak Kartu",
        //         "Login Katalog (Simulasi)",
        //         "Cari & Pilih Buku (OPAC)",
        //         "Stok? Ya: Fase 2 / Tidak: Booking"
        // ), BorderLayout.NORTH);

        JPanel lockedCatalog = UITheme.createCard("2. Katalog OPAC", UITheme.FASE1_ACCENT);
        lockedCatalog.add(new JLabel("Masuk dengan anggota terdaftar untuk membuka katalog."), BorderLayout.NORTH);
        catalogPanel.add(lockedCatalog, "LOCKED");
        catalogPanel.add(buildOpacPanel(), "OPAC");
        add(ResponsiveLayout.columns(buildMemberPanel(), catalogPanel), BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildMemberPanel() {
        JPanel card = UITheme.createCard("1. Keanggotaan & Login Katalog", UITheme.FASE1_ACCENT);

        JPanel decisionPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        decisionPanel.setBackground(UITheme.FASE1_BG);
        decisionPanel.setBorder(new EmptyBorder(8, 10, 8, 10));
        JLabel q = new JLabel("Sudah Jadi Anggota?");
        q.setFont(UITheme.FONT_SUBTITLE);
        q.setForeground(UITheme.FASE1_ACCENT);

        ButtonGroup bg = new ButtonGroup();
        bg.add(rbSudah);
        bg.add(rbBelum);
        rbSudah.setOpaque(false);
        rbBelum.setOpaque(false);
        rbSudah.setFont(UITheme.FONT_BODY);
        rbBelum.setFont(UITheme.FONT_BODY);

        rbSudah.addActionListener(e -> memberCardLayout.show(memberCardPanel, "SUDAH"));
        rbBelum.addActionListener(e -> memberCardLayout.show(memberCardPanel, "BELUM"));

        decisionPanel.add(q);
        decisionPanel.add(rbSudah);
        decisionPanel.add(rbBelum);
        card.add(decisionPanel, BorderLayout.NORTH);

        // Mode SUDAH
        JPanel sudahPanel = new JPanel(new GridBagLayout());
        sudahPanel.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 4, 6, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        g.gridx = 0; g.gridy = 0;
        JLabel lblPilih = new JLabel("Pilih anggota terdaftar untuk masuk:");
        lblPilih.setFont(UITheme.FONT_SUBTITLE);
        sudahPanel.add(lblPilih, g);

        g.gridy = 1;
        cbAnggota.setFont(UITheme.FONT_BODY);
        Anggota contoh = new Anggota();
        contoh.setKodeAnggota("ANG-0000-000");
        contoh.setNama("Nama Anggota");
        contoh.setProdiUnit("Prodi / Unit");
        cbAnggota.setPrototypeDisplayValue(contoh);
        cbAnggota.addActionListener(e -> updateSelectedAnggotaInfo());
        sudahPanel.add(cbAnggota, g);

        g.gridy = 2;
        lblInfoAnggota.setFont(UITheme.FONT_SMALL);
        lblInfoAnggota.setVerticalAlignment(SwingConstants.TOP);
        sudahPanel.add(lblInfoAnggota, g);

        g.gridy = 3;
        JPanel btnRow = ResponsiveLayout.wrapRow(FlowLayout.LEFT, 6, 0);
        btnRow.setBackground(Color.WHITE);
        JButton btnMasuk = UITheme.createButton("Login Katalog", UITheme.FASE1_ACCENT, Color.WHITE);
        btnMasuk.addActionListener(e -> activateSelectedMember());
        JButton btnKartu = UITheme.createButton("Cetak Kartu Anggota", new Color(69, 90, 100), Color.WHITE);
        btnKartu.addActionListener(e -> {
            Anggota a = (Anggota) cbAnggota.getSelectedItem();
            if (a != null) {
                showMemberCard(a);
            }
        });
        btnRow.add(btnMasuk);
        btnRow.add(btnKartu);
        sudahPanel.add(btnRow, g);

        g.gridy = 4; g.weighty = 1.0;
        sudahPanel.add(Box.createVerticalGlue(), g);

        // Mode BELUM (Registrasi Baru)
        JPanel belumPanel = new JPanel(new GridBagLayout());
        belumPanel.setBackground(Color.WHITE);
        GridBagConstraints b = new GridBagConstraints();
        b.insets = new Insets(4, 4, 4, 4);
        b.fill = GridBagConstraints.HORIZONTAL;

        addFormRow(belumPanel, b, 0, "NIM / NIK *", txtNim);
        addFormRow(belumPanel, b, 1, "Nama Lengkap *", txtNama);
        addFormRow(belumPanel, b, 2, "Prodi / Unit *", txtProdi);
        addFormRow(belumPanel, b, 3, "No. HP *", txtHp);
        addFormRow(belumPanel, b, 4, "Email", txtEmail);
        addFormRow(belumPanel, b, 5, "Alamat", txtAlamat);

        b.gridx = 0; b.gridy = 6; b.gridwidth = 2;
        JButton btnDaftar = UITheme.createButton("Daftar, Verifikasi & Cetak Kartu", UITheme.SUCCESS, Color.WHITE);
        btnDaftar.addActionListener(e -> registerNewMember());
        belumPanel.add(btnDaftar, b);

        b.gridy = 7; b.weighty = 1.0;
        belumPanel.add(Box.createVerticalGlue(), b);

        memberCardPanel.add(sudahPanel, "SUDAH");
        memberCardPanel.add(belumPanel, "BELUM");
        card.add(memberCardPanel, BorderLayout.CENTER);
        return card;
    }

    private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JTextField field) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.35; gbc.gridwidth = 1;
        JLabel lbl = new JLabel(label);
        lbl.setFont(UITheme.FONT_SMALL);
        panel.add(lbl, gbc);

        gbc.gridx = 1; gbc.weightx = 0.65;
        field.setFont(UITheme.FONT_BODY);
        panel.add(field, gbc);
    }

    private JPanel buildOpacPanel() {
        JPanel card = UITheme.createCard("2. Cari Buku & Cek Stok", UITheme.FASE1_ACCENT);

        JPanel searchBar = new JPanel(new BorderLayout(8, 8));
        searchBar.setBackground(Color.WHITE);
        txtSearchBuku.setFont(UITheme.FONT_BODY);
        txtSearchBuku.setToolTipText("Cari judul, penulis, barcode, kategori, atau ISBN...");
        txtSearchBuku.addActionListener(e -> loadBooks(txtSearchBuku.getText()));

        JPanel searchBtns = ResponsiveLayout.wrapRow(FlowLayout.RIGHT, 6, 0);
        searchBtns.setBackground(Color.WHITE);
        JButton btnCari = UITheme.createButton("Cari OPAC", UITheme.FASE1_ACCENT, Color.WHITE);
        btnCari.addActionListener(e -> loadBooks(txtSearchBuku.getText()));
        JButton btnReset = UITheme.createButton("Semua Buku", new Color(110, 120, 130), Color.WHITE);
        btnReset.addActionListener(e -> {
            txtSearchBuku.setText("");
            loadBooks("");
        });
        searchBtns.add(btnCari);
        searchBtns.add(btnReset);

        searchBar.add(new JLabel("Kata kunci:"), BorderLayout.NORTH);
        searchBar.add(txtSearchBuku, BorderLayout.CENTER);
        searchBar.add(searchBtns, BorderLayout.SOUTH);
        card.add(searchBar, BorderLayout.NORTH);

        UITheme.styleTable(tblBuku, UITheme.FASE1_ACCENT);
        tblBuku.getColumnModel().getColumn(0).setMaxWidth(36);
        tblBuku.getColumnModel().getColumn(1).setPreferredWidth(72);
        tblBuku.getColumnModel().getColumn(2).setPreferredWidth(205);
        tblBuku.getColumnModel().getColumn(6).setPreferredWidth(52);

        tblBuku.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(CENTER);
                if (!isSelected && row < currentBukuList.size()) {
                    Buku b = currentBukuList.get(row);
                    if (b.getStokTersedia() <= 0) {
                        c.setBackground(UITheme.DANGER_BG);
                        c.setForeground(UITheme.DANGER);
                    } else {
                        c.setBackground(UITheme.SUCCESS_BG);
                        c.setForeground(UITheme.SUCCESS);
                    }
                }
                return c;
            }
        });

        tblBuku.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onBookSelected();
            }
        });

        card.add(new JScrollPane(tblBuku), BorderLayout.CENTER);

        // Decision panel: Stok Buku Tersedia?
        JPanel stockDecision = new JPanel(new BorderLayout(8, 8));
        stockDecision.setBackground(UITheme.FASE1_BG);
        stockDecision.setBorder(new EmptyBorder(10, 12, 10, 12));

        lblSelectedBookInfo.setFont(UITheme.FONT_BODY);
        stockDecision.add(lblSelectedBookInfo, BorderLayout.CENTER);

        JPanel actionRow = ResponsiveLayout.wrapRow(FlowLayout.RIGHT, 8, 0);
        actionRow.setOpaque(false);
        btnActionStockYes.setEnabled(false);
        btnActionStockNo.setEnabled(false);

        btnActionStockYes.addActionListener(e -> proceedToPhase2());
        btnActionStockNo.addActionListener(e -> createBookingQueue());

        actionRow.add(btnActionStockNo);
        actionRow.add(btnActionStockYes);
        stockDecision.add(actionRow, BorderLayout.SOUTH);

        card.add(stockDecision, BorderLayout.SOUTH);
        return card;
    }

    public final void refreshData() {
        loadMembers();
        boolean loggedIn = state.getActiveAnggota() != null;
        catalogLayout.show(catalogPanel, loggedIn ? "OPAC" : "LOCKED");
        if (loggedIn) {
            loadBooks(txtSearchBuku.getText());
        }
    }

    private void loadMembers() {
        try {
            Anggota previous = (Anggota) cbAnggota.getSelectedItem();
            Integer prevId = null;
            if (previous != null) {
                prevId = previous.getId();
            } else if (state.getActiveAnggota() != null) {
                prevId = state.getActiveAnggota().getId();
            }

            List<Anggota> list = anggotaDAO.findAll();
            cbAnggota.removeAllItems();
            for (Anggota a : list) {
                cbAnggota.addItem(a);
            }
            if (prevId != null) {
                for (int i = 0; i < cbAnggota.getItemCount(); i++) {
                    if (cbAnggota.getItemAt(i).getId() == prevId) {
                        cbAnggota.setSelectedIndex(i);
                        break;
                    }
                }
            }
            updateSelectedAnggotaInfo();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memuat data anggota: " + e.getMessage(), "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateSelectedAnggotaInfo() {
        Anggota a = (Anggota) cbAnggota.getSelectedItem();
        if (a == null) {
            lblInfoAnggota.setText("Belum ada anggota terpilih.");
            return;
        }
        String tunggakanColor = a.getTunggakan().compareTo(BigDecimal.ZERO) > 0 ? "#c62828" : "#2e7d32";
        lblInfoAnggota.setText(String.format(
                "<html><b>Kode:</b> %s &nbsp;|&nbsp; <b>NIM/NIK:</b> %s<br>" +
                "<b>Prodi/Unit:</b> %s &nbsp;|&nbsp; <b>Status:</b> %s<br>" +
                "<b>Tunggakan:</b> <span style='color:%s'><b>%s</b></span></html>",
                a.getKodeAnggota(), a.getNimNik(), a.getProdiUnit(), a.getStatusVerifikasi(),
                tunggakanColor, UITheme.rupiah(a.getTunggakan())
        ));
    }

    private void activateSelectedMember() {
        Anggota a = (Anggota) cbAnggota.getSelectedItem();
        if (a == null) {
            JOptionPane.showMessageDialog(this, "Pilih anggota terlebih dahulu.", "Info", JOptionPane.WARNING_MESSAGE);
            return;
        }
        state.setActiveAnggota(a);
        JOptionPane.showMessageDialog(this,
                "Sesi katalog aktif untuk: " + a.getNama() + " (" + a.getKodeAnggota() + ").\nSilakan cari & pilih buku di Katalog OPAC.",
                "Login Katalog", JOptionPane.INFORMATION_MESSAGE);
    }

    private void registerNewMember() {
        if (txtNim.getText().isBlank() || txtNama.getText().isBlank()
                || txtProdi.getText().isBlank() || txtHp.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "NIM/NIK, Nama, Prodi/Unit, dan No. HP wajib diisi!",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Anggota a = new Anggota();
        a.setNimNik(txtNim.getText().trim());
        a.setNama(txtNama.getText().trim());
        a.setProdiUnit(txtProdi.getText().trim());
        a.setNoHp(txtHp.getText().trim());
        a.setEmail(txtEmail.getText().trim());
        a.setAlamat(txtAlamat.getText().trim());
        a.setStatusVerifikasi("TERVERIFIKASI");
        a.setTunggakan(BigDecimal.ZERO);
        a.setTanggalDaftar(state.getSimDate());

        try {
            Anggota saved = anggotaDAO.insertAndVerify(a);
            state.setActiveAnggota(null);
            txtNim.setText(""); txtNama.setText(""); txtProdi.setText("");
            txtHp.setText(""); txtEmail.setText(""); txtAlamat.setText("");

            rbSudah.setSelected(true);
            memberCardLayout.show(memberCardPanel, "SUDAH");
            loadMembers();
            for (int i = 0; i < cbAnggota.getItemCount(); i++) {
                if (cbAnggota.getItemAt(i).getId() == saved.getId()) {
                    cbAnggota.setSelectedIndex(i);
                    break;
                }
            }

            showMemberCard(saved);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal registrasi anggota: " + ex.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showMemberCard(Anggota a) {
        String cardText = String.format("""
                ================================================
                     KARTU ANGGOTA PERPUSTAKAAN UNPAM
                          (SIMULASI VERIFIKASI)
                ================================================
                Kode Anggota   : %s
                NIM / NIK      : %s
                Nama Lengkap   : %s
                Prodi / Unit   : %s
                No. HP         : %s
                Email          : %s
                Alamat         : %s
                Status         : %s
                Tanggal Daftar : %s
                ================================================
                Gunakan Login Katalog untuk memulai sesi.
                """,
                a.getKodeAnggota(), a.getNimNik(), a.getNama(), a.getProdiUnit(),
                a.getNoHp(), a.getEmail(), a.getAlamat(), a.getStatusVerifikasi(),
                UITheme.formatDate(a.getTanggalDaftar()));
        ReceiptDialog.showReceipt(this, "Verifikasi & Cetak Kartu Anggota", cardText, UITheme.FASE1_ACCENT);
    }

    private void loadBooks(String keyword) {
        try {
            currentBukuList = bukuDAO.findAll(keyword);
            bukuTableModel.setRowCount(0);
            for (Buku b : currentBukuList) {
                bukuTableModel.addRow(new Object[]{
                        b.getId(), b.getBarcode(), b.getJudul(), b.getPenulis(),
                        b.getKategori(), b.getLokasiRak(),
                        b.getStokTersedia() + " / " + b.getStokTotal()
                });
            }
            onBookSelected();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memuat katalog OPAC: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onBookSelected() {
        int row = tblBuku.getSelectedRow();
        if (row < 0 || row >= currentBukuList.size()) {
            lblSelectedBookInfo.setText("Pilih buku untuk cek ketersediaan stok.");
            btnActionStockYes.setEnabled(false);
            btnActionStockNo.setEnabled(false);
            return;
        }
        Buku b = currentBukuList.get(row);
        if (b.getStokTersedia() > 0) {
            lblSelectedBookInfo.setText(String.format(
                    "<html><b>Stok Buku Tersedia? → <span style='color:#2e7d32'>YA (%d tersedia)</span></b><br>" +
                    "Buku: <b>%s</b> (%s) — Lokasi: <b>%s</b></html>",
                    b.getStokTersedia(), b.getJudul(), b.getBarcode(), b.getLokasiRak()));
            btnActionStockYes.setEnabled(true);
            btnActionStockNo.setEnabled(false);
        } else {
            lblSelectedBookInfo.setText(String.format(
                    "<html><b>Stok Buku Tersedia? → <span style='color:#c62828'>TIDAK (Stok 0 / Habis)</span></b><br>" +
                    "Buku: <b>%s</b> (%s) — Silakan lakukan <b>Booking / Antrean Buku</b>.</html>",
                    b.getJudul(), b.getBarcode()));
            btnActionStockYes.setEnabled(false);
            btnActionStockNo.setEnabled(true);
        }
    }

    private void proceedToPhase2() {
        int row = tblBuku.getSelectedRow();
        if (row < 0 || row >= currentBukuList.size()) return;
        Anggota active = ensureActiveMember();
        if (active == null) return;

        Buku selected = currentBukuList.get(row);
        state.setSelectedBuku(selected);
        navigateToPhase.accept("FASE2");
    }

    private void createBookingQueue() {
        int row = tblBuku.getSelectedRow();
        if (row < 0 || row >= currentBukuList.size()) return;
        Anggota active = ensureActiveMember();
        if (active == null) return;

        Buku selected = currentBukuList.get(row);
        try {
            BookingAntrean bkg = bookingDAO.createBooking(active.getId(), selected.getId(), "Antrean OPAC stok kosong");
            JOptionPane.showMessageDialog(this,
                    "Booking / Antrean Buku berhasil dicatat! (Proses Fase 1 Selesai)\n\n" +
                    "Kode Booking : " + bkg.getKodeBooking() + "\n" +
                    "Anggota      : " + active.getNama() + " (" + active.getKodeAnggota() + ")\n" +
                    "Buku         : " + selected.getJudul() + "\n" +
                    "Status       : MENUNGGU (otomatis SIAP_DIAMBIL saat buku dikembalikan di Fase 4)",
                    "Booking / Antrean Buku — Selesai", JOptionPane.INFORMATION_MESSAGE);
            state.notifyListeners();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal membuat booking: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Anggota ensureActiveMember() {
        Anggota active = state.getActiveAnggota();
        if (active == null) {
            JOptionPane.showMessageDialog(this, "Silakan login ke katalog terlebih dahulu.",
                    "Belum Login", JOptionPane.WARNING_MESSAGE);
        }
        return active;
    }
}
