package com.unpam.perpustakaan.util;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.print.PrinterException;

/**
 * Dialog pratinjau cetak simulasi untuk Kartu Anggota, Bukti Peminjaman,
 * Bukti Perpanjangan Tempo, dan Bukti Pengembalian / Denda.
 */
public class ReceiptDialog extends JDialog {

    public ReceiptDialog(Window owner, String title, String content, Color accent) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(520, screen.width), Math.min(460, screen.height));
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(accent);
        header.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel lbl = new JLabel(title);
        lbl.setFont(UITheme.FONT_TITLE);
        lbl.setForeground(Color.WHITE);
        header.add(lbl, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        JTextArea area = new JTextArea(content);
        area.setFont(UITheme.FONT_MONO);
        area.setEditable(false);
        area.setMargin(new Insets(12, 14, 12, 14));
        area.setBackground(new Color(250, 251, 253));
        add(new JScrollPane(area), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnPrint = UITheme.createButton("Cetak", accent, Color.WHITE);
        btnPrint.addActionListener(e -> {
            try {
                area.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Gagal mencetak: " + ex.getMessage(),
                        "Info Cetak", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        JButton btnClose = UITheme.createButton("Tutup", new Color(90, 98, 110), Color.WHITE);
        btnClose.addActionListener(e -> dispose());
        footer.add(btnPrint);
        footer.add(btnClose);
        add(footer, BorderLayout.SOUTH);
    }

    public static void showReceipt(Component parent, String title, String content, Color accent) {
        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        new ReceiptDialog(owner, title, content, accent).setVisible(true);
    }
}
