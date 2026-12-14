package com.gms.ui.membership;

import com.gms.dao.MemberDAO;
import com.gms.dao.MembershipDAO;
import com.gms.dao.PlanDAO;
import com.gms.model.Member;
import com.gms.model.Membership;
import com.gms.model.Plan;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Assign a plan to a member, or renew an existing membership. */
public class MembershipFormPanel extends JPanel {

    private final JComboBox<Member> memberBox = new JComboBox<>();
    private final JComboBox<Plan> planBox = new JComboBox<>();
    private final JTextField startField = new JTextField(12);
    private final JLabel endPreview = new JLabel("\u2014");
    private final JLabel errorLabel = new JLabel(" ");

    private final MembershipDAO membershipDAO = new MembershipDAO();
    private final Membership renewalOf;
    private boolean saved;

    private MembershipFormPanel(Membership renewalOf) {
        this.renewalOf = renewalOf;
        setLayout(new MigLayout("wrap 2, gap 10, insets 15", "[110!][grow, fill]"));

        startField.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        errorLabel.setForeground(Theme.DANGER);
        endPreview.setForeground(Theme.MUTED);

        add(new JLabel("Member *"));     add(memberBox);
        add(new JLabel("Plan *"));       add(planBox);
        add(new JLabel("Start date *")); add(startField);
        add(new JLabel("Ends"));         add(endPreview);
        add(errorLabel, "span 2, growx");

        planBox.addActionListener(e -> updatePreview());
        startField.addCaretListener(e -> updatePreview());

        loadLookups();
    }

    private void loadLookups() {
        try {
            List<Member> members = new MemberDAO().findAll();
            members.forEach(memberBox::addItem);
            new PlanDAO().findAll().forEach(planBox::addItem);

            if (renewalOf != null) {
                for (int i = 0; i < memberBox.getItemCount(); i++) {
                    if (memberBox.getItemAt(i).getId() == renewalOf.getMemberId()) {
                        memberBox.setSelectedIndex(i);
                        break;
                    }
                }
                memberBox.setEnabled(false);
                for (int i = 0; i < planBox.getItemCount(); i++) {
                    if (planBox.getItemAt(i).getId() == renewalOf.getPlanId()) {
                        planBox.setSelectedIndex(i);
                        break;
                    }
                }
                LocalDate start = renewalOf.getEndDate().isBefore(LocalDate.now())
                        ? LocalDate.now() : renewalOf.getEndDate().plusDays(1);
                startField.setText(start.format(UiUtils.DATE));
                startField.setEnabled(false);
            } else {
                startField.setText(LocalDate.now().format(UiUtils.DATE));
            }
            updatePreview();
        } catch (Exception ex) {
            errorLabel.setText("Could not load members/plans: " + ex.getMessage());
        }
    }

    private void updatePreview() {
        Plan plan = (Plan) planBox.getSelectedItem();
        LocalDate start = UiUtils.parseDate(startField.getText());
        if (plan == null || start == null) { endPreview.setText("\u2014"); return; }
        endPreview.setText(start.plusMonths(plan.getDurationMonths()).minusDays(1).format(UiUtils.DATE));
    }

    /** Returns true if something was saved. */
    public static boolean showDialog(Component parent, Membership renewalOf) {
        MembershipFormPanel form = new MembershipFormPanel(renewalOf);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                renewalOf == null ? "Assign plan" : "Renew membership",
                Dialog.ModalityType.APPLICATION_MODAL);

        JButton save = UiUtils.primary(renewalOf == null ? "Assign" : "Renew", null);
        JButton cancel = new JButton("Cancel");
        save.addActionListener(e -> { if (form.persist()) dialog.dispose(); });
        cancel.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new MigLayout("insets 10 15 15 15", "push[][]"));
        buttons.add(cancel);
        buttons.add(save);

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setSize(Math.max(420, dialog.getWidth()), dialog.getHeight());
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return form.saved;
    }

    private boolean persist() {
        Member member = (Member) memberBox.getSelectedItem();
        Plan plan = (Plan) planBox.getSelectedItem();
        LocalDate start = UiUtils.parseDate(startField.getText());

        if (member == null) return fail("Pick a member.");
        if (plan == null) return fail("Pick a plan.");
        if (start == null) return fail("Start date must be yyyy-MM-dd.");
        if (start.isBefore(LocalDate.now().minusYears(1))) return fail("Start date is unreasonably far back.");

        try {
            if (renewalOf != null) {
                membershipDAO.renew(renewalOf, plan.getId(), plan.getDurationMonths());
            } else {
                Membership existing = membershipDAO.findActiveByMember(member.getId());
                if (existing != null) {
                    int choice = JOptionPane.showConfirmDialog(this,
                            member.getFullName() + " already has an active membership ending "
                                    + existing.getEndDate() + ".\nRenew from that date instead?",
                            "Active membership found", JOptionPane.YES_NO_CANCEL_OPTION);
                    if (choice == JOptionPane.CANCEL_OPTION) return false;
                    if (choice == JOptionPane.YES_OPTION) {
                        membershipDAO.renew(existing, plan.getId(), plan.getDurationMonths());
                        saved = true;
                        return true;
                    }
                }
                Membership ms = new Membership();
                ms.setMemberId(member.getId());
                ms.setPlanId(plan.getId());
                ms.setStartDate(start);
                ms.setEndDate(start.plusMonths(plan.getDurationMonths()).minusDays(1));
                ms.setStatus(Membership.Status.ACTIVE);
                membershipDAO.insert(ms);
            }
            saved = true;
            return true;
        } catch (Exception ex) {
            return fail("Save failed: " + ex.getMessage());
        }
    }

    private boolean fail(String message) {
        errorLabel.setText(message);
        return false;
    }
}
