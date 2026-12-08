package com.unpam.perpustakaan.util;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseEvent;

public final class ResponsiveLayout {
    private ResponsiveLayout() {}

    public static JPanel columns(JComponent first, JComponent second) {
        GridBagLayout layout = new GridBagLayout();
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        panel.add(first);
        panel.add(second);

        GridBagConstraints cell = new GridBagConstraints();
        cell.fill = GridBagConstraints.BOTH;
        cell.weightx = 1;
        cell.weighty = 1;
        cell.gridx = 0;
        cell.gridy = 0;
        cell.insets = new Insets(0, 0, 0, 10);
        layout.setConstraints(first, cell);
        cell.gridx = 1;
        cell.insets = new Insets(0, 0, 0, 0);
        layout.setConstraints(second, cell);

        panel.addComponentListener(new ComponentAdapter() {
            private boolean stacked;

            @Override
            public void componentResized(ComponentEvent e) {
                boolean narrow = panel.getWidth() < 930;
                if (narrow == stacked) return;
                stacked = narrow;
                cell.gridx = 0;
                cell.gridy = 0;
                cell.insets = narrow ? new Insets(0, 0, 10, 0) : new Insets(0, 0, 0, 10);
                layout.setConstraints(first, cell);
                cell.gridx = narrow ? 0 : 1;
                cell.gridy = narrow ? 1 : 0;
                cell.insets = new Insets(0, 0, 0, 0);
                layout.setConstraints(second, cell);
                panel.revalidate();
            }
        });
        return panel;
    }

    public static JPanel wrapRow(int alignment, int horizontalGap, int verticalGap) {
        JPanel panel = new JPanel(new FlowLayout(alignment, horizontalGap, verticalGap) {
            @Override
            public Dimension preferredLayoutSize(Container parent) {
                Dimension size = super.preferredLayoutSize(parent);
                int width = parent.getWidth();
                if (width <= 0 || size.width <= width) return size;

                Insets insets = parent.getInsets();
                int available = width - insets.left - insets.right - 2 * horizontalGap;
                int rowWidth = 0;
                int rowHeight = 0;
                int height = insets.top + insets.bottom + verticalGap;
                for (Component child : parent.getComponents()) {
                    if (!child.isVisible()) continue;
                    Dimension preferred = child.getPreferredSize();
                    if (rowWidth > 0 && rowWidth + preferred.width > available) {
                        height += rowHeight + verticalGap;
                        rowWidth = 0;
                        rowHeight = 0;
                    }
                    rowWidth += (rowWidth == 0 ? 0 : horizontalGap) + preferred.width;
                    rowHeight = Math.max(rowHeight, preferred.height);
                }
                return new Dimension(width, height + rowHeight + verticalGap);
            }
        });
        panel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                panel.revalidate();
            }
        });
        return panel;
    }

    public static JScrollPane scrollPage(JComponent page) {
        class Page extends JPanel implements Scrollable {
            Page() {
                super(new BorderLayout());
                add(page);
            }

            @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
            @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 24; }
            @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
                return Math.max(24, visible.height - 24);
            }
            @Override public boolean getScrollableTracksViewportWidth() { return true; }
            @Override public boolean getScrollableTracksViewportHeight() {
                return getParent().getHeight() >= getPreferredSize().height;
            }
        }
        JScrollPane scroll = new JScrollPane(new Page(), JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        return scroll;
    }

    public static JTable table(TableModel model) {
        JTable table = new JTable(model) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getParent() != null && getParent().getWidth() >= getPreferredSize().width;
            }

            @Override
            public String getToolTipText(MouseEvent event) {
                int row = rowAtPoint(event.getPoint());
                int column = columnAtPoint(event.getPoint());
                if (row < 0 || column < 0) return null;
                Object value = getValueAt(row, column);
                return value == null ? null : value.toString();
            }
        };
        table.setPreferredScrollableViewportSize(new Dimension(380, 160));
        return table;
    }
}
