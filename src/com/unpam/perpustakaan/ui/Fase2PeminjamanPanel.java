package com.unpam.perpustakaan.ui;

import com.unpam.perpustakaan.dao.AnggotaDAO;
import com.unpam.perpustakaan.dao.BukuDAO;
import com.unpam.perpustakaan.dao.PeminjamanDAO;
import com.unpam.perpustakaan.model.Anggota;
import com.unpam.perpustakaan.model.Buku;
import com.unpam.perpustakaan.model.Peminjaman;
import com.unpam.perpustakaan.util.ReceiptDialog;
import com.unpam.perpustakaan.util.SimulationState;
import com.unpam.perpustakaan.util.ResponsiveLayout;
import com.unpam.perpustakaan.util.UITheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.unpam.perpustakaan.dao.PeminjamanDAO.MAX_PINJAMAN_AKTIF;

/**
 * FASE 2: PEMINJAMAN BUKU
 * Ambil Buku di Rak & Bawa ke Meja Sirkulasi -> Scan Kartu Anggota & Barcode Buku
 * -> Memenuhi Syarat Pinjam?
 *    - Tidak: Peminjaman Ditolak (Selesaikan Tunggakan) -> [Cek Ulang / Selesai]
 *    - Ya: Input Transaksi Peminjaman & Tentukan Tanggal Jatuh Tempo -> Cetak Bukti Peminjaman -> Selesai / Fase 3
 */
public class Fase2PeminjamanPanel extends JPanel {
    private final SimulationState state;
    private final Consumer<String> navigateToPhase;
    private final AnggotaDAO anggotaDAO = new AnggotaDAO();
    private final BukuDAO bukuDAO = new BukuDAO();
    private final PeminjamanDAO peminjamanDAO = new PeminjamanDAO();

    private final JLabel lblLokasiRak = new JLabel(" ");
    private final JTextField txtScanAnggota = new JTextField();
    private final JTextField txtScanBuku = new JTextField();
    private final JComboBox<Anggota> cbQuickAnggota = new JComboBox<>();
    private final JComboBox<Buku> cbQuickBuku = new JComboBox<>();

    private final JPanel pnlDecision = new JPanel(new CardLayout());
    private final JLabel lblSyaratDetail = new JLabel("Scan kartu dan barcode untuk cek syarat pinjam.");
    private final JTextArea txtTolakReason = new JTextArea();
    private final JButton btnBayarTunggakan = UITheme.createButton("Bayar Tunggakan & Cek Ulang", UITheme.DANGER, Color.WHITE);

    private final JComboBox<Integer> cbDurasiHari = new JComboBox<>(new Integer[]{3, 7, 14});
    private final JLabel lblTglPinjam = new JLabel("-");
    private final JLabel lblTglJatuhTempo = new JLabel("-");
    private final JTextField txtCatatan = new JTextField();
    private final JButton btnSimpanPinjam = UITheme.createButton("Simpan & Buka Bukti Peminjaman", UITheme.SUCCESS, Color.WHITE);

    private Anggota verifiedAnggota;
    private Buku verifiedBuku;

