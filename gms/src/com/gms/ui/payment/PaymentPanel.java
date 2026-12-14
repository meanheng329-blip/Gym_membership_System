package com.gms.ui.payment;

import com.gms.dao.MemberDAO;
import com.gms.dao.PaymentDAO;
import com.gms.model.Member;
import com.gms.model.Payment;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PaymentPanel extends JPanel {

    private final PaymentDAO dao = new PaymentDAO();
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JComboBox<Member> memberFilter = new JComboBox<>();
    private final JTextField fromField = new JTextField(9);
    private final JTextField toField = new JTextField(9);
    private final JLabel statusLine = new JLabel(" ");

    public PaymentPanel() {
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
        JPanel bar = new JPanel(new MigLayout("insets 0, gap 8", "[180!][][100!][][100!][]push[][]"));
        bar.setOpaque(false);

        fromField.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        toField.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        fromField.setText(LocalDate.now().withDayOfMonth(1).format(UiUtils.DATE));
        toField.setText(LocalDate.now().format(UiUtils.DATE));
        memberFilter.addActionListener(e -> reload());

        JButton apply = new JButton("Apply", FontIcon.of(FontAwesomeSolid.FILTER, 14, Theme.ACCENT));
        apply.addActionListener(e -> reload());

        JButton clear = new JButton("Clear dates");
        clear.addActionListener(e -> { fromField.setText(""); toField.setText(""); reload(); });

        JButton record = UiUtils.primary("Record payment",
                FontIcon.of(FontAwesomeSolid.PLUS, 14, Color.WHITE));
        record.addActionListener(e -> { if (PaymentFormPanel.showDialog(this)) reload(); });

        JButton refund = new JButton("Mark refunded",
                FontIcon.of(FontAwesomeSolid.UNDO, 14, Theme.DANGER));
        refund.addActionListener(e -> markRefunded());

        boolean canWrite = Session.getInstance()
                .hasRole(UserAccount.Role.ADMIN, UserAccount.Role.STAFF);
        record.setVisible(canWrite);
        refund.setVisible(Session.getInstance().hasRole(UserAccount.Role.ADMIN));

        bar.add(memberFilter, "h 34!");
        bar.add(new JLabel("From"));
        bar.add(fromField, "h 34!");
        bar.add(new JLabel("To"));
        bar.add(toField, "h 34!");
        bar.add(apply, "h 34!");
        bar.add(record, "h 34!");
        bar.add(refund, "h 34!");
        bar.add(clear, "h 34!, newline, skip 5");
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
        LocalDate from = UiUtils.parseDate(fromField.getText());
        LocalDate to = UiUtils.parseDate(toField.getText());

        if (from != null && to != null && from.isAfter(to)) {
            info("'From' date is after 'To' date.");
            return;
        }

        new SwingWorker<List<Payment>, Void>() {
            @Override protected List<Payment> doInBackground() throws Exception {
                return dao.filter(memberId, from, to);
            }
            @Override protected void done() {
                try {
                    List<Payment> rows = get();
                    model.setRows(rows);
                    BigDecimal total = dao.totalOf(rows);
                    statusLine.setForeground(Theme.MUTED);
                    statusLine.setText(rows.size() + " payment(s) \u00b7 collected: $"
                            + total.setScale(2, java.math.RoundingMode.HALF_UP));
                } catch (Exception ex) {
                    info("Load failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void markRefunded() {
        int row = table.getSelectedRow();
        if (row < 0) { info("Select a payment first."); return; }
        Payment p = model.rowAt(table.convertRowIndexToModel(row));
        if (p.getStatus() == Payment.Status.REFUNDED) { info("Already refunded."); return; }
        int choice = JOptionPane.showConfirmDialog(this,
                "Mark payment #" + p.getId() + " ($" + p.getAmount() + ") as refunded?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            dao.updateStatus(p.getId(), Payment.Status.REFUNDED);
            reload();
        } catch (Exception ex) {
            info("Update failed: " + ex.getMessage());
        }
    }

    private void info(String message) {
        statusLine.setText(message);
        statusLine.setForeground(Theme.DANGER);
    }

    private static class Model extends AbstractTableModel {
        private final String[] columns = {"ID", "Member", "Plan", "Amount", "Date", "Method", "Status"};
        private List<Payment> rows = new ArrayList<>();

        void setRows(List<Payment> rows) { this.rows = rows; fireTableDataChanged(); }
        Payment rowAt(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            Payment p = rows.get(r);
            return switch (c) {
                case 0 -> p.getId();
                case 1 -> p.getMemberName();
                case 2 -> p.getPlanName();
                case 3 -> "$" + p.getAmount().setScale(2, java.math.RoundingMode.HALF_UP);
                case 4 -> UiUtils.fmt(p.getPaymentDate());
                case 5 -> p.getMethod().name();
                default -> p.getStatus().name();
            };
        }
    }
}
