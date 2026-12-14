package com.gms.ui.portal;

import com.gms.dao.AttendanceDAO;
import com.gms.dao.BookingDAO;
import com.gms.dao.MemberDAO;
import com.gms.dao.MembershipDAO;
import com.gms.model.Booking;
import com.gms.model.Member;
import com.gms.model.Membership;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import com.gms.ui.components.CardPanel;
import com.gms.ui.components.StatCard;
import com.gms.ui.components.StatusBadge;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

public class MyOverviewPanel extends JPanel implements PortalSection {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[\\w.-]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s()]{7,20}$");

    private final int memberId;
    private final MemberDAO memberDAO = new MemberDAO();

    private final StatCard planCard = new StatCard("Current plan", FontAwesomeSolid.ID_CARD, Theme.ACCENT);
    private final StatCard daysCard = new StatCard("Days remaining", FontAwesomeSolid.HOURGLASS_HALF, new Color(0xB07300));
    private final StatCard visitsCard = new StatCard("Visits this month", FontAwesomeSolid.DOOR_OPEN, new Color(0x185FA5));
    private final StatCard classesCard = new StatCard("Classes booked", FontAwesomeSolid.CALENDAR_CHECK, Theme.SUCCESS);

    private final JLabel nameLabel = new JLabel("\u2014");
    private final JLabel emailLabel = new JLabel("\u2014");
    private final JLabel phoneLabel = new JLabel("\u2014");
    private final JLabel joinedLabel = new JLabel("\u2014");
    private final StatusBadge statusBadge = new StatusBadge("");
    private final JPanel nextUpBox = new JPanel(new MigLayout("wrap 1, insets 0, gap 6", "[grow]"));
    private final JLabel messageLabel = new JLabel(" ");

    private Member member;

    public MyOverviewPanel(int memberId) {
        this.memberId = memberId;
        setLayout(new MigLayout("fill, wrap 4, gap 15, insets 20",
                "[grow][grow][grow][grow]", "[]15[grow][]"));
        setOpaque(false);

        add(planCard, "grow, h 92!");
        add(daysCard, "grow, h 92!");
        add(visitsCard, "grow, h 92!");
        add(classesCard, "grow, h 92!");
        add(buildProfileCard(), "span 2, grow");
        add(buildNextUpCard(), "span 2, grow");
        add(messageLabel, "span 4, growx");

        messageLabel.setForeground(Theme.MUTED);
        reload();
    }

    private JPanel buildProfileCard() {
        CardPanel card = new CardPanel("wrap 2, insets 20, gap 10", "[110!][grow]");
        JLabel heading = new JLabel("My details", FontIcon.of(FontAwesomeSolid.USER, 16, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.SUBHEAD);
        heading.setIconTextGap(10);

        JButton edit = new JButton("Edit contact info",
                FontIcon.of(FontAwesomeSolid.PEN, 13, Theme.ACCENT));
        edit.addActionListener(e -> editContact());

        card.add(heading, "span 2, gapbottom 6");
        card.add(muted("Name"));   card.add(nameLabel);
        card.add(muted("Email"));  card.add(emailLabel);
        card.add(muted("Phone"));  card.add(phoneLabel);
        card.add(muted("Joined")); card.add(joinedLabel);
        card.add(muted("Status")); card.add(statusBadge);
        card.add(edit, "span 2, gaptop 10, align left");
        return card;
    }

    private JPanel buildNextUpCard() {
        CardPanel card = new CardPanel("wrap 1, insets 20, gap 10", "[grow]");
        JLabel heading = new JLabel("Coming up", FontIcon.of(FontAwesomeSolid.CALENDAR_ALT, 16, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.SUBHEAD);
        heading.setIconTextGap(10);
        nextUpBox.setOpaque(false);
        card.add(heading, "gapbottom 6");
        card.add(nextUpBox, "growx");
        return card;
    }

    @Override public void reload() {
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                Member m = memberDAO.findById(memberId);
                Membership active = new MembershipDAO().findActiveByMember(memberId);
                AttendanceDAO att = new AttendanceDAO();
                List<Booking> upcoming = new BookingDAO().findUpcomingByMember(memberId);
                return new Object[]{m, active, att.countThisMonth(memberId), upcoming};
            }
            @SuppressWarnings("unchecked")
            @Override protected void done() {
                try {
                    Object[] v = get();
                    member = (Member) v[0];
                    Membership active = (Membership) v[1];
                    List<Booking> upcoming = (List<Booking>) v[3];

                    planCard.setValue(active == null ? "None" : active.getPlanName());
                    daysCard.setValue(active == null ? "\u2014"
                            : Math.max(0, active.daysRemaining()) + " d");
                    visitsCard.setValue(String.valueOf(v[2]));
                    classesCard.setValue(String.valueOf(upcoming.size()));

                    if (member != null) {
                        nameLabel.setText(member.getFullName());
                        emailLabel.setText(nz(member.getEmail()));
                        phoneLabel.setText(nz(member.getPhone()));
                        joinedLabel.setText(UiUtils.fmt(member.getJoinDate()));
                        statusBadge.setStatus(member.getStatus().name());
                    }

                    nextUpBox.removeAll();
                    if (upcoming.isEmpty()) {
                        nextUpBox.add(muted("No classes booked. Head to Classes to reserve a spot."));
                    } else {
                        upcoming.stream().limit(4).forEach(b -> {
                            JLabel line = new JLabel(b.getClassName() + "  \u00b7  "
                                    + b.getClassTime().format(DT));
                            line.setIcon(FontIcon.of(FontAwesomeSolid.CIRCLE, 8, Theme.ACCENT));
                            line.setIconTextGap(10);
                            nextUpBox.add(line, "growx");
                        });
                    }
                    if (active != null && active.daysRemaining() >= 0 && active.daysRemaining() <= 7) {
                        messageLabel.setForeground(new Color(0xB07300));
                        messageLabel.setText("Your membership ends in " + active.daysRemaining()
                                + " day(s) \u2014 see reception to renew.");
                    } else {
                        messageLabel.setForeground(Theme.MUTED);
                        messageLabel.setText(" ");
                    }
                    nextUpBox.revalidate();
                    nextUpBox.repaint();
                } catch (Exception ex) {
                    messageLabel.setForeground(Theme.DANGER);
                    messageLabel.setText("Could not load your details: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void editContact() {
        if (member == null) return;
        JTextField email = new JTextField(nz2(member.getEmail()), 18);
        JTextField phone = new JTextField(nz2(member.getPhone()), 18);

        JPanel form = new JPanel(new MigLayout("wrap 2, gap 10, insets 15", "[70!][grow, fill]"));
        form.add(new JLabel("Email")); form.add(email);
        form.add(new JLabel("Phone")); form.add(phone);

        int choice = JOptionPane.showConfirmDialog(this, form, "Update my contact info",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        String mail = email.getText().trim();
        String tel = phone.getText().trim();
        if (!mail.isEmpty() && !EMAIL.matcher(mail).matches()) { warn("That email doesn't look valid."); return; }
        if (!tel.isEmpty() && !PHONE.matcher(tel).matches()) { warn("Phone must be 7-20 digits."); return; }

        try {
            if (!mail.isEmpty() && memberDAO.emailTaken(mail, member.getId())) {
                warn("That email is already registered to another member.");
                return;
            }
            member.setEmail(mail.isEmpty() ? null : mail);
            member.setPhone(tel.isEmpty() ? null : tel);
            memberDAO.update(member);
            reload();
        } catch (Exception ex) {
            warn("Update failed: " + ex.getMessage());
        }
    }

    private void warn(String message) {
        messageLabel.setForeground(Theme.DANGER);
        messageLabel.setText(message);
    }

    private JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.MUTED);
        return l;
    }

    private static String nz(String s) { return s == null || s.isBlank() ? "\u2014" : s; }
    private static String nz2(String s) { return s == null ? "" : s; }
}
