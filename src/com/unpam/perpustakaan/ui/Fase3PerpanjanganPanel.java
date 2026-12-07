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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * FASE 3: MASA PINJAM & PERPANJANGAN
 * Buku Dibawa & Dipinjam Anggota -> Sistem Memantau Tanggal Jatuh
 * -> Ajukan Perpanjangan Pinjam? (Tidak: Tetap dipinjam | Ya: Validasi & Update Tanggal Jatuh Tempo Baru)
 * -> Apakah Ada Perpanjangan Sewa? (Tidak: Selesai | Ya: Konfirmasi & Bayar Tempo Baru) -> Fase 4
 */
public class Fase3PerpanjanganPanel extends JPanel {
    private static final int MAX_PERPANJANGAN = 2;

    private final SimulationState state;
    private final Consumer<String> navigateToPhase;
    private final PeminjamanDAO peminjamanDAO = new PeminjamanDAO();

    private final DefaultTableModel loanModel = new DefaultTableModel(
            new Object[]{"Kode Transaksi", "Anggota", "Buku", "Tgl Pinjam", "Jatuh Tempo", "Perpanjangan", "Status Pantau"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable tblLoans = new JTable(loanModel);
    private List<Peminjaman> activeLoans = new ArrayList<>();

    private final JLabel lblSelectedLoan = new JLabel("Pilih transaksi peminjaman aktif pada tabel di sebelah kiri.");
    private final JRadioButton rbAjukanTidak = new JRadioButton("Tidak (Lanjutkan masa pinjam saat ini)");
    private final JRadioButton rbAjukanYa = new JRadioButton("Ya (Ajukan Perpanjangan Pinjam)", true);

    private final JComboBox<Integer> cbTambahHari = new JComboBox<>(new Integer[]{3, 7, 14});
    private final JLabel lblJatuhTempoBaru = new JLabel("-");
    private final JRadioButton rbSewaTidak = new JRadioButton("Tidak (Perpanjangan Gratis)", true);
    private final JRadioButton rbSewaYa = new JRadioButton("Ya (Ada Biaya Perpanjangan Sewa)");
    private final JTextField txtBiayaSewa = new JTextField("5000");
    private final JPanel pnlExtendForm = new JPanel(new GridBagLayout());

    private final JButton btnProsesPerpanjangan = UITheme.createButton("Validasi & Update Tanggal Jatuh Tempo Baru", UITheme.FASE3_ACCENT, Color.BLACK);
    private final JButton btnKeFase4 = UITheme.createButton("Kembalikan Buku Ini (Lanjut Fase 4 →)", UITheme.FASE4_ACCENT, Color.BLACK);

    public Fase3PerpanjanganPanel(SimulationState state, Consumer<String> navigateToPhase) {
        this.state = state;
        this.navigateToPhase = navigateToPhase;
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.FASE3_BG);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        add(UITheme.createFlowStrip(
                UITheme.FASE3_BG,
                UITheme.FASE3_ACCENT,
                "Buku Dibawa & Dipinjam Anggota",
                "Sistem Memantau Tanggal Jatuh",
                "Ajukan Perpanjangan Pinjam?",
                "Validasi & Update Jatuh Tempo Baru",
                "Ada Perpanjangan Sewa?",
                "Konfirmasi & Bayar Tempo Baru → Fase 4"
        ), BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildMonitorPanel(), buildExtendPanel());
        split.setResizeWeight(0.58);
        split.setOpaque(false);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildMonitorPanel() {
        JPanel card = UITheme.createCard("1. Pemantauan Buku Dipinjam & Tanggal Jatuh Tempo", UITheme.FASE3_ACCENT);

        UITheme.styleTable(tblLoans, UITheme.FASE3_ACCENT);
        tblLoans.getColumnModel().getColumn(0).setPreferredWidth(120);
        tblLoans.getColumnModel().getColumn(2).setPreferredWidth(180);
        tblLoans.getColumnModel().getColumn(5).setMaxWidth(85);
        tblLoans.getColumnModel().getColumn(6).setPreferredWidth(145);

        tblLoans.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected && row < activeLoans.size()) {
                    long diff = ChronoUnit.DAYS.between(state.getSimDate(), activeLoans.get(row).getTanggalJatuhTempo());
                    if (diff < 0) {
                        c.setBackground(UITheme.DANGER_BG);
                        c.setForeground(UITheme.DANGER);
                    } else if (diff <= 2) {
                        c.setBackground(UITheme.WARNING_BG);
                        c.setForeground(UITheme.FASE2_ACCENT);
                    } else {
                        c.setBackground(UITheme.SUCCESS_BG);
                        c.setForeground(UITheme.SUCCESS);
                    }
                }
                return c;
            }
        });

        tblLoans.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onLoanSelected();
            }
        });

        card.add(new JScrollPane(tblLoans), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildExtendPanel() {
        JPanel card = UITheme.createCard("2. Ajukan Perpanjangan & Konfirmasi Sewa Tempo Baru", UITheme.FASE3_ACCENT);

        JPanel topInfo = new JPanel(new BorderLayout());
        topInfo.setBackground(UITheme.FASE3_BG);
        topInfo.setBorder(new CompoundBorder(
                new LineBorder(UITheme.FASE3_ACCENT, 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        lblSelectedLoan.setFont(UITheme.FONT_BODY);
        topInfo.add(lblSelectedLoan, BorderLayout.CENTER);
        card.add(topInfo, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(8, 8));
        body.setBackground(Color.WHITE);

        JPanel q1Panel = new JPanel(new GridLayout(0, 1, 2, 2));
        q1Panel.setBackground(Color.WHITE);
        q1Panel.setBorder(new EmptyBorder(6, 4, 6, 4));
        JLabel q1 = new JLabel("Decision 1: Ajukan Perpanjangan Pinjam?");
        q1.setFont(UITheme.FONT_SUBTITLE);
        ButtonGroup bg1 = new ButtonGroup();
        bg1.add(rbAjukanYa);
        bg1.add(rbAjukanTidak);
        rbAjukanYa.setOpaque(false);
        rbAjukanTidak.setOpaque(false);
        rbAjukanYa.addActionListener(e -> toggleExtendForm(true));
        rbAjukanTidak.addActionListener(e -> toggleExtendForm(false));
        q1Panel.add(q1);
        q1Panel.add(rbAjukanYa);
        q1Panel.add(rbAjukanTidak);
        body.add(q1Panel, BorderLayout.NORTH);

        pnlExtendForm.setBackground(Color.WHITE);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        g.gridx = 0; g.gridy = 0;
        pnlExtendForm.add(new JLabel("Durasi Perpanjangan (Hari):"), g);
        g.gridx = 1;
        cbTambahHari.setSelectedItem(7);
        cbTambahHari.addActionListener(e -> updateNewDueDatePreview());
        pnlExtendForm.add(cbTambahHari, g);

        g.gridx = 0; g.gridy = 1;
        pnlExtendForm.add(new JLabel("Tanggal Jatuh Tempo Baru:"), g);
        g.gridx = 1;
        lblJatuhTempoBaru.setFont(UITheme.FONT_SUBTITLE);
        lblJatuhTempoBaru.setForeground(UITheme.FASE3_ACCENT);
        pnlExtendForm.add(lblJatuhTempoBaru, g);

        g.gridx = 0; g.gridy = 2; g.gridwidth = 2;
        JLabel q2 = new JLabel("Decision 2: Apakah Ada Perpanjangan Sewa?");
        q2.setFont(UITheme.FONT_SUBTITLE);
        pnlExtendForm.add(q2, g);

        ButtonGroup bg2 = new ButtonGroup();
        bg2.add(rbSewaTidak);
        bg2.add(rbSewaYa);
        rbSewaTidak.setOpaque(false);
        rbSewaYa.setOpaque(false);

        g.gridy = 3;
        pnlExtendForm.add(rbSewaTidak, g);
        g.gridy = 4;
        pnlExtendForm.add(rbSewaYa, g);

        g.gridwidth = 1; g.gridy = 5; g.gridx = 0;
        pnlExtendForm.add(new JLabel("Biaya Sewa Tempo Baru (Rp):"), g);
        g.gridx = 1;
        txtBiayaSewa.setEnabled(false);
        pnlExtendForm.add(txtBiayaSewa, g);

        rbSewaTidak.addActionListener(e -> {
            txtBiayaSewa.setEnabled(false);
            btnProsesPerpanjangan.setText("Validasi & Update Tanggal Jatuh Tempo Baru");
        });
        rbSewaYa.addActionListener(e -> {
            txtBiayaSewa.setEnabled(true);
            btnProsesPerpanjangan.setText("Konfirmasi & Bayar Tempo Baru");
        });

        g.gridy = 6; g.gridx = 0; g.gridwidth = 2;
        btnProsesPerpanjangan.addActionListener(e -> processExtension());
        pnlExtendForm.add(btnProsesPerpanjangan, g);

        g.gridy = 7; g.weighty = 1.0;
        pnlExtendForm.add(Box.createVerticalGlue(), g);

        body.add(pnlExtendForm, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setBackground(Color.WHITE);
        btnKeFase4.setEnabled(false);
        btnKeFase4.addActionListener(e -> {
            Peminjaman sel = getSelectedLoan();
            if (sel != null) {
                state.setSelectedPeminjaman(sel);
                navigateToPhase.accept("FASE4");
            }
        });
        footer.add(btnKeFase4);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private void toggleExtendForm(boolean enabled) {
        cbTambahHari.setEnabled(enabled);
        rbSewaTidak.setEnabled(enabled);
        rbSewaYa.setEnabled(enabled);
        txtBiayaSewa.setEnabled(enabled && rbSewaYa.isSelected());
        btnProsesPerpanjangan.setEnabled(enabled && getSelectedLoan() != null);
    }

    public final void refreshData() {
        try {
            activeLoans = peminjamanDAO.findAll("DIPINJAM");
            loanModel.setRowCount(0);
            LocalDate simDate = state.getSimDate();
            for (Peminjaman p : activeLoans) {
                long diff = ChronoUnit.DAYS.between(simDate, p.getTanggalJatuhTempo());
                String statusPantau;
                if (diff < 0) {
                    statusPantau = "TERLAMBAT (" + Math.abs(diff) + " hari)";
                } else if (diff == 0) {
                    statusPantau = "JATUH TEMPO HARI INI";
                } else if (diff <= 2) {
                    statusPantau = "HAMPIR TEMPO (" + diff + " hari lagi)";
                } else {
                    statusPantau = "AMAN (" + diff + " hari lagi)";
                }
                loanModel.addRow(new Object[]{
                        p.getKodeTransaksi(),
                        p.getNamaAnggota() + " (" + p.getKodeAnggota() + ")",
                        p.getJudulBuku(),
                        UITheme.formatDate(p.getTanggalPinjam()),
                        UITheme.formatDate(p.getTanggalJatuhTempo()),
                        p.getJumlahPerpanjangan() + "x",
                        statusPantau
                });
            }
            if (state.getSelectedPeminjaman() != null) {
                for (int i = 0; i < activeLoans.size(); i++) {
                    if (activeLoans.get(i).getId() == state.getSelectedPeminjaman().getId()) {
                        tblLoans.setRowSelectionInterval(i, i);
                        break;
                    }
                }
            } else if (!activeLoans.isEmpty() && tblLoans.getSelectedRow() < 0) {
                tblLoans.setRowSelectionInterval(0, 0);
            }
            onLoanSelected();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memuat peminjaman aktif: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Peminjaman getSelectedLoan() {
        int row = tblLoans.getSelectedRow();
        return (row >= 0 && row < activeLoans.size()) ? activeLoans.get(row) : null;
    }

    private void onLoanSelected() {
        Peminjaman p = getSelectedLoan();
        if (p == null) {
            lblSelectedLoan.setText("Pilih transaksi peminjaman aktif pada tabel di sebelah kiri.");
            lblJatuhTempoBaru.setText("-");
            btnProsesPerpanjangan.setEnabled(false);
            btnKeFase4.setEnabled(false);
            return;
        }
        long diff = ChronoUnit.DAYS.between(state.getSimDate(), p.getTanggalJatuhTempo());
        String statusStr = diff < 0
                ? "<span style='color:#c62828'>Terlambat " + Math.abs(diff) + " hari</span>"
                : "<span style='color:#2e7d32'>Sisa " + diff + " hari</span>";
        lblSelectedLoan.setText(String.format(
                "<html><b>%s</b> — %s<br>Buku: <b>%s</b> (%s)<br>Jatuh Tempo: <b>%s</b> (%s) | Perpanjangan: <b>%d / %d</b></html>",
                p.getKodeTransaksi(), p.getNamaAnggota(), p.getJudulBuku(), p.getBarcodeBuku(),
                UITheme.formatDate(p.getTanggalJatuhTempo()), statusStr, p.getJumlahPerpanjangan(), MAX_PERPANJANGAN));
        btnProsesPerpanjangan.setEnabled(rbAjukanYa.isSelected());
        btnKeFase4.setEnabled(true);
        updateNewDueDatePreview();
    }

    private void updateNewDueDatePreview() {
        Peminjaman p = getSelectedLoan();
        if (p == null) {
            lblJatuhTempoBaru.setText("-");
            return;
        }
        Integer addDays = (Integer) cbTambahHari.getSelectedItem();
        int days = addDays != null ? addDays : 7;
        LocalDate base = p.getTanggalJatuhTempo().isAfter(state.getSimDate())
                ? p.getTanggalJatuhTempo()
                : state.getSimDate();
        lblJatuhTempoBaru.setText(UITheme.formatDate(base.plusDays(days)));
    }

    private void processExtension() {
        Peminjaman p = getSelectedLoan();
        if (p == null) return;

        if (p.getJumlahPerpanjangan() >= MAX_PERPANJANGAN) {
            JOptionPane.showMessageDialog(this,
                    "Validasi Gagal: Buku sudah mencapai batas maksimal perpanjangan (" + MAX_PERPANJANGAN + "x).\n" +
                    "Harap lanjutkan ke Fase 4 (Pengembalian Buku).",
                    "Batas Perpanjangan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        long diff = ChronoUnit.DAYS.between(state.getSimDate(), p.getTanggalJatuhTempo());
        if (diff < 0) {
            int lanjut = JOptionPane.showConfirmDialog(this,
                    "Perhatian: Buku ini sudah melewati jatuh tempo (" + Math.abs(diff) + " hari terlambat).\n" +
                    "Sesuai simulasi, Anda tetap bisa memperpanjang (disarankan dengan biaya sewa) atau kembali ke Fase 4.\n" +
                    "Lanjutkan perpanjangan?",
                    "Validasi Jatuh Tempo", JOptionPane.YES_NO_OPTION);
            if (lanjut != JOptionPane.YES_OPTION) return;
        }

        BigDecimal biayaSewa = BigDecimal.ZERO;
        if (rbSewaYa.isSelected()) {
            try {
                biayaSewa = new BigDecimal(txtBiayaSewa.getText().trim());
                if (biayaSewa.compareTo(BigDecimal.ZERO) <= 0) {
                    JOptionPane.showMessageDialog(this, "Nominal biaya sewa harus lebih dari 0.",
                            "Validasi Biaya", JOptionPane.WARNING_MESSAGE);
                    return;
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan angka nominal biaya sewa yang valid.",
                        "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int bayar = JOptionPane.showConfirmDialog(this,
                    "Konfirmasi & Bayar Tempo Baru sebesar " + UITheme.rupiah(biayaSewa) + "?",
                    "Konfirmasi & Bayar Tempo Baru", JOptionPane.YES_NO_OPTION);
            if (bayar != JOptionPane.YES_OPTION) return;
        }

        Integer addDays = (Integer) cbTambahHari.getSelectedItem();
        int days = addDays != null ? addDays : 7;
        LocalDate base = p.getTanggalJatuhTempo().isAfter(state.getSimDate())
                ? p.getTanggalJatuhTempo()
                : state.getSimDate();
        LocalDate tempoBaru = base.plusDays(days);

        try {
            Peminjaman updated = peminjamanDAO.extendLoan(p.getId(), tempoBaru, biayaSewa);
            state.setSelectedPeminjaman(updated);
            state.notifyListeners();

            String receipt = String.format("""
                    ================================================
                       BUKTI PERPANJANGAN MASA PINJAM PERPUSTAKAAN
                    ================================================
                    No. Transaksi     : %s
                    Anggota           : %s (%s)
                    Buku              : %s
                    Jatuh Tempo Baru  : %s
                    Perpanjangan Ke-  : %d
                    Biaya Sewa Tempo  : %s
                    ================================================
                    """,
                    updated.getKodeTransaksi(), updated.getNamaAnggota(), updated.getKodeAnggota(),
                    updated.getJudulBuku(), UITheme.formatDate(updated.getTanggalJatuhTempo()),
                    updated.getJumlahPerpanjangan(), UITheme.rupiah(biayaSewa));
            ReceiptDialog.showReceipt(this,
                    rbSewaYa.isSelected() ? "Konfirmasi & Bayar Tempo Baru" : "Update Tanggal Jatuh Tempo Baru",
                    receipt, UITheme.FASE3_ACCENT);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal memproses perpanjangan: " + e.getMessage(),
                    "Error DB", JOptionPane.ERROR_MESSAGE);
        }
    }
}
