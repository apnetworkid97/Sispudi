package com.unpam.perpustakaan;

import com.unpam.perpustakaan.config.DatabaseManager;
import com.unpam.perpustakaan.ui.MainFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseManager.ensureDatabaseInitialized();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Peringatan koneksi/inisialisasi MySQL:\n" + e.getMessage() +
                        "\n\nPastikan MySQL (Laragon/XAMPP) berjalan di " + DatabaseManager.getConnectionSummary(),
                        "Koneksi Database MySQL",
                        JOptionPane.WARNING_MESSAGE);
            }
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
