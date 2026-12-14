package com.gms.ui.components;

import com.gms.ui.Theme;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;

public class StatCard extends JPanel {

    private final JLabel valueLabel = new JLabel("\u2014");

    public StatCard(String title, Ikon ikon, Color tint) {
        setLayout(new MigLayout("insets 18, gap 12", "[]14[grow]", "[]4[]"));
        setOpaque(false);

        JLabel iconLabel = new JLabel(FontIcon.of(ikon, 22, tint));
        iconLabel.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 13));
        titleLabel.setForeground(Theme.MUTED);

        valueLabel.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 24));
        valueLabel.setForeground(new Color(0x1F2937));

        add(iconLabel, "spany 2, aligny center");
        add(titleLabel, "wrap");
        add(valueLabel);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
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