    public Fase2PeminjamanPanel(SimulationState state, Consumer<String> navigateToPhase) {
        this.state = state;
        this.navigateToPhase = navigateToPhase;
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.FASE2_BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // add(UITheme.createFlowStrip(
        //         UITheme.FASE2_BG,
        //         UITheme.FASE2_ACCENT,
        //         "Ambil Buku di Rak & Bawa ke Meja Sirkulasi",
        //         "Scan Kartu Anggota & Barcode Buku",
        //         "Memenuhi Syarat Pinjam?",
        //         "Tidak: Ditolak (Selesaikan Tunggakan)",
        //         "Ya: Input Transaksi & Jatuh Tempo",
        //         "Cetak Bukti Peminjaman → Fase 3"
        // ), BorderLayout.NORTH);

        add(ResponsiveLayout.columns(buildScanPanel(), buildDecisionAndInputPanel()), BorderLayout.CENTER);

        cbDurasiHari.setSelectedItem(7);
        cbDurasiHari.addActionListener(e -> updateDatesPreview());
        DocumentListener scanChanged = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { resetDecision(); }
            @Override public void removeUpdate(DocumentEvent e) { resetDecision(); }
            @Override public void changedUpdate(DocumentEvent e) { resetDecision(); }
        };
        txtScanAnggota.getDocument().addDocumentListener(scanChanged);
        txtScanBuku.getDocument().addDocumentListener(scanChanged);
        refreshData();
    }

    private JPanel buildScanPanel() {
        JPanel card = UITheme.createCard("1. Ambil Buku di Rak & Scan Meja Sirkulasi", UITheme.FASE2_ACCENT);

        JPanel rackBox = new JPanel(new BorderLayout(6, 6));
        rackBox.setBackground(UITheme.FASE2_BG);
        rackBox.setBorder(new CompoundBorder(
                new LineBorder(UITheme.FASE2_ACCENT, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        lblLokasiRak.setFont(UITheme.FONT_BODY);
        rackBox.add(lblLokasiRak, BorderLayout.CENTER);
        card.add(rackBox, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 4, 6, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        g.gridx = 0; g.gridy = 0;
        JLabel l1 = new JLabel("Scan / Input Kode Anggota (atau NIM):");
        l1.setFont(UITheme.FONT_SUBTITLE);
        form.add(l1, g);

        g.gridy = 1;
        UITheme.configureScanField(txtScanAnggota, "Pindai atau ketik kode anggota / NIM, lalu tekan Enter.");
        txtScanAnggota.addActionListener(e -> scanMemberCard());
        form.add(txtScanAnggota, g);

        g.gridy = 2;
        cbQuickAnggota.setFont(UITheme.FONT_SMALL);
        cbQuickAnggota.addActionListener(e -> {
            Anggota a = (Anggota) cbQuickAnggota.getSelectedItem();
            if (a != null) txtScanAnggota.setText(a.getKodeAnggota());
        });
        form.add(cbQuickAnggota, g);

        g.gridy = 3;
        JLabel l2 = new JLabel("Scan / Input Barcode atau ISBN:");
        l2.setFont(UITheme.FONT_SUBTITLE);
        form.add(l2, g);

        g.gridy = 4;
        UITheme.configureScanField(txtScanBuku, "Pindai atau ketik barcode / ISBN, lalu tekan Enter.");
        txtScanBuku.addActionListener(e -> evaluateEligibility());
        form.add(txtScanBuku, g);

        g.gridy = 5;
        cbQuickBuku.setFont(UITheme.FONT_SMALL);
        cbQuickBuku.addActionListener(e -> {
            Buku b = (Buku) cbQuickBuku.getSelectedItem();
            if (b != null) {
                txtScanBuku.setText(b.getBarcode());
                updateRackBanner(b);
            }
        });
        form.add(cbQuickBuku, g);

        g.gridy = 6;
        JButton btnCek = UITheme.createButton("Cek Syarat Pinjam", UITheme.FASE2_ACCENT, Color.WHITE);
        btnCek.addActionListener(e -> evaluateEligibility());
        form.add(btnCek, g);

        g.gridy = 7; g.weighty = 1.0;
        form.add(Box.createVerticalGlue(), g);

        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildDecisionAndInputPanel() {
        JPanel card = UITheme.createCard("2. Cek Syarat & Simpan Peminjaman", UITheme.FASE2_ACCENT);

        // Card 1: IDLE
        JPanel idlePanel = new JPanel(new BorderLayout());
        idlePanel.setBackground(Color.WHITE);
        lblSyaratDetail.setHorizontalAlignment(SwingConstants.CENTER);
        lblSyaratDetail.setFont(UITheme.FONT_BODY);
        idlePanel.add(lblSyaratDetail, BorderLayout.CENTER);

        // Card 2: REJECTED (Peminjaman Ditolak - Selesaikan Tunggakan)
        JPanel rejectPanel = new JPanel(new BorderLayout(10, 10));
        rejectPanel.setBackground(UITheme.DANGER_BG);
        rejectPanel.setBorder(new CompoundBorder(
                new LineBorder(UITheme.DANGER, 2, true),
                new EmptyBorder(12, 12, 12, 12)
        ));
        JLabel lblRejectTitle = new JLabel("Peminjaman Ditolak");
        lblRejectTitle.setFont(UITheme.FONT_TITLE);
        lblRejectTitle.setForeground(UITheme.DANGER);
        rejectPanel.add(lblRejectTitle, BorderLayout.NORTH);

        txtTolakReason.setEditable(false);
        txtTolakReason.setFont(UITheme.FONT_BODY);
        txtTolakReason.setBackground(Color.WHITE);
        txtTolakReason.setLineWrap(true);
        txtTolakReason.setWrapStyleWord(true);
        txtTolakReason.setRows(6);
        txtTolakReason.setBorder(new EmptyBorder(8, 10, 8, 10));
        rejectPanel.add(new JScrollPane(txtTolakReason), BorderLayout.CENTER);

        JPanel rejectBtns = ResponsiveLayout.wrapRow(FlowLayout.RIGHT, 8, 0);
        rejectBtns.setOpaque(false);
        btnBayarTunggakan.addActionListener(e -> settleArrearsAndRecheck());
        JButton btnSelesaiTolak = UITheme.createButton("Selesai", new Color(90, 98, 110), Color.WHITE);
        btnSelesaiTolak.addActionListener(e -> resetDecision());
        rejectBtns.add(btnSelesaiTolak);
        rejectBtns.add(btnBayarTunggakan);
        rejectPanel.add(rejectBtns, BorderLayout.SOUTH);

        // Card 3: APPROVED (Input Transaksi Peminjaman & Tentukan Tanggal Jatuh Tempo)
        JPanel approvePanel = new JPanel(new GridBagLayout());
        approvePanel.setBackground(UITheme.SUCCESS_BG);
        approvePanel.setBorder(new CompoundBorder(
                new LineBorder(UITheme.SUCCESS, 2, true),
                new EmptyBorder(12, 12, 12, 12)
        ));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        JLabel lblOk = new JLabel("Memenuhi Syarat Pinjam");
        lblOk.setFont(UITheme.FONT_SUBTITLE);
        lblOk.setForeground(UITheme.SUCCESS);
        approvePanel.add(lblOk, g);

        g.gridwidth = 1; g.gridy = 1; g.gridx = 0;
        approvePanel.add(new JLabel("Tanggal Pinjam (Simulasi):"), g);
        g.gridx = 1;
        lblTglPinjam.setFont(UITheme.FONT_SUBTITLE);
        approvePanel.add(lblTglPinjam, g);

        g.gridy = 2; g.gridx = 0;
        approvePanel.add(new JLabel("Durasi Pinjam (Hari):"), g);
        g.gridx = 1;
        approvePanel.add(cbDurasiHari, g);

        g.gridy = 3; g.gridx = 0;
        approvePanel.add(new JLabel("Tanggal Jatuh Tempo:"), g);
        g.gridx = 1;
        lblTglJatuhTempo.setFont(UITheme.FONT_SUBTITLE);
        lblTglJatuhTempo.setForeground(UITheme.FASE2_ACCENT);
        approvePanel.add(lblTglJatuhTempo, g);

        g.gridy = 4; g.gridx = 0;
        approvePanel.add(new JLabel("Catatan Sirkulasi:"), g);
        g.gridx = 1;
        approvePanel.add(txtCatatan, g);

        g.gridy = 5; g.gridx = 0; g.gridwidth = 2;
        btnSimpanPinjam.addActionListener(e -> submitLoan());
        approvePanel.add(btnSimpanPinjam, g);

        g.gridy = 6; g.weighty = 1.0;
        approvePanel.add(Box.createVerticalGlue(), g);

        pnlDecision.add(idlePanel, "IDLE");
        pnlDecision.add(rejectPanel, "REJECT");
        pnlDecision.add(approvePanel, "APPROVE");

        card.add(pnlDecision, BorderLayout.CENTER);
        return card;
    }

    public final void refreshData() {
        refreshDueDate();
        try {
            List<Anggota> anggotaList = anggotaDAO.findAll();
            List<Buku> bukuList = bukuDAO.findAll("");
            DefaultComboBoxModel<Anggota> anggotaModel = new DefaultComboBoxModel<>(anggotaList.toArray(Anggota[]::new));
            DefaultComboBoxModel<Buku> bukuModel = new DefaultComboBoxModel<>(bukuList.toArray(Buku[]::new));
            anggotaModel.setSelectedItem(null);
            bukuModel.setSelectedItem(null);
            cbQuickAnggota.setModel(anggotaModel);
            cbQuickBuku.setModel(bukuModel);

            txtScanAnggota.setText("");
            txtScanBuku.setText("");
            lblLokasiRak.setText("<html><b>Ambil Buku di Rak & Bawa ke Meja Sirkulasi:</b><br>Pilih atau scan barcode buku untuk melihat lokasi rak.</html>");

            if (state.getActiveAnggota() != null) {
                for (int i = 0; i < cbQuickAnggota.getItemCount(); i++) {
                    if (cbQuickAnggota.getItemAt(i).getId() == state.getActiveAnggota().getId()) {
                        cbQuickAnggota.setSelectedIndex(i);
                        break;
                    }
                }
            }
            if (state.getSelectedBuku() != null) {
                for (int i = 0; i < cbQuickBuku.getItemCount(); i++) {
                    if (cbQuickBuku.getItemAt(i).getId() == state.getSelectedBuku().getId()) {
                        cbQuickBuku.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memuat data Fase 2: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    void focusScanField() {
        txtScanAnggota.requestFocusInWindow();
    }

    void refreshDueDate() {
        resetDecision();
        updateDatesPreview();
    }

    private void scanMemberCard() {
        String code = txtScanAnggota.getText().trim();
        if (code.isEmpty()) {
            showScanWarning(txtScanAnggota, "Scan atau ketik kode anggota / NIM.");
            return;
        }
        try {
            if (anggotaDAO.findByKodeOrNim(code) == null) {
                showScanWarning(txtScanAnggota, "Kartu anggota tidak ditemukan: " + code);
                return;
            }
            txtScanBuku.requestFocusInWindow();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal membaca kartu anggota: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showScanWarning(JTextField field, String message) {
        JOptionPane.showMessageDialog(this, message, "Cek Kode Pindai", JOptionPane.WARNING_MESSAGE);
        field.requestFocusInWindow();
        field.selectAll();
    }

    private void updateRackBanner(Buku b) {
        if (b == null) return;
        lblLokasiRak.setText(String.format(
                "<html><b>Ambil Buku di Rak & Bawa ke Meja Sirkulasi:</b><br>" +
                "Buku: <b>%s</b> (%s) &nbsp;|&nbsp; Lokasi: <b>%s</b> &nbsp;|&nbsp; Stok Tersedia: <b>%d</b></html>",
                b.getJudul(), b.getBarcode(), b.getLokasiRak(), b.getStokTersedia()));
    }

    private void updateDatesPreview() {
        LocalDate pinjam = state.getSimDate();
        Integer durasi = (Integer) cbDurasiHari.getSelectedItem();
        int days = durasi != null ? durasi : 7;
        lblTglPinjam.setText(UITheme.formatDate(pinjam));
        lblTglJatuhTempo.setText(UITheme.formatDate(pinjam.plusDays(days)));
    }

    private void evaluateEligibility() {
        resetDecision();
        String kodeAnggota = txtScanAnggota.getText().trim();
        String barcodeBuku = txtScanBuku.getText().trim();
        if (kodeAnggota.isEmpty()) {
            showScanWarning(txtScanAnggota, "Scan atau ketik kode anggota / NIM.");
            return;
        }
        if (barcodeBuku.isEmpty()) {
            showScanWarning(txtScanBuku, "Scan atau ketik barcode / ISBN buku.");
            return;
        }
        try {
            Anggota a = anggotaDAO.findByKodeOrNim(kodeAnggota);
            if (a == null) {
                showScanWarning(txtScanAnggota, "Kartu anggota tidak ditemukan: " + kodeAnggota);
                return;
            }
            Buku b = bukuDAO.findByScanCode(barcodeBuku);
            if (b == null) {
                showScanWarning(txtScanBuku, "Barcode atau ISBN buku belum terdaftar: " + barcodeBuku);
                return;
            }
            updateRackBanner(b);

            List<String> issues = new ArrayList<>();
            if (!"TERVERIFIKASI".equalsIgnoreCase(a.getStatusVerifikasi())) {
                issues.add("- Status keanggotaan belum TERVERIFIKASI.");
            }
            if (a.getTunggakan().compareTo(BigDecimal.ZERO) > 0) {
                issues.add("- Memiliki tunggakan denda belum lunas sebesar " + UITheme.rupiah(a.getTunggakan()) + ".");
            }
            int overdue = peminjamanDAO.countOverdueLoansByAnggota(a.getId(), state.getSimDate());
            if (overdue > 0) {
                issues.add("- Memiliki " + overdue + " buku pinjaman yang sudah melewati tanggal jatuh tempo (overdue). Harap kembalikan di Fase 4.");
            }
            int activeLoans = peminjamanDAO.countActiveLoansByAnggota(a.getId());
            if (activeLoans >= MAX_PINJAMAN_AKTIF) {
                issues.add("- Batas pinjaman aktif maksimal " + MAX_PINJAMAN_AKTIF + " buku tercapai (saat ini: " + activeLoans + ").");
            }
            if (b.getStokTersedia() <= 0) {
                issues.add("- Stok buku '" + b.getJudul() + "' sedang kosong (0). Gunakan Booking/Antrean di Fase 1.");
            }

            CardLayout cl = (CardLayout) pnlDecision.getLayout();
            verifiedAnggota = a;
            verifiedBuku = b;
            if (!issues.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                sb.append("Anggota : ").append(a.getNama()).append(" (").append(a.getKodeAnggota()).append(")\n");
                sb.append("Buku    : ").append(b.getJudul()).append(" (").append(b.getBarcode()).append(")\n\n");
                sb.append("Alasan Penolakan:\n");
                for (String err : issues) sb.append(err).append("\n");
                txtTolakReason.setText(sb.toString());
                btnBayarTunggakan.setVisible(a.getTunggakan().compareTo(BigDecimal.ZERO) > 0);
                cl.show(pnlDecision, "REJECT");
            } else {
                updateDatesPreview();
                cl.show(pnlDecision, "APPROVE");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memeriksa syarat pinjam: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void settleArrearsAndRecheck() {
        if (verifiedAnggota == null || verifiedAnggota.getTunggakan().compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Bayar & selesaikan tunggakan sebesar " + UITheme.rupiah(verifiedAnggota.getTunggakan()) +
                " untuk anggota " + verifiedAnggota.getNama() + "?",
                "Selesaikan Tunggakan", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try {
            anggotaDAO.lunasiTunggakan(verifiedAnggota.getId(), verifiedAnggota.getTunggakan());
            JOptionPane.showMessageDialog(this, "Tunggakan telah dilunasi! Sistem memeriksa ulang syarat pinjam.",
                    "Tunggakan Lunas", JOptionPane.INFORMATION_MESSAGE);
            evaluateEligibility();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal melunasi tunggakan: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetDecision() {
        verifiedAnggota = null;
        verifiedBuku = null;
        ((CardLayout) pnlDecision.getLayout()).show(pnlDecision, "IDLE");
    }

    private void submitLoan() {
        if (verifiedAnggota == null || verifiedBuku == null) return;
        LocalDate pinjam = state.getSimDate();
        Integer durasi = (Integer) cbDurasiHari.getSelectedItem();
        LocalDate jatuhTempo = pinjam.plusDays(durasi != null ? durasi : 7);

        try {
            Peminjaman p = peminjamanDAO.createLoan(
                    verifiedAnggota.getId(),
                    verifiedBuku.getId(),
                    pinjam,
                    jatuhTempo,
                    txtCatatan.getText().trim()
            );
            txtCatatan.setText("");
            state.setSelectedPeminjaman(p);
            resetDecision();

            String receipt = String.format("""
                    ================================================
                            BUKTI PEMINJAMAN BUKU PERPUSTAKAAN
                    ================================================
                    No. Transaksi  : %s
                    Kode Anggota   : %s
                    Nama Anggota   : %s
                    Barcode Buku   : %s
                    Judul Buku     : %s
                    Tanggal Pinjam : %s
                    Jatuh Tempo    : %s
                    Status         : %s
                    ================================================
                    Harap kembalikan buku tepat waktu atau ajukan
                    perpanjangan sebelum tanggal jatuh tempo.
                    """,
                    p.getKodeTransaksi(), p.getKodeAnggota(), p.getNamaAnggota(),
                    p.getBarcodeBuku(), p.getJudulBuku(),
                    UITheme.formatDate(p.getTanggalPinjam()),
                    UITheme.formatDate(p.getTanggalJatuhTempo()),
                    p.getStatus());
            ReceiptDialog.showReceipt(this, "Cetak Bukti Peminjaman", receipt, UITheme.FASE2_ACCENT);

            int next = JOptionPane.showConfirmDialog(this,
                    "Peminjaman berhasil disimpan. Lanjut ke Fase 3 (Masa Pinjam & Perpanjangan)?",
                    "Selesai Fase 2", JOptionPane.YES_NO_OPTION);
            if (next == JOptionPane.YES_OPTION) {
                navigateToPhase.accept("FASE3");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan transaksi peminjaman: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }
}
