package com.gms.ui.components;

import com.gms.ui.Theme;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class SidebarButton extends JButton {

    private static final Color IDLE_FG = new Color(0xC7D8D2);
    private boolean active;
    private boolean hovered;
    private final Ikon ikon;

    public SidebarButton(String text, Ikon ikon) {
        super(text);
        this.ikon = ikon;
        setHorizontalAlignment(LEFT);
        setIconTextGap(14);
        setBorder(new EmptyBorder(12, 18, 12, 18));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refresh();
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
        });
    }

    public void setActive(boolean active) {
        this.active = active;
        refresh();
        repaint();
    }

    private void refresh() {
        Color fg = active ? Color.WHITE : IDLE_FG;
        setForeground(fg);
        setIcon(FontIcon.of(ikon, 16, fg));
        setFont(new Font(Theme.FONT_FAMILY, active ? Font.BOLD : Font.PLAIN, 14));
    }

    @Override protected void paintComponent(Graphics g) {
        if (active || hovered) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(active ? Theme.ACCENT : new Color(0x1D453A));
            g2.fillRoundRect(6, 2, getWidth() - 12, getHeight() - 4, 12, 12);
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
