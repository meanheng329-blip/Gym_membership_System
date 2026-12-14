package com.gms.ui.membership;

import com.gms.dao.MemberDAO;
import com.gms.dao.MembershipDAO;
import com.gms.model.Member;
import com.gms.model.Membership;
import com.gms.model.UserAccount;
import com.gms.session.Session;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import com.gms.ui.components.StatusBadge;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MembershipPanel extends JPanel {

    private final MembershipDAO dao = new MembershipDAO();
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JComboBox<Member> memberFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter =
            new JComboBox<>(new String[]{"All statuses", "ACTIVE", "EXPIRED", "CANCELLED"});
    private final JLabel statusLine = new JLabel(" ");

    public MembershipPanel() {
        setLayout(new MigLayout("fill, wrap 1, gap 10, insets 15", "[grow]", "[]10[grow][]"));
        setOpaque(false);
        add(buildToolbar(), "growx");
        add(UiUtils.framed(table), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(table);
        table.getColumnModel().getColumn(model.getColumnCount() - 1)
                .setCellRenderer(new StatusBadge.Renderer());
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        loadFilters();
        reload();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new MigLayout("insets 0, gap 8", "[200!][150!][]push[][][]"));
        bar.setOpaque(false);

        memberFilter.addActionListener(e -> reload());
        statusFilter.addActionListener(e -> reload());

        JButton assign = UiUtils.primary("Assign plan",
                FontIcon.of(FontAwesomeSolid.PLUS, 14, Color.WHITE));
        assign.addActionListener(e -> {
            if (MembershipFormPanel.showDialog(this, null)) reload();
        });

        JButton renew = new JButton("Renew", FontIcon.of(FontAwesomeSolid.SYNC_ALT, 14, Theme.ACCENT));
        renew.addActionListener(e -> {
            Membership ms = selected();
            if (ms == null) { info("Select a membership first."); return; }
            if (MembershipFormPanel.showDialog(this, ms)) reload();
        });

        JButton cancel = new JButton("Cancel", FontIcon.of(FontAwesomeSolid.BAN, 14, Theme.DANGER));
        cancel.addActionListener(e -> cancelSelected());

        boolean canWrite = Session.getInstance()
                .hasRole(UserAccount.Role.ADMIN, UserAccount.Role.STAFF);
        assign.setVisible(canWrite);
        renew.setVisible(canWrite);
        cancel.setVisible(canWrite);

        bar.add(memberFilter, "h 34!");
        bar.add(statusFilter, "h 34!");
        bar.add(new JLabel());
        bar.add(assign, "h 34!");
        bar.add(renew, "h 34!");
        bar.add(cancel, "h 34!");
        return bar;
    }

    private void loadFilters() {
        try {
            Member all = new Member();
            all.setId(0);
            all.setFullName("All members");
            memberFilter.addItem(all);
            new MemberDAO().findAll().forEach(memberFilter::addItem);
        } catch (Exception ex) {
            info("Could not load members: " + ex.getMessage());
        }
    }

    public void reload() {
        Member m = (Member) memberFilter.getSelectedItem();
        int memberId = m == null ? 0 : m.getId();
        String status = statusFilter.getSelectedIndex() <= 0 ? null
                : (String) statusFilter.getSelectedItem();

        new SwingWorker<List<Membership>, Void>() {
            @Override protected List<Membership> doInBackground() throws Exception {
                return dao.filter(memberId, status);
            }
            @Override protected void done() {
                try {
                    List<Membership> rows = get();
                    model.setRows(rows);
                    long active = rows.stream()
                            .filter(x -> x.getStatus() == Membership.Status.ACTIVE).count();
                    statusLine.setForeground(Theme.MUTED);
                    statusLine.setText(rows.size() + " membership(s) \u00b7 " + active + " active");
                } catch (Exception ex) {
                    info("Load failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void cancelSelected() {
        Membership ms = selected();
        if (ms == null) { info("Select a membership first."); return; }
        if (ms.getStatus() == Membership.Status.CANCELLED) { info("Already cancelled."); return; }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel " + ms.getMemberName() + "'s " + ms.getPlanName() + " membership?",
                "Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            dao.cancel(ms.getId());
            reload();
        } catch (Exception ex) {
            info("Cancel failed: " + ex.getMessage());
        }
    }

    private Membership selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.rowAt(table.convertRowIndexToModel(row));
    }

    private void info(String message) {
        statusLine.setText(message);
        statusLine.setForeground(Theme.DANGER);
    }

    private static class Model extends AbstractTableModel {
        private final String[] columns = {"ID", "Member", "Plan", "Start", "End", "Days left", "Status"};
        private List<Membership> rows = new ArrayList<>();

        void setRows(List<Membership> rows) { this.rows = rows; fireTableDataChanged(); }
        Membership rowAt(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            Membership ms = rows.get(r);
            return switch (c) {
                case 0 -> ms.getId();
                case 1 -> ms.getMemberName();
                case 2 -> ms.getPlanName();
                case 3 -> UiUtils.fmt(ms.getStartDate());
                case 4 -> UiUtils.fmt(ms.getEndDate());
                case 5 -> ms.getStatus() == Membership.Status.ACTIVE
                        ? (ms.daysRemaining() < 0 ? "lapsed" : ms.daysRemaining() + " d") : "\u2014";
                default -> ms.getStatus().name();
            };
        }
    }
}
