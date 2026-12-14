package com.gms.ui.trainer;

import com.gms.dao.TrainerDAO;
import com.gms.model.Trainer;
import com.gms.model.UserAccount;
import com.gms.session.Session;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class TrainerPanel extends JPanel {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[\\w.-]{2,}$");

    private final TrainerDAO dao = new TrainerDAO();
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JLabel statusLine = new JLabel(" ");

    public TrainerPanel() {
        setLayout(new MigLayout("fill, wrap 1, gap 10, insets 15", "[grow]", "[]10[grow][]"));
        setOpaque(false);
        add(buildToolbar(), "growx");
        add(UiUtils.framed(table), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(table);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        reload();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new MigLayout("insets 0, gap 8", "push[][][]"));
        bar.setOpaque(false);

        JButton add = UiUtils.primary("Add trainer",
                FontIcon.of(FontAwesomeSolid.USER_PLUS, 14, Color.WHITE));
        add.addActionListener(e -> openForm(null));

        JButton edit = new JButton("Edit", FontIcon.of(FontAwesomeSolid.EDIT, 14, Theme.ACCENT));
        edit.addActionListener(e -> {
            Trainer t = selected();
            if (t == null) info("Select a trainer first."); else openForm(t);
        });

        JButton delete = new JButton("Delete", FontIcon.of(FontAwesomeSolid.TRASH, 14, Theme.DANGER));
        delete.addActionListener(e -> deleteSelected());

        boolean admin = Session.getInstance().hasRole(UserAccount.Role.ADMIN);
        add.setVisible(admin);
        edit.setVisible(admin);
        delete.setVisible(admin);

        bar.add(add, "h 34!");
        bar.add(edit, "h 34!");
        bar.add(delete, "h 34!");
        return bar;
    }

    public void reload() {
        new SwingWorker<List<Trainer>, Void>() {
            @Override protected List<Trainer> doInBackground() throws Exception { return dao.findAll(); }
            @Override protected void done() {
                try {
                    List<Trainer> rows = get();
                    model.setRows(rows);
                    statusLine.setForeground(Theme.MUTED);
                    statusLine.setText(rows.size() + " trainer(s)");
                } catch (Exception ex) {
                    info("Load failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void openForm(Trainer existing) {
        Trainer t = existing == null ? new Trainer() : existing;

        JTextField name = new JTextField(t.getFullName() == null ? "" : t.getFullName(), 18);
        JTextField spec = new JTextField(t.getSpecialization() == null ? "" : t.getSpecialization(), 18);
        JTextField phone = new JTextField(t.getPhone() == null ? "" : t.getPhone(), 18);
        JTextField email = new JTextField(t.getEmail() == null ? "" : t.getEmail(), 18);

        JPanel form = new JPanel(new MigLayout("wrap 2, gap 10, insets 15", "[110!][grow, fill]"));
        form.add(new JLabel("Full name *"));    form.add(name);
        form.add(new JLabel("Specialization")); form.add(spec);
        form.add(new JLabel("Phone"));          form.add(phone);
        form.add(new JLabel("Email"));          form.add(email);

        int choice = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add trainer" : "Edit trainer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        if (name.getText().trim().length() < 2) { info("Full name is required."); return; }
        String mail = email.getText().trim();
        if (!mail.isEmpty() && !EMAIL.matcher(mail).matches()) { info("Email format looks invalid."); return; }

        t.setFullName(name.getText().trim());
        t.setSpecialization(emptyToNull(spec.getText()));
        t.setPhone(emptyToNull(phone.getText()));
        t.setEmail(emptyToNull(mail));

        try {
            if (t.getId() == 0) dao.insert(t); else dao.update(t);
            reload();
        } catch (Exception ex) {
            info("Save failed: " + ex.getMessage());
        }
    }

    private void deleteSelected() {
        Trainer t = selected();
        if (t == null) { info("Select a trainer first."); return; }
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete " + t.getFullName() + "? Their classes become unassigned.",
                "Confirm delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;
        try {
            dao.delete(t.getId());
            reload();
        } catch (Exception ex) {
            info("Delete failed: " + ex.getMessage());
        }
    }

    private Trainer selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.rowAt(table.convertRowIndexToModel(row));
    }

    private void info(String message) {
        statusLine.setText(message);
        statusLine.setForeground(Theme.DANGER);
    }

    private static String emptyToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private static class Model extends AbstractTableModel {
        private final String[] columns = {"ID", "Full name", "Specialization", "Phone", "Email"};
        private List<Trainer> rows = new ArrayList<>();

        void setRows(List<Trainer> rows) { this.rows = rows; fireTableDataChanged(); }
        Trainer rowAt(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            Trainer t = rows.get(r);
            return switch (c) {
                case 0 -> t.getId();
                case 1 -> t.getFullName();
                case 2 -> t.getSpecialization() == null ? "\u2014" : t.getSpecialization();
                case 3 -> t.getPhone() == null ? "\u2014" : t.getPhone();
                default -> t.getEmail() == null ? "\u2014" : t.getEmail();
            };
        }
    }
}
