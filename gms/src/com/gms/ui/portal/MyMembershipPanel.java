package com.gms.ui.portal;

import com.gms.dao.MembershipDAO;
import com.gms.dao.PaymentDAO;
import com.gms.model.Membership;
import com.gms.model.Payment;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import com.gms.ui.components.CardPanel;
import com.gms.ui.components.StatusBadge;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class MyMembershipPanel extends JPanel implements PortalSection {

    private final int memberId;

    private final JLabel planLabel = new JLabel("\u2014");
    private final JLabel rangeLabel = new JLabel("\u2014");
    private final JLabel remainingLabel = new JLabel("\u2014");
    private final StatusBadge badge = new StatusBadge("");
    private final ProgressBar progress = new ProgressBar();

    private final HistoryModel historyModel = new HistoryModel();
    private final PaymentModel paymentModel = new PaymentModel();
    private final JTable historyTable = new JTable(historyModel);
    private final JTable paymentTable = new JTable(paymentModel);
    private final JLabel statusLine = new JLabel(" ");

    public MyMembershipPanel(int memberId) {
        this.memberId = memberId;
        setLayout(new MigLayout("fill, wrap 1, gap 15, insets 20", "[grow]", "[]15[grow][grow][]"));
        setOpaque(false);

        add(buildCurrentCard(), "growx");
        add(section("Membership history", historyTable), "grow");
        add(section("My payments", paymentTable), "grow");
        add(statusLine, "growx");

        UiUtils.stripeAllButLast(historyTable);
        historyTable.getColumnModel().getColumn(historyModel.getColumnCount() - 1)
                .setCellRenderer(new StatusBadge.Renderer());
        UiUtils.stripeAllButLast(paymentTable);
        paymentTable.getColumnModel().getColumn(paymentModel.getColumnCount() - 1)
                .setCellRenderer(new StatusBadge.Renderer());

        reload();
    }

    private JPanel buildCurrentCard() {
        CardPanel card = new CardPanel("wrap 2, insets 20, gap 10", "[110!][grow]");
        JLabel heading = new JLabel("Current membership",
                FontIcon.of(FontAwesomeSolid.ID_CARD, 16, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.SUBHEAD);
        heading.setIconTextGap(10);

        planLabel.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 18));

        card.add(heading, "span 2, gapbottom 6");
        card.add(muted("Plan"));      card.add(planLabel);
        card.add(muted("Period"));    card.add(rangeLabel);
        card.add(muted("Remaining")); card.add(remainingLabel);
        card.add(muted("Status"));    card.add(badge);
        card.add(progress, "span 2, growx, h 10!, gaptop 6");
        return card;
    }

    private JPanel section(String title, JTable table) {
        JPanel wrap = new JPanel(new MigLayout("fill, wrap 1, insets 0, gap 6", "[grow]", "[][grow]"));
        wrap.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 14));
        wrap.add(label);
        wrap.add(UiUtils.framed(table), "grow");
        return wrap;
    }

    @Override public void reload() {
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                MembershipDAO dao = new MembershipDAO();
                return new Object[]{
                        dao.findActiveByMember(memberId),
                        dao.filter(memberId, null),
                        new PaymentDAO().filter(memberId, null, null)};
            }
            @SuppressWarnings("unchecked")
            @Override protected void done() {
                try {
                    Object[] v = get();
                    Membership active = (Membership) v[0];
                    List<Membership> history = (List<Membership>) v[1];
                    List<Payment> payments = (List<Payment>) v[2];

                    if (active == null) {
                        planLabel.setText("No active membership");
                        rangeLabel.setText("\u2014");
                        remainingLabel.setText("\u2014");
                        badge.setStatus("INACTIVE");
                        progress.setRatio(0);
                    } else {
                        planLabel.setText(active.getPlanName());
                        rangeLabel.setText(UiUtils.fmt(active.getStartDate())
                                + "  \u2192  " + UiUtils.fmt(active.getEndDate()));
                        long left = Math.max(0, active.daysRemaining());
                        remainingLabel.setText(left + " day(s)");
                        badge.setStatus(active.getStatus().name());
                        long total = Math.max(1, ChronoUnit.DAYS.between(
                                active.getStartDate(), active.getEndDate()));
                        long used = Math.max(0, ChronoUnit.DAYS.between(
                                active.getStartDate(), LocalDate.now()));
                        progress.setRatio(Math.min(1.0, used / (double) total));
                    }

                    historyModel.setRows(history);
                    paymentModel.setRows(payments);

                    BigDecimal paid = new PaymentDAO().totalOf(payments);
                    statusLine.setForeground(Theme.MUTED);
                    statusLine.setText(history.size() + " membership record(s) \u00b7 "
                            + payments.size() + " payment(s) \u00b7 total paid $"
                            + paid.setScale(2, RoundingMode.HALF_UP));
                } catch (Exception ex) {
                    statusLine.setForeground(Theme.DANGER);
                    statusLine.setText("Load failed: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Theme.MUTED);
        return l;
    }

    /** Thin bar showing how much of the current membership period has elapsed. */
    private static class ProgressBar extends JPanel {
        private double ratio;
        ProgressBar() { setOpaque(false); }
        void setRatio(double r) { this.ratio = r; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight();
            g2.setColor(new Color(0xE3E8E6));
            g2.fillRoundRect(0, 0, getWidth(), h, h, h);
            g2.setColor(ratio >= 0.9 ? Theme.DANGER : Theme.ACCENT);
            g2.fillRoundRect(0, 0, (int) (getWidth() * ratio), h, h, h);
            g2.dispose();
        }
    }

    private static class HistoryModel extends AbstractTableModel {
        private final String[] columns = {"Plan", "Start", "End", "Status"};
        private List<Membership> rows = new ArrayList<>();
        void setRows(List<Membership> rows) { this.rows = rows; fireTableDataChanged(); }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Object getValueAt(int r, int c) {
            Membership m = rows.get(r);
            return switch (c) {
                case 0 -> m.getPlanName();
                case 1 -> UiUtils.fmt(m.getStartDate());
                case 2 -> UiUtils.fmt(m.getEndDate());
                default -> m.getStatus().name();
            };
        }
    }

    private static class PaymentModel extends AbstractTableModel {
        private final String[] columns = {"Date", "Plan", "Amount", "Method", "Status"};
        private List<Payment> rows = new ArrayList<>();
        void setRows(List<Payment> rows) { this.rows = rows; fireTableDataChanged(); }
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int c) { return columns[c]; }
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Object getValueAt(int r, int c) {
            Payment p = rows.get(r);
            return switch (c) {
                case 0 -> UiUtils.fmt(p.getPaymentDate());
                case 1 -> p.getPlanName();
                case 2 -> "$" + p.getAmount().setScale(2, RoundingMode.HALF_UP);
                case 3 -> p.getMethod().name();
                default -> p.getStatus().name();
            };
        }
    }
}
