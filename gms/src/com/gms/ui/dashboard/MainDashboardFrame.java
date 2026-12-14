package com.gms.ui.dashboard;

import com.gms.dao.DashboardDAO;
import com.gms.db.DBConnection;
import com.gms.model.UserAccount;
import com.gms.session.Session;
import com.gms.ui.Theme;
import com.gms.ui.attendance.AttendancePanel;
import com.gms.ui.auth.LoginFrame;
import com.gms.ui.components.SidebarButton;
import com.gms.ui.components.StatCard;
import com.gms.ui.gymclass.ClassSchedulePanel;
import com.gms.ui.member.MemberListPanel;
import com.gms.ui.membership.MembershipPanel;
import com.gms.ui.payment.PaymentPanel;
import com.gms.ui.trainer.TrainerPanel;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class MainDashboardFrame extends JFrame {

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navBox = new JPanel(new MigLayout("wrap 1, fillx, insets 8 0 8 0, gap 2", "[grow]"));
    private final List<SidebarButton> navButtons = new ArrayList<>();
    private final JLabel pageTitle = new JLabel("Dashboard");

    private final StatCard membersCard = new StatCard("Total members", FontAwesomeSolid.USERS, Theme.ACCENT);
    private final StatCard activeCard = new StatCard("Active memberships", FontAwesomeSolid.ID_CARD, Theme.SUCCESS);
    private final StatCard checkInsCard = new StatCard("Today's check-ins", FontAwesomeSolid.DOOR_OPEN, new Color(0x185FA5));
    private final StatCard revenueCard = new StatCard("Revenue this month", FontAwesomeSolid.DOLLAR_SIGN, new Color(0xB07300));

    private final MemberListPanel memberListPanel = new MemberListPanel();
    private final MembershipPanel membershipPanel = new MembershipPanel();
    private final PaymentPanel paymentPanel = new PaymentPanel();
    private final ClassSchedulePanel classPanel = new ClassSchedulePanel();
    private final TrainerPanel trainerPanel = new TrainerPanel();
    private final AttendancePanel attendancePanel = new AttendancePanel();

    public MainDashboardFrame() {
        setTitle("Gym Membership System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 720);
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new MigLayout("fill, insets 0", "[230!][grow]", "[grow]"));
        root.add(buildSidebar(), "grow");
        root.add(buildMain(), "grow");
        setContentPane(root);

        buildNavigation();
        refreshStats();
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new MigLayout("fill, wrap 1, insets 0", "[grow]", "[]10[grow][]"));
        sidebar.setBackground(Theme.SIDEBAR_BG);

        JPanel brand = new JPanel(new MigLayout("insets 22 18 10 18, gap 10"));
        brand.setOpaque(false);
        JLabel logo = new JLabel("GMS", FontIcon.of(FontAwesomeSolid.DUMBBELL, 22, Color.WHITE), JLabel.LEFT);
        logo.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 20));
        logo.setForeground(Color.WHITE);
        logo.setIconTextGap(10);
        brand.add(logo);

        navBox.setOpaque(false);

        JButton logout = new JButton("Sign out", FontIcon.of(FontAwesomeSolid.SIGN_OUT_ALT, 14, new Color(0xC7D8D2)));
        logout.setHorizontalAlignment(SwingConstants.LEFT);
        logout.setForeground(new Color(0xC7D8D2));
        logout.setContentAreaFilled(false);
        logout.setBorderPainted(false);
        logout.setFocusPainted(false);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.setBorder(BorderFactory.createEmptyBorder(14, 24, 18, 18));
        logout.addActionListener(e -> signOut());

        sidebar.add(brand, "growx");
        sidebar.add(navBox, "growx, aligny top");
        sidebar.add(logout, "growx");
        return sidebar;
    }

    private JPanel buildMain() {
        JPanel main = new JPanel(new MigLayout("fill, wrap 1, insets 0", "[grow]", "[]0[grow]"));
        main.setBackground(new Color(0xF2F5F4));

        JPanel topBar = new JPanel(new MigLayout("insets 14 20 14 20", "[]push[]"));
        topBar.setBackground(Color.WHITE);
        pageTitle.setFont(Theme.HEADING);

        UserAccount user = Session.getInstance().getCurrentUser();
        JLabel who = new JLabel(user.getDisplayName() + "  \u00b7  " + user.getRole(),
                FontIcon.of(FontAwesomeSolid.USER_CIRCLE, 18, Theme.ACCENT), JLabel.RIGHT);
        who.setIconTextGap(8);
        who.setForeground(Theme.MUTED);

        topBar.add(pageTitle);
        topBar.add(who);

        content.setOpaque(false);
        content.add(buildHomePanel(), "home");
        content.add(memberListPanel, "members");
        content.add(membershipPanel, "memberships");
        content.add(paymentPanel, "payments");
        content.add(classPanel, "classes");
        content.add(trainerPanel, "trainers");
        content.add(attendancePanel, "attendance");

        main.add(topBar, "growx");
        main.add(content, "grow");
        return main;
    }

    private JPanel buildHomePanel() {
        JPanel home = new JPanel(new MigLayout("fill, wrap 4, gap 15, insets 20",
                "[grow][grow][grow][grow]", "[]20[grow]"));
        home.setOpaque(false);
        home.add(membersCard, "grow, h 92!");
        home.add(activeCard, "grow, h 92!");
        home.add(checkInsCard, "grow, h 92!");
        home.add(revenueCard, "grow, h 92!");

        JPanel hint = new JPanel(new MigLayout("insets 20"));
        hint.setBackground(Color.WHITE);
        JLabel label = new JLabel("Pick a section from the sidebar to get started.");
        label.setForeground(Theme.MUTED);
        hint.add(label);
        home.add(hint, "span 4, grow");
        return home;
    }

    private void buildNavigation() {
        Session session = Session.getInstance();
        addNav("Dashboard", FontAwesomeSolid.TACHOMETER_ALT, "home", true);
        addNav("Members", FontAwesomeSolid.USERS, "members", true);
        addNav("Memberships", FontAwesomeSolid.ID_CARD, "memberships", true);
        addNav("Payments", FontAwesomeSolid.CREDIT_CARD, "payments",
                session.hasRole(UserAccount.Role.ADMIN, UserAccount.Role.STAFF));
        addNav("Classes", FontAwesomeSolid.CALENDAR_ALT, "classes", true);
        addNav("Trainers", FontAwesomeSolid.CHALKBOARD_TEACHER, "trainers",
                session.hasRole(UserAccount.Role.ADMIN));
        addNav("Attendance", FontAwesomeSolid.CLIPBOARD_CHECK, "attendance", true);
        if (!navButtons.isEmpty()) select(navButtons.get(0), "home", "Dashboard");
    }

    private void addNav(String label, Ikon icon, String card, boolean visible) {
        if (!visible) return;
        SidebarButton button = new SidebarButton(label, icon);
        button.addActionListener(e -> select(button, card, label));
        navButtons.add(button);
        navBox.add(button, "growx, h 42!");
    }

    private void select(SidebarButton button, String card, String title) {
        navButtons.forEach(b -> b.setActive(b == button));
        cards.show(content, card);
        pageTitle.setText(title);
        switch (card) {
            case "home" -> refreshStats();
            case "members" -> memberListPanel.reload();
            case "memberships" -> membershipPanel.reload();
            case "payments" -> paymentPanel.reload();
            case "classes" -> classPanel.reload();
            case "trainers" -> trainerPanel.reload();
            case "attendance" -> attendancePanel.reload();
            default -> { }
        }
    }

    private void refreshStats() {
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                DashboardDAO dao = new DashboardDAO();
                dao.expireOverdueMemberships();
                return new Object[]{dao.countMembers(), dao.countActiveMemberships(),
                        dao.countTodayCheckIns(), dao.monthlyRevenue()};
            }
            @Override protected void done() {
                try {
                    Object[] v = get();
                    membersCard.setValue(String.valueOf(v[0]));
                    activeCard.setValue(String.valueOf(v[1]));
                    checkInsCard.setValue(String.valueOf(v[2]));
                    revenueCard.setValue("$" + ((BigDecimal) v[3]).setScale(2, java.math.RoundingMode.HALF_UP));
                } catch (Exception ignored) {
                    membersCard.setValue("\u2014");
                }
            }
        }.execute();
    }

    private void signOut() {
        Session.getInstance().clear();
        DBConnection.close();
        dispose();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
