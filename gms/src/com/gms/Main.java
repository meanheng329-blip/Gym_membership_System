package com.gms;

import com.formdev.flatlaf.FlatLightLaf;
import com.gms.ui.Theme;
import com.gms.ui.auth.LoginFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        FlatLightLaf.setup();
        Theme.applyGlobalFont();
        System.setProperty("flatlaf.useWindowDecorations", "true");
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
