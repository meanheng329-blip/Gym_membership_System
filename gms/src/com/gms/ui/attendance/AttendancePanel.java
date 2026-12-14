package com.gms.ui.attendance;

import com.gms.dao.AttendanceDAO;
import com.gms.dao.MemberDAO;
import com.gms.dao.MembershipDAO;
import com.gms.model.Attendance;
import com.gms.model.Member;
import com.gms.model.Membership;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AttendancePanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final AttendanceDAO dao = new AttendanceDAO();
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JComboBox<Member> memberBox = new JComboBox<>();
    private final JTextField dayField = new JTextField(10);
    private final JButton actionButton = new JButton();
    private final JLabel statusLine = new JLabel(" ");

    private Attendance openSession;

    public AttendancePanel() {
        setLayout(new MigLayout("fill, wrap 1, gap 10, insets 15", "[grow]", "[]10[grow][]"));
        setOpaque(false);
        add(buildToolbar(), "growx");
        add(UiUtils.framed(table), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(table);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        loadMembers();
        reload();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new MigLayout("insets 0, gap 8", "[200!][]push[100!][][]"));
        bar.setOpaque(false);

        memberBox.addActionListener(e -> refreshActionButton());
        actionButton.addActionListener(e -> toggleCheck());
        actionButton.setForeground(Color.WHITE);
        actionButton.setBackground(Theme.ACCENT);
        actionButton.setFocusPainted(false);

        dayField.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        dayField.setText(LocalDate.now().format(UiUtils.DATE));
        dayField.addActionListener(e -> reload());

        JButton show = new JButton("Show day", FontIcon.of(FontAwesomeSolid.CALENDAR_DAY, 14, Theme.ACCENT));
        show.addActionListener(e -> reload());

        JButton today = new JButton("Today");
        today.addActionListener(e -> {
            dayField.setText(LocalDate.now().format(UiUtils.DATE));
            reload();
        });

        bar.add(memberBox, "h 34!");
        bar.add(actionButton, "h 34!, w 160!");
        bar.add(dayField, "h 34!");
        bar.add(show, "h 34!");
        bar.add(today, "h 34!");
        return bar;
    }

    private void loadMembers() {
        try {
            new MemberDAO().findAll().forEach(memberBox::addItem);
            refreshActionButton();
        } catch (Exception ex) {
            info("Could not load members: " + ex.getMessage());
        }
    }

    /** Flips the button between Check in and Check out based on the member's open session. */
    private void refreshActionButton() {
        Member m = (Member) memberBox.getSelectedItem();
        if (m == null) {
            actionButton.setEnabled(false);
            return;
        }
        try {
            openSession = dao.findOpenSession(m.getId());
            boolean onSite = openSession != null;
            actionButton.setEnabled(true);
            actionButton.setText(onSite ? "Check out" : "Check in");
            actionButton.setIcon(FontIcon.of(onSite
                    ? FontAwesomeSolid.SIGN_OUT_ALT : FontAwesomeSolid.SIGN_IN_ALT, 14, Color.WHITE));
            actionButton.setBackground(onSite ? new Color(0xB07300) : Theme.ACCENT);
        } catch (Exception ex) {
            info("Status check failed: " + ex.getMessage());
        }
    }

    private void toggleCheck() {
        Member m = (Member) memberBox.getSelectedItem();
        if (m == null) return;
        try {
            if (openSession != null) {
                dao.checkOut(openSession.getId());
                note(m.getFullName() + " checked out.");
                JOptionPane.showMessageDialog(this,
                        m.getFullName() + " has been checked out.",
                        "Check out", JOptionPane.INFORMATION_MESSAGE);
            } else {
                Membership active = new MembershipDAO().findActiveByMember(m.getId());
                if (active == null) {
                    int choice = JOptionPane.showConfirmDialog(this,
                            m.getFullName() + " has no active membership. Check in anyway?",
                            "No active membership", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                    if (choice != JOptionPane.YES_OPTION) return;
                }
                dao.checkIn(m.getId());
                note(m.getFullName() + " checked in.");
                JOptionPane.showMessageDialog(this,
                        m.getFullName() + " has been checked in.",
                        "Check in", JOptionPane.INFORMATION_MESSAGE);
            }
            dayField.setText(LocalDate.now().format(UiUtils.DATE));
            refreshActionButton();
            reload();
        } catch (Exception ex) {
            info("Action failed: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Action failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void reload() {
        LocalDate day = UiUtils.parseDate(dayField.getText());
        if (day == null) { info("Date must be yyyy-MM-dd."); return; }

        new SwingWorker<List<Attendance>, Void>() {
            @Override protected List<Attendance> doInBackground() throws Exception {
                return dao.findByDate(day);
            }
            @Override protected void done() {
                try {
                    List<Attendance> rows = get();
                    model.setRows(rows);
                    long onSite = rows.stream().filter(Attendance::isOnSite).count();
                    note(rows.size() + " check-in(s) on " + day + " \u00b7 " + onSite + " still on site");
                } catch (Exception ex) {
                    info("Load failed: " + ex.getMessage());
                }
            }
        }.execute();
        refreshActionButton();
    }

    private void note(String message) {
        statusLine.setText(message);
        statusLine.setForeground(Theme.MUTED);
    }

    private void info(String message) {
        statusLine.setText(message);
        statusLine.setForeground(Theme.DANGER);
    }

    private static class Model extends AbstractTableModel {
        private final String[] columns = {"ID", "Member", "Check in", "Check out", "Duration"};
        private List<Attendance> rows = new ArrayList<>();

        void setRows(List<Attendance> rows) { this.rows = rows; fireTableDataChanged(); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            Attendance a = rows.get(r);
            return switch (c) {
                case 0 -> a.getId();
                case 1 -> a.getMemberName();
                case 2 -> a.getCheckIn().format(TIME);
                case 3 -> a.getCheckOut() == null ? "on site" : a.getCheckOut().format(TIME);
                default -> a.durationText();
            };
        }
    }
}
