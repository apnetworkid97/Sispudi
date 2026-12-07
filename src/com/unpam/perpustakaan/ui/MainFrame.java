package com.unpam.perpustakaan.ui;

import com.unpam.perpustakaan.config.DatabaseManager;
import com.unpam.perpustakaan.model.Anggota;
import com.unpam.perpustakaan.util.SimulationState;
import com.unpam.perpustakaan.util.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Jendela utama aplikasi desktop Simulasi Sistem Perpustakaan
 * dengan navigasi 4 Fase Flowchart + panel Riwayat & Data Master.
 */
public class MainFrame extends JFrame {
    private final SimulationState state = new SimulationState();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JToggleButton> navButtons = new LinkedHashMap<>();

    private final JLabel lblActiveMember = new JLabel();
    private final JLabel lblSimDate = new JLabel();
    private final JLabel lblDbStatus = new JLabel();
    private String currentPhaseKey = "FASE1";

    private final Fase1KeanggotaanPanel fase1Panel;
    private final Fase2PeminjamanPanel fase2Panel;
    private final Fase3PerpanjanganPanel fase3Panel;
    private final Fase4PengembalianPanel fase4Panel;
    private final RiwayatMasterPanel riwayatPanel;

    public MainFrame() {
        setTitle("Simulasi Sistem Perpustakaan UNPAM — Java Desktop & MySQL");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1080, 680));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        fase1Panel = new Fase1KeanggotaanPanel(state, this::navigateTo);
        fase2Panel = new Fase2PeminjamanPanel(state, this::navigateTo);
        fase3Panel = new Fase3PerpanjanganPanel(state, this::navigateTo);
        fase4Panel = new Fase4PengembalianPanel(state);
        riwayatPanel = new RiwayatMasterPanel(state);

        contentPanel.add(fase1Panel, "FASE1");
        contentPanel.add(fase2Panel, "FASE2");
        contentPanel.add(fase3Panel, "FASE3");
        contentPanel.add(fase4Panel, "FASE4");
        contentPanel.add(riwayatPanel, "RIWAYAT");

        add(buildTopHeader(), BorderLayout.NORTH);
        add(contentPanel, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        state.addChangeListener(this::onStateChanged);
        onStateChanged();
        navigateTo("FASE1");
    }

    private JPanel buildTopHeader() {
        JPanel wrapper = new JPanel(new BorderLayout());

        // Title + Simulation Date Controls
        JPanel topBar = new JPanel(new BorderLayout(12, 8));
        topBar.setBackground(UITheme.HEADER_BG);
        topBar.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel titleBox = new JPanel(new GridLayout(2, 1));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("SISTEM PERPUSTAKAAN UNPAM");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Pelayanan Anggota, Peminjaman, Perpanjangan, dan Pengembalian");
        subtitle.setFont(UITheme.FONT_SMALL);
        subtitle.setForeground(new Color(195, 210, 235));
        titleBox.add(title);
        titleBox.add(subtitle);
        topBar.add(titleBox, BorderLayout.WEST);

        // Simulation Date Switcher (useful to test due dates & late fines!)
        JPanel simControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        simControls.setOpaque(false);
        lblSimDate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSimDate.setForeground(new Color(255, 236, 179));

        JButton btnMin1 = UITheme.createButton("-1 Hari", new Color(55, 71, 105), Color.BLACK);
        JButton btnToday = UITheme.createButton("Hari Ini", new Color(55, 71, 105), Color.BLACK);
        JButton btnPlus1 = UITheme.createButton("+1 Hari", new Color(55, 71, 105), Color.BLACK);
        JButton btnPlus7 = UITheme.createButton("+7 Hari", new Color(55, 71, 105), Color.BLACK);

        btnMin1.addActionListener(e -> state.setSimDate(state.getSimDate().minusDays(1)));
        btnToday.addActionListener(e -> state.setSimDate(LocalDate.now()));
        btnPlus1.addActionListener(e -> state.setSimDate(state.getSimDate().plusDays(1)));
        btnPlus7.addActionListener(e -> state.setSimDate(state.getSimDate().plusDays(7)));

        simControls.add(lblSimDate);
        simControls.add(btnMin1);
        simControls.add(btnToday);
        simControls.add(btnPlus1);
        simControls.add(btnPlus7);
        topBar.add(simControls, BorderLayout.EAST);

        // 4-Phase Navigation Stepper
        JPanel navBar = new JPanel(new GridLayout(1, 5, 8, 8));
        navBar.setBackground(new Color(235, 240, 248));
        navBar.setBorder(new EmptyBorder(8, 12, 8, 12));

        ButtonGroup navGroup = new ButtonGroup();
        addNavButton(navBar, navGroup, "FASE1", "FASE 1: Keanggotaan & OPAC", UITheme.FASE1_ACCENT);
        addNavButton(navBar, navGroup, "FASE2", "FASE 2: Peminjaman Buku", UITheme.FASE2_ACCENT);
        addNavButton(navBar, navGroup, "FASE3", "FASE 3: Masa Pinjam & Perpanjangan", UITheme.FASE3_ACCENT);
        addNavButton(navBar, navGroup, "FASE4", "FASE 4: Pengembalian & Denda", UITheme.FASE4_ACCENT);
        addNavButton(navBar, navGroup, "RIWAYAT", "Riwayat & Data Master", UITheme.HEADER_BG);

        wrapper.add(topBar, BorderLayout.NORTH);
        wrapper.add(navBar, BorderLayout.CENTER);
        return wrapper;
    }

    private void addNavButton(JPanel navBar, ButtonGroup group, String key, String label, Color accent) {
        JToggleButton btn = new JToggleButton(label);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBackground(Color.WHITE);
        btn.setForeground(accent);
        btn.addActionListener(e -> navigateTo(key));
        group.add(btn);
        navButtons.put(key, btn);
        navBar.add(btn);
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(new Color(240, 243, 248));
        bar.setBorder(new EmptyBorder(6, 14, 6, 14));

        lblActiveMember.setFont(UITheme.FONT_SMALL);
        lblDbStatus.setFont(UITheme.FONT_SMALL);

        boolean ok = DatabaseManager.testConnection();
        lblDbStatus.setText("MySQL: " + DatabaseManager.getConnectionSummary() + (ok ? " [TERHUBUNG]" : " [TERPUTUS]"));
        lblDbStatus.setForeground(ok ? UITheme.SUCCESS : UITheme.DANGER);

        bar.add(lblActiveMember, BorderLayout.WEST);
        bar.add(lblDbStatus, BorderLayout.EAST);
        return bar;
    }

    public void navigateTo(String key) {
        this.currentPhaseKey = key;
        JToggleButton btn = navButtons.get(key);
        if (btn != null) {
            btn.setSelected(true);
            for (Map.Entry<String, JToggleButton> entry : navButtons.entrySet()) {
                JToggleButton b = entry.getValue();
                Color accent = switch (entry.getKey()) {
                    case "FASE1" -> UITheme.FASE1_ACCENT;
                    case "FASE2" -> UITheme.FASE2_ACCENT;
                    case "FASE3" -> UITheme.FASE3_ACCENT;
                    case "FASE4" -> UITheme.FASE4_ACCENT;
                    default -> UITheme.HEADER_BG;
                };
                if (b.isSelected()) {
                    b.setBackground(accent);
                    b.setForeground(Color.WHITE);
                } else {
                    b.setBackground(Color.WHITE);
                    b.setForeground(accent);
                }
            }
        }
        refreshPanel(key);
        cardLayout.show(contentPanel, key);
    }

    private void refreshPanel(String key) {
        switch (key) {
            case "FASE1" -> fase1Panel.refreshData();
            case "FASE2" -> fase2Panel.refreshData();
            case "FASE3" -> fase3Panel.refreshData();
            case "FASE4" -> fase4Panel.refreshData();
            case "RIWAYAT" -> riwayatPanel.refreshData();
            default -> {}
        }
    }

    private void onStateChanged() {
        lblSimDate.setText("Tanggal Simulasi: " + UITheme.formatDate(state.getSimDate()) + "  ");
        Anggota active = state.getActiveAnggota();
        if (active != null) {
            lblActiveMember.setText("Anggota Aktif: " + active.getKodeAnggota() + " - " + active.getNama());
        } else {
            lblActiveMember.setText("Anggota Aktif: Belum dipilih");
        }
        refreshPanel(currentPhaseKey);
    }
}
