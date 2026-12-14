package com.gms.ui.components;

import com.gms.ui.Theme;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/** Renders "6 / 20" with a filled bar underneath. Cell value must be int[]{booked, capacity}. */
public class CapacityCell extends JPanel implements TableCellRenderer {

    private int booked, capacity;
    private final JLabel label = new JLabel();

    public CapacityCell() {
        setLayout(new BorderLayout());
        setOpaque(true);
        label.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 12));
        label.setBorder(BorderFactory.createEmptyBorder(2, 10, 10, 10));
        add(label, BorderLayout.CENTER);
    }

    @Override public Component getTableCellRendererComponent(JTable table, Object value,
            boolean isSelected, boolean hasFocus, int row, int column) {
        int[] v = value instanceof int[] arr ? arr : new int[]{0, 0};
        booked = v[0];
        capacity = Math.max(1, v[1]);
        label.setText(booked + " / " + v[1] + (booked >= v[1] ? "  (full)" : ""));
        label.setForeground(booked >= v[1] ? Theme.DANGER : new Color(0x1F2937));
        setBackground(isSelected ? table.getSelectionBackground()
                : (row % 2 == 0 ? table.getBackground() : Theme.ROW_ALT));
        return this;
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 20, h = 6, x = 10, y = getHeight() - 12;
        g2.setColor(new Color(0xE3E8E6));
        g2.fillRoundRect(x, y, w, h, h, h);
        double ratio = Math.min(1.0, booked / (double) capacity);
        g2.setColor(ratio >= 1.0 ? Theme.DANGER : ratio >= 0.8 ? new Color(0xB07300) : Theme.ACCENT);
        g2.fillRoundRect(x, y, (int) (w * ratio), h, h, h);
        g2.dispose();
    }
}
