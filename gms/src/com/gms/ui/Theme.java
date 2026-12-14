package com.gms.ui;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.util.Enumeration;

public final class Theme {
    public static final Color ACCENT       = new Color(0x0F6E56);
    public static final Color ACCENT_DARK  = new Color(0x0B5442);
    public static final Color SIDEBAR_BG   = new Color(0x14342B);
    public static final Color SUCCESS      = new Color(0x1E8E3E);
    public static final Color DANGER       = new Color(0xC5221F);
    public static final Color MUTED        = new Color(0x6B7280);
    public static final Color ROW_ALT      = new Color(0xF5F7F6);

    public static final String FONT_FAMILY = "Segoe UI";
    public static final Font BODY    = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font HEADING = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font SUBHEAD = new Font(FONT_FAMILY, Font.BOLD, 16);

    private Theme() {}

    public static void applyGlobalFont() {
        FontUIResource f = new FontUIResource(BODY);
        for (Enumeration<Object> keys = UIManager.getDefaults().keys(); keys.hasMoreElements(); ) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof javax.swing.plaf.FontUIResource) {
                UIManager.put(key, f);
            }
        }
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Table.rowHeight", 32);
        UIManager.put("Table.showHorizontalLines", true);
    }
}
