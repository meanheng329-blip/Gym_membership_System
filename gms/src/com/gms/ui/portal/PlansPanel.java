package com.gms.ui.portal;

import com.gms.dao.MembershipDAO;
import com.gms.dao.PlanDAO;
import com.gms.model.Membership;
import com.gms.model.Plan;
import com.gms.ui.Theme;
import com.gms.ui.components.CardPanel;
import net.miginfocom.swing.MigLayout;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.*;
import java.awt.*;
import java.math.RoundingMode;
import java.util.List;

/** Read-only catalogue of membership plans, with the member's current plan highlighted. */
public class PlansPanel extends JPanel implements PortalSection {

    private final int memberId;
    private final JPanel grid = new JPanel(new MigLayout("wrap 3, gap 15, insets 0",
            "[grow][grow][grow]", "[]"));
    private final JLabel statusLine = new JLabel(" ");

    public PlansPanel(int memberId) {
        this.memberId = memberId;
        setLayout(new MigLayout("fill, wrap 1, gap 12, insets 20", "[grow]", "[][grow][]"));
        setOpaque(false);
        grid.setOpaque(false);

        JLabel heading = new JLabel("Membership plans");
        heading.setFont(Theme.SUBHEAD);

        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(heading);
        add(scroll, "grow");
        add(statusLine, "growx");
        reload();
    }

    @Override public void reload() {
        new SwingWorker<Object[], Void>() {
            @Override protected Object[] doInBackground() throws Exception {
                return new Object[]{new PlanDAO().findAll(),
                        new MembershipDAO().findActiveByMember(memberId)};
            }
            @SuppressWarnings("unchecked")
            @Override protected void done() {
                grid.removeAll();
                try {
                    Object[] v = get();
                    List<Plan> plans = (List<Plan>) v[0];
                    Membership active = (Membership) v[1];
                    int currentPlanId = active == null ? 0 : active.getPlanId();

                    for (Plan p : plans) {
                        grid.add(buildPlanCard(p, p.getId() == currentPlanId), "grow, h 190!");
                    }
                    statusLine.setForeground(Theme.MUTED);
                    statusLine.setText(active == null
                            ? "You have no active plan \u2014 speak to reception to sign up."
                            : "To change or renew your plan, speak to reception.");
                } catch (Exception ex) {
                    statusLine.setForeground(Theme.DANGER);
                    statusLine.setText("Could not load plans: " + ex.getMessage());
                }
                grid.revalidate();
                grid.repaint();
            }
        }.execute();
    }

    private JPanel buildPlanCard(Plan plan, boolean current) {
        CardPanel card = new CardPanel("wrap 1, insets 20, gap 8", "[grow]");

        JLabel name = new JLabel(plan.getName());
        name.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 18));

        JLabel price = new JLabel("$" + plan.getPrice().setScale(2, RoundingMode.HALF_UP));
        price.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 26));
        price.setForeground(Theme.ACCENT);

        JLabel duration = new JLabel(plan.getDurationMonths() + " month"
                + (plan.getDurationMonths() == 1 ? "" : "s") + " access");
        duration.setForeground(Theme.MUTED);

        JLabel perMonth = new JLabel("\u2248 $" + plan.getPrice()
                .divide(new java.math.BigDecimal(Math.max(1, plan.getDurationMonths())), 2, RoundingMode.HALF_UP)
                + " / month");
        perMonth.setForeground(Theme.MUTED);
        perMonth.setFont(new Font(Theme.FONT_FAMILY, Font.PLAIN, 12));

        JLabel desc = new JLabel("<html><body style='width:180px'>"
                + (plan.getDescription() == null ? "" : plan.getDescription()) + "</body></html>");
        desc.setForeground(new Color(0x374151));

        card.add(name);
        card.add(price);
        card.add(duration);
        card.add(perMonth);
        card.add(desc, "growx, gaptop 4");

        if (current) {
            JLabel tag = new JLabel("YOUR CURRENT PLAN",
                    FontIcon.of(FontAwesomeSolid.CHECK_CIRCLE, 13, Theme.SUCCESS), JLabel.LEFT);
            tag.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, 11));
            tag.setForeground(Theme.SUCCESS);
            tag.setIconTextGap(6);
            card.add(tag, "gaptop 6");
        }
        return card;
    }
}
