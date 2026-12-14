package com.gms.ui.portal;

import com.gms.dao.AttendanceDAO;
import com.gms.dao.MembershipDAO;
import com.gms.model.Attendance;
import com.gms.model.Membership;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import com.gms.ui.components.CardPanel;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MyAttendancePanel extends JPanel implements PortalSection {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final int memberId;
    private final AttendanceDAO dao = new AttendanceDAO();

    private final JButton actionButton = new JButton("Check in");
    private final JLabel stateLabel = new JLabel("\u2014");
    private final JLabel monthLabel = new JLabel("\u2014");
    private final JLabel totalLabel = new JLabel("\u2014");
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JLabel statusLine = new JLabel(" ");

    private Attendance openSession;

    public MyAttendancePanel(int memberId) {
        this.memberId = memberId;
        setLayout(new MigLayout("fill, wrap 1, gap 15, insets 20", "[grow]", "[]15[grow][]"));
        setOpaque(false);

        add(buildCheckInCard(), "growx");
        add(UiUtils.framed(table), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(table);
        reload();
    }

    private JPanel buildCheckInCard() {
        CardPanel card = new CardPanel("insets 20, gap 20", "[grow][]");
        JPanel left = new JPanel(new MigLayout("wrap 2, insets 0, gap 8", "[120!][grow]"));
        left.setOpaque(false);

        JLabel heading = new JLabel("Gym access", FontIcon.of(FontAwesomeSolid.DOOR_OPEN, 16, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.SUBHEAD);
        heading.setIconTextGap(10);

        stateLabel.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 15));

        left.add(heading, "span 2, gapbottom 6");
        left.add(muted("Right now"));         left.add(stateLabel);
        left.add(muted("Visits this month")); left.add(monthLabel);
        left.add(muted("Visits all time"));   left.add(totalLabel);

        actionButton.setForeground(Color.WHITE);
        actionButton.setBackground(Theme.ACCENT);
        actionButton.setFocusPainted(false);
        actionButton.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 14));
        actionButton.addActionListener(e -> toggle());

        card.add(left, "grow");
        card.add(actionButton, "w 180!, h 46!, aligny center");
        return card;
    }

    private void toggle() {
        try {
            if (openSession != null) {
                dao.checkOut(openSession.getId());
                note("Checked out. See you next time.");
            } else {
                Membership active = new MembershipDAO().findActiveByMember(memberId);
                if (active == null) {
                    JOptionPane.showMessageDialog(this,
                            "You don't have an active membership right now.\n"
                                    + "Please see reception before checking in.",
                            "No active membership", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                dao.checkIn(memberId);
                note("Checked in. Have a good session.");
            }
            reload();
        } catch (Exception ex) {
            warn("Action failed: " + ex.getMessage());
        }
    }

    @Override public void reload() {
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                return new Object[]{
                        dao.findOpenSession(memberId),
                        dao.countThisMonth(memberId),
                        dao.countTotal(memberId),
                        dao.findByMember(memberId, 50)};
            }
            @SuppressWarnings("unchecked")
            @Override protected void done() {
                try {
                    Object[] v = get();
                    openSession = (Attendance) v[0];
                    monthLabel.setText(String.valueOf(v[1]));
                    totalLabel.setText(String.valueOf(v[2]));
                    model.setRows((List<Attendance>) v[3]);

                    boolean onSite = openSession != null;
                    stateLabel.setText(onSite
                            ? "On site since " + openSession.getCheckIn().format(TIME)
                            : "Not checked in");
                    stateLabel.setForeground(onSite ? Theme.SUCCESS : Theme.MUTED);
                    actionButton.setText(onSite ? "Check out" : "Check in");
                    actionButton.setBackground(onSite ? new Color(0xB07300) : Theme.ACCENT);
                    actionButton.setIcon(FontIcon.of(onSite
                            ? FontAwesomeSolid.SIGN_OUT_ALT : FontAwesomeSolid.SIGN_IN_ALT, 14, Color.WHITE));
                } catch (Exception ex) {
                    warn("Load failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void note(String message) {
        statusLine.setForeground(Theme.MUTED);
        statusLine.setText(message);
    }

    private void warn(String message) {
        statusLine.setForeground(Theme.DANGER);
        statusLine.setText(message);
    }

    private JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.MUTED);
        return l;
    }

    private static class Model extends AbstractTableModel {
        private final String[] columns = {"Date", "Check in", "Check out", "Duration"};
        private List<Attendance> rows = new ArrayList<>();
        void setRows(List<Attendance> rows) { this.rows = rows; fireTableDataChanged(); }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Object getValueAt(int r, int c) {
            Attendance a = rows.get(r);
            return switch (c) {
                case 0 -> a.getCheckIn().format(DAY);
                case 1 -> a.getCheckIn().format(TIME);
                case 2 -> a.getCheckOut() == null ? "still on site" : a.getCheckOut().format(TIME);
                default -> a.durationText();
            };
        }
    }
}
