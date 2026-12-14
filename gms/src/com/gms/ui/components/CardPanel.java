package com.gms.ui.components;

import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;

/** White rounded panel used as a content card in the member portal. */
public class CardPanel extends JPanel {

    public CardPanel() {
        this("insets 18, gap 10");
    }

    public CardPanel(String layoutConstraints) {
        super(new MigLayout(layoutConstraints));
        setOpaque(false);
    }

    public CardPanel(String layoutConstraints, String columnConstraints) {
        super(new MigLayout(layoutConstraints, columnConstraints));
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
        g2.setColor(new Color(0xE3E8E6));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
        g2.dispose();
        super.paintComponent(g);
    }
}
