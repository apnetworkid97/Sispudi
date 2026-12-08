package com.unpam.perpustakaan.util;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class UITheme {
    // Palet warna sesuai 4 kolom flowchart
    public static final Color FASE1_BG = new Color(227, 242, 253);
    public static final Color FASE1_ACCENT = new Color(21, 101, 192);

    public static final Color FASE2_BG = new Color(255, 248, 225);
    public static final Color FASE2_ACCENT = new Color(184, 68, 0);

    public static final Color FASE3_BG = new Color(232, 245, 233);
    public static final Color FASE3_ACCENT = new Color(46, 125, 50);

    public static final Color FASE4_BG = new Color(243, 229, 245);
    public static final Color FASE4_ACCENT = new Color(106, 27, 154);

    public static final Color HEADER_BG = new Color(24, 38, 66);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(208, 215, 224);
    public static final Color TEXT_DARK = new Color(33, 37, 41);
    public static final Color TEXT_MUTED = new Color(100, 110, 125);
    public static final Color DANGER = new Color(198, 40, 40);
    public static final Color DANGER_BG = new Color(255, 235, 238);
    public static final Color SUCCESS = new Color(46, 125, 50);
    public static final Color SUCCESS_BG = new Color(232, 245, 233);
    public static final Color WARNING_BG = new Color(255, 243, 224);

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 13);

    private static final NumberFormat IDR = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id-ID"));
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"));

    private UITheme() {
    }

    public static String rupiah(BigDecimal amount) {
        if (amount == null) {
            return "Rp0";
        }
        return IDR.format(amount);
    }

    public static String formatDate(LocalDate date) {
        return date != null ? DATE_FMT.format(date) : "-";
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt != null ? DATETIME_FMT.format(dt) : "-";
    }

    public static JButton createButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new CompoundBorder(
                new LineBorder(bg.darker(), 1, true),
                new EmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }

    public static void configureScanField(JTextField field, String tooltip) {
        field.setFont(FONT_MONO);
        field.setToolTipText(tooltip);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                SwingUtilities.invokeLater(() -> {
                    if (field.isFocusOwner()) field.selectAll();
                });
            }
        });
    }

    public static JPanel createCard(String title, Color accentColor) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(SURFACE);
        TitledBorder tb = BorderFactory.createTitledBorder(
                new LineBorder(accentColor, 1, true),
                " " + title + " "
        );
        tb.setTitleFont(FONT_SUBTITLE);
        tb.setTitleColor(accentColor);
        panel.setBorder(new CompoundBorder(tb, new EmptyBorder(10, 12, 10, 12)));
        return panel;
    }

    /**
     * Membuat strip alur yang dapat dilipat ke beberapa baris.
     */
    public static JPanel createFlowStrip(Color bg, Color accent, String... steps) {
        JPanel strip = ResponsiveLayout.wrapRow(FlowLayout.LEFT, 6, 6);
        strip.setBackground(bg);
        strip.setBorder(new CompoundBorder(
                new LineBorder(accent, 1, true),
                new EmptyBorder(4, 8, 4, 8)
        ));
        for (int i = 0; i < steps.length; i++) {
            JLabel box = new JLabel(i == 0 ? steps[i] : "→ " + steps[i]);
            box.setFont(new Font("Segoe UI", Font.BOLD, 11));
            box.setOpaque(true);
            box.setBackground(Color.WHITE);
            box.setForeground(accent.darker());
            box.setBorder(new CompoundBorder(
                    new LineBorder(accent, 1, true),
                    new EmptyBorder(4, 8, 4, 8)
            ));
            strip.add(box);
        }
        return strip;
    }

    public static void styleTable(JTable table, Color headerBg) {
        table.setFont(FONT_BODY);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(new Color(230, 234, 240));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(
                (headerBg.getRed() + 4 * 255) / 5,
                (headerBg.getGreen() + 4 * 255) / 5,
                (headerBg.getBlue() + 4 * 255) / 5));
        table.getTableHeader().setForeground(table.getForeground());
        table.getTableHeader().setReorderingAllowed(false);
        FontMetrics metrics = table.getTableHeader().getFontMetrics(table.getTableHeader().getFont());
        for (int i = 0; i < table.getColumnCount(); i++) {
            var column = table.getColumnModel().getColumn(i);
            int width = metrics.stringWidth(table.getColumnName(i)) + 20;
            column.setPreferredWidth(Math.max(column.getPreferredWidth(), width));
        }
    }
}
