package com.unpam.perpustakaan.ui;

import com.unpam.perpustakaan.dao.PeminjamanDAO;
import com.unpam.perpustakaan.model.Peminjaman;
import com.unpam.perpustakaan.util.ReceiptDialog;
import com.unpam.perpustakaan.util.SimulationState;
import com.unpam.perpustakaan.util.UITheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * FASE 4: PENGEMBALIAN & DENDA
 * Anggota Mengembalikan Buku ke Petugas -> Scan Barcode Buku & Cek Kondisi Fisik
 * -> Terlambat atau Buku Rusak?
 *    - Ya: Hitung & Bayar Denda Keterlambatan / Ganti Rugi -> Update Status Buku Tersedia
 *    - Tidak: Update Status Buku Tersedia di Sistem
 * -> Simpan Riwayat Transaksi -> Selesai
 */
public class Fase4PengembalianPanel extends JPanel {
    private static final BigDecimal DENDA_PER_HARI = BigDecimal.valueOf(2000);

    private final SimulationState state;
    private final PeminjamanDAO peminjamanDAO = new PeminjamanDAO();

    private final JTextField txtScanBarcode = new JTextField();
    private final DefaultTableModel activeModel = new DefaultTableModel(
            new Object[]{"Kode Transaksi", "Barcode", "Judul Buku", "Anggota", "Jatuh Tempo"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tblActive = new JTable(activeModel);
    private List<Peminjaman> activeLoans = new ArrayList<>();

    private final JLabel lblLoanDetail = new JLabel("Pilih pinjaman atau scan barcode buku untuk memproses pengembalian.");
    private final JComboBox<String> cbKondisi = new JComboBox<>(new String[]{
            "BAIK", "RUSAK_RINGAN", "RUSAK_BERAT", "HILANG"
    });
    private final JLabel lblDecisionBadge = new JLabel(" ");
    private final JLabel lblHariTelat = new JLabel("0 hari");
    private final JLabel lblDendaTelat = new JLabel("Rp0");
    private final JLabel lblDendaRusak = new JLabel("Rp0");
    private final JLabel lblTotalDenda = new JLabel("Rp0");
    private final JRadioButton rbBayarLunas = new JRadioButton("Bayar Denda / Ganti Rugi Lunas Sekarang", true);
    private final JRadioButton rbCatatTunggakan = new JRadioButton("Catat sebagai Tunggakan Anggota (Uji Penolakan Fase 2)");
    private final JPanel pnlPembayaranDenda = new JPanel(new GridLayout(0, 1, 2, 2));
    private final JTextField txtCatatan = new JTextField();
    private final JButton btnProsesKembali = UITheme.createButton(
            "Update Status Buku Tersedia & Simpan Riwayat Transaksi (Selesai)", UITheme.FASE4_ACCENT, Color.BLACK);

    private Peminjaman selectedLoan;
    private int calcHariTelat = 0;
    private BigDecimal calcDendaTelat = BigDecimal.ZERO;
    private BigDecimal calcDendaRusak = BigDecimal.ZERO;

    public Fase4PengembalianPanel(SimulationState state) {
        this.state = state;
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.FASE4_BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        add(UITheme.createFlowStrip(
                UITheme.FASE4_BG,
                UITheme.FASE4_ACCENT,
                "Anggota Mengembalikan Buku",
                "Scan Barcode & Cek Kondisi Fisik",
                "Terlambat atau Buku Rusak?",
                "Ya: Hitung & Bayar Denda / Ganti Rugi",
                "Update Status Buku Tersedia",
                "Simpan Riwayat Transaksi → Selesai"
        ), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildScanReturnPanel(), buildCheckAndFinePanel());
        split.setResizeWeight(0.5);
        split.setOpaque(false);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildScanReturnPanel() {
        JPanel card = UITheme.createCard("1. Anggota Mengembalikan Buku & Scan Barcode", UITheme.FASE4_ACCENT);

        JPanel scanBar = new JPanel(new BorderLayout(8, 8));
        scanBar.setBackground(Color.WHITE);
        txtScanBarcode.setFont(UITheme.FONT_MONO);
        txtScanBarcode.addActionListener(e -> scanByBarcode());
        JButton btnScan = UITheme.createButton("Scan Barcode", UITheme.FASE4_ACCENT, Color.BLACK);
        btnScan.addActionListener(e -> scanByBarcode());

        scanBar.add(new JLabel("Barcode Buku: "), BorderLayout.WEST);
        scanBar.add(txtScanBarcode, BorderLayout.CENTER);
        scanBar.add(btnScan, BorderLayout.EAST);
        card.add(scanBar, BorderLayout.NORTH);

        UITheme.styleTable(tblActive, UITheme.FASE4_ACCENT);
        tblActive.getColumnModel().getColumn(0).setPreferredWidth(115);
        tblActive.getColumnModel().getColumn(1).setPreferredWidth(70);
        tblActive.getColumnModel().getColumn(2).setPreferredWidth(180);

        tblActive.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tblActive.getSelectedRow();
                if (row >= 0 && row < activeLoans.size()) {
                    selectLoan(activeLoans.get(row));
                }
            }
        });
        card.add(new JScrollPane(tblActive), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildCheckAndFinePanel() {
        JPanel card = UITheme.createCard("2. Cek Kondisi Fisik, Evaluasi Denda & Update Status Buku", UITheme.FASE4_ACCENT);

        JPanel infoBox = new JPanel(new BorderLayout());
        infoBox.setBackground(UITheme.FASE4_BG);
        infoBox.setBorder(new CompoundBorder(
                new LineBorder(UITheme.FASE4_ACCENT, 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        lblLoanDetail.setFont(UITheme.FONT_BODY);
        infoBox.add(lblLoanDetail, BorderLayout.CENTER);
        card.add(infoBox, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        g.gridx = 0; g.gridy = 0;
        form.add(new JLabel("Cek Kondisi Fisik Buku:"), g);
        g.gridx = 1;
        cbKondisi.setFont(UITheme.FONT_BODY);
        cbKondisi.addActionListener(e -> recalculateFines());
        form.add(cbKondisi, g);

        g.gridx = 0; g.gridy = 1; g.gridwidth = 2;
        lblDecisionBadge.setOpaque(true);
        lblDecisionBadge.setFont(UITheme.FONT_SUBTITLE);
        lblDecisionBadge.setBorder(new EmptyBorder(8, 10, 8, 10));
        form.add(lblDecisionBadge, g);

        g.gridwidth = 1;
        g.gridy = 2; g.gridx = 0;
        form.add(new JLabel("Keterlambatan (vs Tgl Simulasi):"), g);
        g.gridx = 1;
        lblHariTelat.setFont(UITheme.FONT_SUBTITLE);
        form.add(lblHariTelat, g);

        g.gridy = 3; g.gridx = 0;
        form.add(new JLabel("Denda Keterlambatan (Rp2.000/hari):"), g);
        g.gridx = 1;
        lblDendaTelat.setFont(UITheme.FONT_BODY);
        form.add(lblDendaTelat, g);

        g.gridy = 4; g.gridx = 0;
        form.add(new JLabel("Denda Kerusakan / Ganti Rugi:"), g);
        g.gridx = 1;
        lblDendaRusak.setFont(UITheme.FONT_BODY);
        form.add(lblDendaRusak, g);

        g.gridy = 5; g.gridx = 0;
        form.add(new JLabel("Total Denda / Ganti Rugi:"), g);
        g.gridx = 1;
        lblTotalDenda.setFont(UITheme.FONT_TITLE);
        lblTotalDenda.setForeground(UITheme.DANGER);
        form.add(lblTotalDenda, g);

        ButtonGroup bgPay = new ButtonGroup();
        bgPay.add(rbBayarLunas);
        bgPay.add(rbCatatTunggakan);
        rbBayarLunas.setOpaque(false);
        rbCatatTunggakan.setOpaque(false);
        pnlPembayaranDenda.setBackground(UITheme.WARNING_BG);
        pnlPembayaranDenda.setBorder(new CompoundBorder(
                new LineBorder(UITheme.FASE2_ACCENT, 1, true),
                new EmptyBorder(6, 8, 6, 8)
        ));
        pnlPembayaranDenda.add(new JLabel("Hitung & Bayar Denda Keterlambatan / Ganti Rugi:"));
        pnlPembayaranDenda.add(rbBayarLunas);
        pnlPembayaranDenda.add(rbCatatTunggakan);

        g.gridy = 6; g.gridx = 0; g.gridwidth = 2;
        form.add(pnlPembayaranDenda, g);

        g.gridwidth = 1; g.gridy = 7; g.gridx = 0;
        form.add(new JLabel("Catatan Pengembalian:"), g);
        g.gridx = 1;
        form.add(txtCatatan, g);

        g.gridy = 8; g.gridx = 0; g.gridwidth = 2;
        btnProsesKembali.setEnabled(false);
        btnProsesKembali.addActionListener(e -> processReturn());
        form.add(btnProsesKembali, g);

        g.gridy = 9; g.weighty = 1.0;
        form.add(Box.createVerticalGlue(), g);

        card.add(form, BorderLayout.CENTER);
        return card;
    }

    public final void refreshData() {
        try {
            activeLoans = peminjamanDAO.findAll("DIPINJAM");
            activeModel.setRowCount(0);
            for (Peminjaman p : activeLoans) {
                activeModel.addRow(new Object[]{
                        p.getKodeTransaksi(),
                        p.getBarcodeBuku(),
                        p.getJudulBuku(),
                        p.getNamaAnggota(),
                        UITheme.formatDate(p.getTanggalJatuhTempo())
                });
            }
            if (state.getSelectedPeminjaman() != null) {
                boolean matched = false;
                for (int i = 0; i < activeLoans.size(); i++) {
                    if (activeLoans.get(i).getId() == state.getSelectedPeminjaman().getId()) {
                        tblActive.setRowSelectionInterval(i, i);
                        selectLoan(activeLoans.get(i));
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    clearSelection();
                }
            } else if (!activeLoans.isEmpty()) {
                tblActive.setRowSelectionInterval(0, 0);
                selectLoan(activeLoans.get(0));
            } else {
                clearSelection();
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memuat data pengembalian: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearSelection() {
        selectedLoan = null;
        lblLoanDetail.setText("Tidak ada transaksi peminjaman aktif yang dipilih.");
        btnProsesKembali.setEnabled(false);
        pnlPembayaranDenda.setVisible(false);
        lblDecisionBadge.setText("Menunggu scan barcode buku...");
        lblDecisionBadge.setBackground(new Color(240, 242, 245));
        lblDecisionBadge.setForeground(UITheme.TEXT_DARK);
    }

    private void scanByBarcode() {
        String code = txtScanBarcode.getText().trim();
        if (code.isEmpty()) return;
        for (int i = 0; i < activeLoans.size(); i++) {
            if (activeLoans.get(i).getBarcodeBuku().equalsIgnoreCase(code)
                    || activeLoans.get(i).getKodeTransaksi().equalsIgnoreCase(code)) {
                tblActive.setRowSelectionInterval(i, i);
                selectLoan(activeLoans.get(i));
                return;
            }
        }
        JOptionPane.showMessageDialog(this, "Tidak ditemukan peminjaman aktif untuk barcode/kode: " + code,
                "Scan Barcode", JOptionPane.WARNING_MESSAGE);
    }

    private void selectLoan(Peminjaman p) {
        this.selectedLoan = p;
        txtScanBarcode.setText(p.getBarcodeBuku());
        lblLoanDetail.setText(String.format(
                "<html><b>%s</b> — %s (%s)<br>Buku: <b>%s</b> (%s)<br>Tgl Pinjam: %s &nbsp;|&nbsp; Jatuh Tempo: <b>%s</b> &nbsp;|&nbsp; Harga Ganti: %s</html>",
                p.getKodeTransaksi(), p.getNamaAnggota(), p.getKodeAnggota(),
                p.getJudulBuku(), p.getBarcodeBuku(),
                UITheme.formatDate(p.getTanggalPinjam()),
                UITheme.formatDate(p.getTanggalJatuhTempo()),
                UITheme.rupiah(p.getHargaGantiBuku())
        ));
        cbKondisi.setSelectedIndex(0);
        btnProsesKembali.setEnabled(true);
        recalculateFines();
    }

    private void recalculateFines() {
        if (selectedLoan == null) return;
        long diff = ChronoUnit.DAYS.between(selectedLoan.getTanggalJatuhTempo(), state.getSimDate());
        calcHariTelat = (int) Math.max(0, diff);
        calcDendaTelat = DENDA_PER_HARI.multiply(BigDecimal.valueOf(calcHariTelat));

        String kondisi = (String) cbKondisi.getSelectedItem();
        BigDecimal harga = selectedLoan.getHargaGantiBuku();
        if ("RUSAK_RINGAN".equals(kondisi)) {
            calcDendaRusak = harga.multiply(BigDecimal.valueOf(0.25)).setScale(0, RoundingMode.HALF_UP);
        } else if ("RUSAK_BERAT".equals(kondisi)) {
            calcDendaRusak = harga.multiply(BigDecimal.valueOf(0.50)).setScale(0, RoundingMode.HALF_UP);
        } else if ("HILANG".equals(kondisi)) {
            calcDendaRusak = harga;
        } else {
            calcDendaRusak = BigDecimal.ZERO;
        }

        BigDecimal total = calcDendaTelat.add(calcDendaRusak);
        lblHariTelat.setText(calcHariTelat + " hari");
        lblDendaTelat.setText(UITheme.rupiah(calcDendaTelat));
        lblDendaRusak.setText(UITheme.rupiah(calcDendaRusak));
        lblTotalDenda.setText(UITheme.rupiah(total));

        boolean adaMasalah = calcHariTelat > 0 || !"BAIK".equals(kondisi);
        if (adaMasalah) {
            lblDecisionBadge.setText("Decision: Terlambat atau Buku Rusak? → YA (Hitung & Bayar Denda / Ganti Rugi)");
            lblDecisionBadge.setBackground(UITheme.DANGER_BG);
            lblDecisionBadge.setForeground(UITheme.DANGER);
            pnlPembayaranDenda.setVisible(true);
        } else {
            lblDecisionBadge.setText("Decision: Terlambat atau Buku Rusak? → TIDAK (Langsung Update Buku Tersedia)");
            lblDecisionBadge.setBackground(UITheme.SUCCESS_BG);
            lblDecisionBadge.setForeground(UITheme.SUCCESS);
            pnlPembayaranDenda.setVisible(false);
        }
    }

    private void processReturn() {
        if (selectedLoan == null) return;
        String kondisi = (String) cbKondisi.getSelectedItem();
        BigDecimal totalDenda = calcDendaTelat.add(calcDendaRusak);
        boolean hasFine = totalDenda.compareTo(BigDecimal.ZERO) > 0;
        boolean bayarLunas = !hasFine || rbBayarLunas.isSelected();

        if (hasFine) {
            String msg = bayarLunas
                    ? "Konfirmasi pembayaran denda / ganti rugi sebesar " + UITheme.rupiah(totalDenda) + " (LUNAS)?"
                    : "Denda sebesar " + UITheme.rupiah(totalDenda) + " akan dicatat sebagai TUNGGAKAN anggota.\nLanjutkan pengembalian?";
            int ok = JOptionPane.showConfirmDialog(this, msg, "Hitung & Bayar Denda / Ganti Rugi", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
        }

        try {
            Peminjaman doneRef = selectedLoan;
            String readyBookingCode = peminjamanDAO.returnLoan(
                    selectedLoan.getId(),
                    state.getSimDate(),
                    kondisi,
                    calcHariTelat,
                    calcDendaTelat,
                    calcDendaRusak,
                    bayarLunas,
                    txtCatatan.getText().trim()
            );
            txtCatatan.setText("");
            state.setSelectedPeminjaman(null);
            state.notifyListeners();

            String statusDendaText = !hasFine ? "TIDAK ADA DENDA" : (bayarLunas ? "LUNAS" : "BELUM BAYAR (MASUK TUNGGAKAN)");
            String bookingNotice = readyBookingCode != null
                    ? "\n[INFO ANTREAN] Booking " + readyBookingCode + " kini berstatus SIAP_DIAMBIL!"
                    : "";

            String receipt = String.format("""
                    ================================================
                          BUKTI PENGEMBALIAN BUKU & RIWAYAT
                    ================================================
                    No. Transaksi       : %s
                    Anggota             : %s (%s)
                    Buku                : %s (%s)
                    Tanggal Kembali     : %s
                    Kondisi Fisik       : %s
                    Keterlambatan       : %d hari
                    Denda Keterlambatan : %s
                    Denda Kerusakan     : %s
                    Total Denda         : %s
                    Status Denda        : %s
                    Status Buku Sistem  : %s
                    ================================================%s
                    Riwayat transaksi telah disimpan ke database MySQL.
                    """,
                    doneRef.getKodeTransaksi(), doneRef.getNamaAnggota(), doneRef.getKodeAnggota(),
                    doneRef.getJudulBuku(), doneRef.getBarcodeBuku(),
                    UITheme.formatDate(state.getSimDate()),
                    kondisi, calcHariTelat,
                    UITheme.rupiah(calcDendaTelat),
                    UITheme.rupiah(calcDendaRusak),
                    UITheme.rupiah(totalDenda),
                    statusDendaText,
                    "HILANG".equals(kondisi) ? "STOK DIKURANGI (HILANG)" : "TERSEDIA DI SISTEM",
                    bookingNotice);
            ReceiptDialog.showReceipt(this, "Pengembalian Selesai & Riwayat Disimpan", receipt, UITheme.FASE4_ACCENT);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memproses pengembalian: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }
}
