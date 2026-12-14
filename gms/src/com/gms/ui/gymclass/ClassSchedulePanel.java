package com.gms.ui.gymclass;

import com.gms.dao.BookingDAO;
import com.gms.dao.GymClassDAO;
import com.gms.dao.MemberDAO;
import com.gms.dao.TrainerDAO;
import com.gms.model.GymClass;
import com.gms.model.Member;
import com.gms.model.Trainer;
import com.gms.model.UserAccount;
import com.gms.session.Session;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import com.gms.ui.components.CapacityCell;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class ClassSchedulePanel extends JPanel {

    static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final GymClassDAO classDAO = new GymClassDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JCheckBox upcomingOnly = new JCheckBox("Upcoming only", true);
    private final JLabel statusLine = new JLabel(" ");

    public ClassSchedulePanel() {
        setLayout(new MigLayout("fill, wrap 1, gap 10, insets 15", "[grow]", "[]10[grow][]"));
        setOpaque(false);
        add(buildToolbar(), "growx");
        add(UiUtils.framed(table), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(table);
        table.setRowHeight(44);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(model.getColumnCount() - 1)
                .setCellRenderer(new CapacityCell());
        reload();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new MigLayout("insets 0, gap 8", "[]push[][][][]"));
        bar.setOpaque(false);
        upcomingOnly.setOpaque(false);
        upcomingOnly.addActionListener(e -> reload());

        JButton add = UiUtils.primary("New class",
                FontIcon.of(FontAwesomeSolid.PLUS, 14, Color.WHITE));
        add.addActionListener(e -> openForm(null));

        JButton edit = new JButton("Edit", FontIcon.of(FontAwesomeSolid.EDIT, 14, Theme.ACCENT));
        edit.addActionListener(e -> {
            GymClass c = selected();
            if (c == null) info("Select a class first."); else openForm(c);
        });

        JButton assign = new JButton("Assign trainer",
                FontIcon.of(FontAwesomeSolid.CHALKBOARD_TEACHER, 14, Theme.ACCENT));
        assign.addActionListener(e -> assignTrainer());

        JButton book = new JButton("Book member",
                FontIcon.of(FontAwesomeSolid.CALENDAR_PLUS, 14, Theme.ACCENT));
        book.addActionListener(e -> bookMember());

        boolean canWrite = Session.getInstance()
                .hasRole(UserAccount.Role.ADMIN, UserAccount.Role.STAFF);
        add.setVisible(canWrite);
        edit.setVisible(canWrite);
        assign.setVisible(Session.getInstance().hasRole(UserAccount.Role.ADMIN));

        bar.add(upcomingOnly);
        bar.add(add, "h 34!");
        bar.add(edit, "h 34!");
        bar.add(assign, "h 34!");
        bar.add(book, "h 34!");
        return bar;
    }

    public void reload() {
        boolean upcoming = upcomingOnly.isSelected();
        new SwingWorker<List<GymClass>, Void>() {
            @Override protected List<GymClass> doInBackground() throws Exception {
                return upcoming ? classDAO.findUpcoming() : classDAO.findAll();
            }
            @Override protected void done() {
                try {
                    List<GymClass> rows = get();
                    model.setRows(rows);
                    long full = rows.stream().filter(GymClass::isFull).count();
                    statusLine.setForeground(Theme.MUTED);
                    statusLine.setText(rows.size() + " class(es) \u00b7 " + full + " at capacity");
                } catch (Exception ex) {
                    info("Load failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void openForm(GymClass existing) {
        GymClass c = existing == null ? new GymClass() : existing;

        JTextField name = new JTextField(c.getName() == null ? "" : c.getName(), 18);
        JSpinner capacity = new JSpinner(new SpinnerNumberModel(
                c.getCapacity() == 0 ? 20 : c.getCapacity(), 1, 500, 1));
        JTextField when = new JTextField(c.getScheduleTime() == null
                ? LocalDateTime.now().plusDays(1).withMinute(0).format(DT)
                : c.getScheduleTime().format(DT), 18);
        JComboBox<Trainer> trainerBox = new JComboBox<>();

        try {
            trainerBox.addItem(unassigned());
            new TrainerDAO().findAll().forEach(trainerBox::addItem);
            if (c.getTrainerId() != null) {
                for (int i = 0; i < trainerBox.getItemCount(); i++) {
                    if (trainerBox.getItemAt(i).getId() == c.getTrainerId()) {
                        trainerBox.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            info("Could not load trainers: " + ex.getMessage());
        }

        JPanel form = new JPanel(new MigLayout("wrap 2, gap 10, insets 15", "[110!][grow, fill]"));
        form.add(new JLabel("Class name *")); form.add(name);
        form.add(new JLabel("Capacity *"));   form.add(capacity);
        form.add(new JLabel("Schedule *"));   form.add(when);
        form.add(new JLabel("Trainer"));      form.add(trainerBox);
        form.add(new JLabel(""));             form.add(muted("Format: yyyy-MM-dd HH:mm"));

        int choice = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "New class" : "Edit class",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        if (name.getText().trim().length() < 2) { info("Class name is required."); return; }
        LocalDateTime schedule;
        try {
            schedule = LocalDateTime.parse(when.getText().trim(), DT);
        } catch (DateTimeParseException e) {
            info("Schedule must be yyyy-MM-dd HH:mm");
            return;
        }
        int newCapacity = (Integer) capacity.getValue();
        if (existing != null && newCapacity < c.getBookedCount()) {
            info("Capacity can't be below the " + c.getBookedCount() + " existing bookings.");
            return;
        }

        Trainer trainer = (Trainer) trainerBox.getSelectedItem();
        c.setName(name.getText().trim());
        c.setCapacity(newCapacity);
        c.setScheduleTime(schedule);
        c.setTrainerId(trainer == null || trainer.getId() == 0 ? null : trainer.getId());

        try {
            if (c.getId() == 0) classDAO.insert(c); else classDAO.update(c);
            reload();
        } catch (Exception ex) {
            info("Save failed: " + ex.getMessage());
        }
    }

    private void assignTrainer() {
        GymClass c = selected();
        if (c == null) { info("Select a class first."); return; }
        try {
            JComboBox<Trainer> box = new JComboBox<>();
            box.addItem(unassigned());
            new TrainerDAO().findAll().forEach(box::addItem);
            int choice = JOptionPane.showConfirmDialog(this, box,
                    "Assign trainer to " + c.getName(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            Trainer t = (Trainer) box.getSelectedItem();
            classDAO.assignTrainer(c.getId(), t == null ? null : t.getId());
            reload();
        } catch (Exception ex) {
            info("Assign failed: " + ex.getMessage());
        }
    }

    private void bookMember() {
        GymClass c = selected();
        if (c == null) { info("Select a class first."); return; }
        if (c.isFull()) { info("That class is already full."); return; }
        try {
            JComboBox<Member> box = new JComboBox<>();
            new MemberDAO().findAll().forEach(box::addItem);
            int choice = JOptionPane.showConfirmDialog(this, box,
                    "Book a seat in " + c.getName(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;

            Member m = (Member) box.getSelectedItem();
            if (m == null) return;
            if (bookingDAO.alreadyBooked(m.getId(), c.getId())) {
                info(m.getFullName() + " is already booked into that class.");
                return;
            }
            if (bookingDAO.book(m.getId(), c.getId())) {
                reload();
                statusLine.setForeground(Theme.MUTED);
                statusLine.setText("Booked " + m.getFullName() + " into " + c.getName() + ".");
            } else {
                info("That class filled up \u2014 booking rejected.");
                reload();
            }
        } catch (Exception ex) {
            info("Booking failed: " + ex.getMessage());
        }
    }

    private static Trainer unassigned() {
        Trainer none = new Trainer();
        none.setId(0);
        return none;
    }

    private JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.MUTED);
        return l;
    }

    private GymClass selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.rowAt(table.convertRowIndexToModel(row));
    }

    private void info(String message) {
        statusLine.setText(message);
        statusLine.setForeground(Theme.DANGER);
    }

    private static class Model extends AbstractTableModel {
        private final String[] columns = {"ID", "Class", "Trainer", "Schedule", "Capacity"};
        private List<GymClass> rows = new ArrayList<>();

        void setRows(List<GymClass> rows) { this.rows = rows; fireTableDataChanged(); }
        GymClass rowAt(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }

        @Override public Object getValueAt(int r, int c) {
            GymClass g = rows.get(r);
            return switch (c) {
                case 0 -> g.getId();
                case 1 -> g.getName();
                case 2 -> g.getTrainerName();
                case 3 -> g.getScheduleTime().format(DT);
                default -> new int[]{g.getBookedCount(), g.getCapacity()};
            };
        }
    }
}
