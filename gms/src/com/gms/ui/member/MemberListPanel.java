package com.gms.ui.member;

import com.gms.dao.MemberDAO;
import com.gms.model.Member;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MemberListPanel extends JPanel {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final MemberDAO dao = new MemberDAO();
    private final MemberTableModel model = new MemberTableModel();
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField(18);
    private final JLabel statusLine = new JLabel(" ");

    public MemberListPanel() {
        setLayout(new MigLayout("fill, wrap 1, gap 10, insets 15", "[grow]", "[]10[grow][]"));
        setOpaque(false);
        add(buildToolbar(), "growx");
        add(UiUtils.framed(table), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(table);
        table.getColumnModel().getColumn(model.getColumnCount() - 1)
                .setCellRenderer(new StatusBadge.Renderer());
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        reload();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new MigLayout("insets 0, gap 8", "[200!][]push[][][]"));
        bar.setOpaque(false);

        searchField.putClientProperty("JTextField.placeholderText", "Search name, email, phone");
        searchField.putClientProperty("JTextField.leadingIcon",
                FontIcon.of(FontAwesomeSolid.SEARCH, 14, Theme.MUTED));
        searchField.addActionListener(e -> reload());

        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> reload());

        JButton add = UiUtils.primary("Add member",
                FontIcon.of(FontAwesomeSolid.USER_PLUS, 14, Color.WHITE));
        add.addActionListener(e -> openForm(null));

        JButton edit = new JButton("Edit", FontIcon.of(FontAwesomeSolid.EDIT, 14, Theme.ACCENT));
        edit.addActionListener(e -> {
            Member selected = selected();
            if (selected == null) info("Select a member first.");
            else openForm(selected);
        });

        JButton delete = new JButton("Delete", FontIcon.of(FontAwesomeSolid.TRASH, 14, Theme.DANGER));
        delete.addActionListener(e -> deleteSelected());

        boolean canWrite = Session.getInstance()
                .hasRole(UserAccount.Role.ADMIN, UserAccount.Role.STAFF);
        add.setVisible(canWrite);
        edit.setVisible(canWrite);
        delete.setVisible(Session.getInstance().hasRole(UserAccount.Role.ADMIN));

        bar.add(searchField, "h 34!");
        bar.add(searchBtn, "h 34!");
        bar.add(add, "h 34!");
        bar.add(edit, "h 34!");
        bar.add(delete, "h 34!");
        return bar;
    }

    public void reload() {
        String keyword = searchField.getText();
        new SwingWorker<List<Member>, Void>() {
            @Override protected List<Member> doInBackground() throws Exception {
                return dao.search(keyword);
            }
            @Override protected void done() {
                try {
                    List<Member> rows = get();
                    model.setRows(rows);
                    statusLine.setText(rows.size() + " member(s)");
                    statusLine.setForeground(Theme.MUTED);
                } catch (Exception ex) {
                    info("Could not load members: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void openForm(Member existing) {
        Member result = MemberFormPanel.showDialog(this, existing);
        if (result != null) reload();
    }

    private void deleteSelected() {
        Member m = selected();
        if (m == null) { info("Select a member first."); return; }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete " + m.getFullName() + "? Their memberships, payments and bookings go too.",
                "Confirm delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            dao.delete(m.getId());
            reload();
        } catch (Exception ex) {
            info("Delete failed: " + ex.getMessage());
        }
    }

    private Member selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.rowAt(table.convertRowIndexToModel(row));
    }

    private void info(String message) {
        statusLine.setText(message);
        statusLine.setForeground(Theme.DANGER);
    }

    private static class MemberTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Full name", "Email", "Phone", "Date of birth", "Joined", "Status"};
        private List<Member> rows = new ArrayList<>();

        void setRows(List<Member> rows) { this.rows = rows; fireTableDataChanged(); }
        Member rowAt(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            Member m = rows.get(r);
            return switch (c) {
                case 0 -> m.getId();
                case 1 -> m.getFullName();
                case 2 -> m.getEmail() == null ? "\u2014" : m.getEmail();
                case 3 -> m.getPhone() == null ? "\u2014" : m.getPhone();
                case 4 -> m.getDateOfBirth() == null ? "\u2014" : m.getDateOfBirth().format(FMT);
                case 5 -> m.getJoinDate() == null ? "\u2014" : m.getJoinDate().format(FMT);
                default -> m.getStatus().name();
            };
        }
    }
}
