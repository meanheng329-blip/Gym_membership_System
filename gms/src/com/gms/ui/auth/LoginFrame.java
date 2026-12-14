package com.gms.ui.auth;

import com.gms.dao.UserAccountDAO;
import com.gms.model.UserAccount;
import com.gms.session.Session;
import com.gms.ui.Theme;
import com.gms.ui.dashboard.MainDashboardFrame;
import com.gms.ui.portal.MemberPortalFrame;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

public class LoginFrame extends JFrame {

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton loginButton = new JButton("Sign in");
    private final UserAccountDAO userDAO = new UserAccountDAO();

    public LoginFrame() {
        setTitle("GMS \u2014 Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(880, 540);
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        getRootPane().setDefaultButton(loginButton);
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new MigLayout("fill, insets 0", "[45%][grow]", "[grow]"));
        root.add(buildBrandPanel(), "grow");
        root.add(buildFormPanel(), "grow");
        return root;
    }

    private JPanel buildBrandPanel() {
        JPanel brand = new JPanel(new MigLayout("wrap 1, gap 10, insets 40", "[center, grow]", "push[]10[]push"));
        brand.setBackground(Theme.SIDEBAR_BG);

        JLabel icon = new JLabel(FontIcon.of(FontAwesomeSolid.DUMBBELL, 72, Color.WHITE));
        JLabel title = new JLabel("Gym Membership System");
        title.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 24));
        title.setForeground(Color.WHITE);

        JLabel tagline = new JLabel("Members, plans, classes and payments in one place.");
        tagline.setFont(Theme.BODY);
        tagline.setForeground(new Color(0xB9CDC6));

        brand.add(icon, "align center");
        brand.add(title, "align center");
        brand.add(tagline, "align center");
        return brand;
    }

    private JPanel buildFormPanel() {
        JPanel card = new JPanel(new MigLayout("wrap 1, gap 10, insets 15", "[grow, fill]", "push[]15[]5[]5[]5[]10[]push"));
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(40, 60, 40, 60));

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(Theme.HEADING);

        JLabel subtitle = new JLabel("Sign in to continue");
        subtitle.setFont(Theme.BODY);
        subtitle.setForeground(Theme.MUTED);

        usernameField.putClientProperty("JTextField.placeholderText", "Username");
        usernameField.putClientProperty("JTextField.leadingIcon",
                FontIcon.of(FontAwesomeSolid.USER, 14, Theme.MUTED));

        passwordField.putClientProperty("JTextField.placeholderText", "Password");
        passwordField.putClientProperty("JTextField.leadingIcon",
                FontIcon.of(FontAwesomeSolid.LOCK, 14, Theme.MUTED));
        passwordField.putClientProperty("JPasswordField.showRevealButton", true);

        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 13));

        loginButton.setBackground(Theme.ACCENT);
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);
        loginButton.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 14));
        loginButton.setIcon(FontIcon.of(FontAwesomeSolid.SIGN_IN_ALT, 14, Color.WHITE));
        loginButton.addActionListener(e -> doLogin());

        card.add(heading);
        card.add(subtitle, "gapbottom 10");
        card.add(new JLabel("Username"));
        card.add(usernameField, "h 36!");
        card.add(new JLabel("Password"));
        card.add(passwordField, "h 36!");
        card.add(errorLabel);
        card.add(loginButton, "h 40!");
        return card;
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            showError("Enter both username and password.");
            return;
        }

        setBusy(true);
        new SwingWorker<UserAccount, Void>() {
            @Override protected UserAccount doInBackground() throws SQLException {
                return userDAO.authenticate(username, password);
            }
            @Override protected void done() {
                setBusy(false);
                try {
                    UserAccount user = get();
                    if (user == null) {
                        showError("Invalid username or password.");
                        passwordField.setText("");
                        return;
                    }
                    Session.getInstance().setCurrentUser(user);
                    openWorkspace(user);
                } catch (Exception ex) {
                    showError("Login failed: " + rootMessage(ex));
                }
            }
        }.execute();
    }

    private void openWorkspace(UserAccount user) {
        dispose();
        if (user.isMember()) new MemberPortalFrame().setVisible(true);
        else new MainDashboardFrame().setVisible(true);
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "Signing in\u2026" : "Sign in");
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t.getMessage();
    }
}
