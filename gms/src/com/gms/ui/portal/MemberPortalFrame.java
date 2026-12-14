package com.gms.ui.portal;

import com.gms.db.DBConnection;
import com.gms.model.UserAccount;
import com.gms.session.Session;
import com.gms.ui.Theme;
import com.gms.ui.auth.LoginFrame;
import com.gms.ui.components.SidebarButton;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Self-service window shown to accounts with the MEMBER role. */
public class MemberPortalFrame extends JFrame {

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navBox = new JPanel(new MigLayout("wrap 1, fillx, insets 8 0 8 0, gap 2", "[grow]"));
    private final List<SidebarButton> navButtons = new ArrayList<>();
    private final Map<String, PortalSection> sections = new HashMap<>();
    private final JLabel pageTitle = new JLabel("Overview");

    public MemberPortalFrame() {
        setTitle("GMS \u2014 My account");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1120, 700);
        setMinimumSize(new Dimension(940, 600));
        setLocationRelativeTo(null);

        UserAccount user = Session.getInstance().getCurrentUser();
        if (user == null || user.getMemberId() == null) {
            setContentPane(buildUnlinkedNotice());
            return;
        }

        int memberId = user.getMemberId();
        JPanel root = new JPanel(new MigLayout("fill, insets 0", "[220!][grow]", "[grow]"));
        root.add(buildSidebar(), "grow");
        root.add(buildMain(memberId), "grow");
        setContentPane(root);
        buildNavigation();
    }

    private JPanel buildUnlinkedNotice() {
        JPanel p = new JPanel(new MigLayout("fill, wrap 1, insets 40", "[center, grow]", "push[]10[]push"));
        p.setBackground(new Color(0xF2F5F4));
        JLabel icon = new JLabel(FontIcon.of(FontAwesomeSolid.USER_SLASH, 46, Theme.MUTED));
        JLabel msg = new JLabel("This account isn't linked to a member record.");
        msg.setFont(Theme.SUBHEAD);
        JLabel hint = new JLabel("Ask reception to set the member_id on your login.");
        hint.setForeground(Theme.MUTED);
        p.add(icon, "align center");
        p.add(msg, "align center");
        p.add(hint, "align center");
        return p;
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

        JButton logout = new JButton("Sign out",
                FontIcon.of(FontAwesomeSolid.SIGN_OUT_ALT, 14, new Color(0xC7D8D2)));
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

    private JPanel buildMain(int memberId) {
        JPanel main = new JPanel(new MigLayout("fill, wrap 1, insets 0", "[grow]", "[]0[grow]"));
        main.setBackground(new Color(0xF2F5F4));

        JPanel topBar = new JPanel(new MigLayout("insets 14 20 14 20", "[]push[]"));
        topBar.setBackground(Color.WHITE);
        pageTitle.setFont(Theme.HEADING);

        UserAccount user = Session.getInstance().getCurrentUser();
        JLabel who = new JLabel(user.getDisplayName() + "  \u00b7  Member",
                FontIcon.of(FontAwesomeSolid.USER_CIRCLE, 18, Theme.ACCENT), JLabel.RIGHT);
        who.setIconTextGap(8);
        who.setForeground(Theme.MUTED);

        topBar.add(pageTitle);
        topBar.add(who);

        content.setOpaque(false);
        register("overview", new MyOverviewPanel(memberId));
        register("membership", new MyMembershipPanel(memberId));
        register("attendance", new MyAttendancePanel(memberId));
        register("classes", new MyClassesPanel(memberId));
        register("plans", new PlansPanel(memberId));

        main.add(topBar, "growx");
        main.add(content, "grow");
        return main;
    }

    private void register(String key, PortalSection section) {
        sections.put(key, section);
        content.add((Component) section, key);
    }

    private void buildNavigation() {
        addNav("Overview", FontAwesomeSolid.HOME, "overview");
        addNav("My membership", FontAwesomeSolid.ID_CARD, "membership");
        addNav("My attendance", FontAwesomeSolid.CLIPBOARD_CHECK, "attendance");
        addNav("Classes", FontAwesomeSolid.CALENDAR_ALT, "classes");
        addNav("Plans", FontAwesomeSolid.TAGS, "plans");
        if (!navButtons.isEmpty()) select(navButtons.get(0), "overview", "Overview");
    }

    private void addNav(String label, Ikon icon, String card) {
        SidebarButton button = new SidebarButton(label, icon);
        button.addActionListener(e -> select(button, card, label));
        navButtons.add(button);
        navBox.add(button, "growx, h 42!");
    }

    private void select(SidebarButton button, String card, String title) {
        navButtons.forEach(b -> b.setActive(b == button));
        cards.show(content, card);
        pageTitle.setText(title);
        PortalSection section = sections.get(card);
        if (section != null) section.reload();
    }

    private void signOut() {
        Session.getInstance().clear();
        DBConnection.close();
        dispose();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
