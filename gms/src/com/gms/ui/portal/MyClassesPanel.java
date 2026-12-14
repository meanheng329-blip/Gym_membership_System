package com.gms.ui.portal;

import com.gms.dao.BookingDAO;
import com.gms.dao.GymClassDAO;
import com.gms.dao.MembershipDAO;
import com.gms.model.Booking;
import com.gms.model.GymClass;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import com.gms.ui.components.CapacityCell;
import com.gms.ui.components.StatusBadge;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MyClassesPanel extends JPanel implements PortalSection {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm");

    private final int memberId;
    private final GymClassDAO classDAO = new GymClassDAO();
    private final BookingDAO bookingDAO = new BookingDAO();

    private final AvailableModel availableModel = new AvailableModel();
    private final MineModel mineModel = new MineModel();
    private final JTable availableTable = new JTable(availableModel);
    private final JTable mineTable = new JTable(mineModel);
    private final JLabel statusLine = new JLabel(" ");

    public MyClassesPanel(int memberId) {
        this.memberId = memberId;
        setLayout(new MigLayout("fill, wrap 1, gap 15, insets 20", "[grow]", "[grow][grow][]"));
        setOpaque(false);

        add(buildAvailableSection(), "grow");
        add(buildMineSection(), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(availableTable);
        availableTable.setRowHeight(44);
        availableTable.getColumnModel().getColumn(availableModel.getColumnCount() - 1)
                .setCellRenderer(new CapacityCell());
        UiUtils.stripeAllButLast(mineTable);
        mineTable.getColumnModel().getColumn(mineModel.getColumnCount() - 1)
                .setCellRenderer(new StatusBadge.Renderer());

        reload();
    }

    private JPanel buildAvailableSection() {
        JPanel wrap = new JPanel(new MigLayout("fill, wrap 1, insets 0, gap 8", "[grow]", "[][grow]"));
        wrap.setOpaque(false);

        JPanel header = new JPanel(new MigLayout("insets 0", "[]push[]"));
        header.setOpaque(false);
        JLabel title = new JLabel("Upcoming classes");
        title.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 14));

        JButton book = UiUtils.primary("Book selected",
                FontIcon.of(FontAwesomeSolid.CALENDAR_PLUS, 14, Color.WHITE));
        book.addActionListener(e -> bookSelected());

        header.add(title);
        header.add(book, "h 32!");
        wrap.add(header, "growx");
        wrap.add(UiUtils.framed(availableTable), "grow");
        return wrap;
    }

    private JPanel buildMineSection() {
        JPanel wrap = new JPanel(new MigLayout("fill, wrap 1, insets 0, gap 8", "[grow]", "[][grow]"));
        wrap.setOpaque(false);

        JPanel header = new JPanel(new MigLayout("insets 0", "[]push[]"));
        header.setOpaque(false);
        JLabel title = new JLabel("My bookings");
        title.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 14));

        JButton cancel = new JButton("Cancel booking",
                FontIcon.of(FontAwesomeSolid.BAN, 14, Theme.DANGER));
        cancel.addActionListener(e -> cancelSelected());

        header.add(title);
        header.add(cancel, "h 32!");
        wrap.add(header, "growx");
        wrap.add(UiUtils.framed(mineTable), "grow");
        return wrap;
    }

    private void bookSelected() {
        int row = availableTable.getSelectedRow();
        if (row < 0) { warn("Pick a class from the list above first."); return; }
        GymClass c = availableModel.rowAt(availableTable.convertRowIndexToModel(row));

        try {
            if (new MembershipDAO().findActiveByMember(memberId) == null) {
                warn("You need an active membership to book classes.");
                return;
            }
            if (bookingDAO.alreadyBooked(memberId, c.getId())) {
                warn("You're already booked into " + c.getName() + ".");
                return;
            }
            if (c.isFull()) { warn("That class is full."); return; }

            int choice = JOptionPane.showConfirmDialog(this,
                    "Book a spot in " + c.getName() + "\n"
                            + c.getScheduleTime().format(DT) + "\nTrainer: " + c.getTrainerName(),
                    "Confirm booking", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;

            if (bookingDAO.book(memberId, c.getId())) {
                note("Booked into " + c.getName() + ".");
            } else {
                warn("That class just filled up.");
            }
            reload();
        } catch (Exception ex) {
            warn("Booking failed: " + ex.getMessage());
        }
    }

    private void cancelSelected() {
        int row = mineTable.getSelectedRow();
        if (row < 0) { warn("Pick one of your bookings first."); return; }
        Booking b = mineModel.rowAt(mineTable.convertRowIndexToModel(row));

        if (b.getStatus() != Booking.Status.BOOKED) { warn("That booking isn't active."); return; }
        if (b.getClassTime() != null && b.getClassTime().isBefore(java.time.LocalDateTime.now())) {
            warn("That class has already taken place.");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Cancel your spot in " + b.getClassName() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) return;

        try {
            if (bookingDAO.cancelOwn(b.getId(), memberId)) note("Booking cancelled.");
            else warn("Could not cancel that booking.");
            reload();
        } catch (Exception ex) {
            warn("Cancel failed: " + ex.getMessage());
        }
    }

    @Override public void reload() {
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                return new Object[]{classDAO.findUpcoming(), bookingDAO.findByMember(memberId)};
            }
            @SuppressWarnings("unchecked")
            @Override protected void done() {
                try {
                    Object[] v = get();
                    List<GymClass> classes = (List<GymClass>) v[0];
                    List<Booking> mine = (List<Booking>) v[1];

                    Set<Integer> bookedIds = new HashSet<>();
                    mine.stream().filter(b -> b.getStatus() == Booking.Status.BOOKED)
                            .forEach(b -> bookedIds.add(b.getClassId()));

                    availableModel.setRows(classes, bookedIds);
                    mineModel.setRows(mine);

                    long upcoming = mine.stream().filter(Booking::isUpcoming).count();
                    statusLine.setForeground(Theme.MUTED);
                    statusLine.setText(classes.size() + " upcoming class(es) \u00b7 you have "
                            + upcoming + " booking(s) coming up");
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

    private static class AvailableModel extends AbstractTableModel {
        private final String[] columns = {"Class", "When", "Trainer", "Booked?", "Spaces"};
        private List<GymClass> rows = new ArrayList<>();
        private Set<Integer> booked = new HashSet<>();

        void setRows(List<GymClass> rows, Set<Integer> booked) {
            this.rows = rows;
            this.booked = booked;
            fireTableDataChanged();
        }
        GymClass rowAt(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Object getValueAt(int r, int c) {
            GymClass g = rows.get(r);
            return switch (c) {
                case 0 -> g.getName();
                case 1 -> g.getScheduleTime().format(DT);
                case 2 -> g.getTrainerName();
                case 3 -> booked.contains(g.getId()) ? "Yes" : "\u2014";
                default -> new int[]{g.getBookedCount(), g.getCapacity()};
            };
        }
    }

    private static class MineModel extends AbstractTableModel {
        private final String[] columns = {"Class", "When", "Trainer", "Status"};
        private List<Booking> rows = new ArrayList<>();
        void setRows(List<Booking> rows) { this.rows = rows; fireTableDataChanged(); }
        Booking rowAt(int i) { return rows.get(i); }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Object getValueAt(int r, int c) {
            Booking b = rows.get(r);
            return switch (c) {
                case 0 -> b.getClassName();
                case 1 -> b.getClassTime() == null ? "\u2014" : b.getClassTime().format(DT);
                case 2 -> b.getTrainerName();
                default -> b.getStatus().name();
            };
        }
    }
}
