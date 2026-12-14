package com.gms.ui.components;

import com.gms.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

public class StatusBadge extends JLabel {

    private Color badgeBg = new Color(0xE5E7EB);

    public StatusBadge(String status) {
        super("", CENTER);
        setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 12));
        setBorder(new EmptyBorder(4, 14, 4, 14));
        setOpaque(false);
        setStatus(status);
    }

    public void setStatus(String status) {
        String s = status == null ? "" : status.toUpperCase();
        setText(s);
        switch (s) {
            case "ACTIVE", "PAID", "ATTENDED" -> apply(new Color(0xE3F3E8), Theme.SUCCESS);
            case "EXPIRED", "CANCELLED", "REFUNDED" -> apply(new Color(0xFBE6E5), Theme.DANGER);
            case "PENDING", "BOOKED" -> apply(new Color(0xFEF3D8), new Color(0xB07300));
            default -> apply(new Color(0xE9ECEF), Theme.MUTED);
        }
    }

    private void apply(Color bg, Color fg) {
        this.badgeBg = bg;
        setForeground(fg);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(badgeBg);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }

    /** Drop-in renderer for a status column. */
    public static class Renderer extends DefaultTableCellRenderer {
        private final StatusBadge badge = new StatusBadge("");
        private final JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));

        public Renderer() {
            wrapper.add(badge);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            badge.setStatus(value == null ? "" : value.toString());
            wrapper.setBackground(isSelected ? table.getSelectionBackground()
                    : (row % 2 == 0 ? table.getBackground() : Theme.ROW_ALT));
            return wrapper;
        }
    }
}
