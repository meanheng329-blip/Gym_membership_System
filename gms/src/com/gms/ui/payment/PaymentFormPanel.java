package com.gms.ui.payment;

import com.gms.dao.MembershipDAO;
import com.gms.dao.PaymentDAO;
import com.gms.dao.PlanDAO;
import com.gms.model.Membership;
import com.gms.model.Payment;
import com.gms.model.Plan;
import com.gms.ui.Theme;
import com.gms.ui.UiUtils;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class PaymentFormPanel extends JPanel {

    private final JComboBox<Membership> membershipBox = new JComboBox<>();
    private final JTextField amountField = new JTextField(12);
    private final JTextField dateField = new JTextField(12);
    private final JComboBox<Payment.Method> methodBox = new JComboBox<>(Payment.Method.values());
    private final JComboBox<Payment.Status> statusBox = new JComboBox<>(Payment.Status.values());
    private final JLabel errorLabel = new JLabel(" ");

    private boolean saved;

    private PaymentFormPanel() {
        setLayout(new MigLayout("wrap 2, gap 10, insets 15", "[110!][grow, fill]"));
        dateField.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        amountField.putClientProperty("JTextField.placeholderText", "0.00");
        errorLabel.setForeground(Theme.DANGER);

        add(new JLabel("Membership *")); add(membershipBox);
        add(new JLabel("Amount *"));     add(amountField);
        add(new JLabel("Date *"));       add(dateField);
        add(new JLabel("Method"));       add(methodBox);
        add(new JLabel("Status"));       add(statusBox);
        add(errorLabel, "span 2, growx");

        dateField.setText(LocalDate.now().format(UiUtils.DATE));
        membershipBox.addActionListener(e -> prefillAmount());
        loadMemberships();
    }

    private void loadMemberships() {
        try {
            new MembershipDAO().findAll().forEach(membershipBox::addItem);
            prefillAmount();
        } catch (Exception ex) {
            errorLabel.setText("Could not load memberships: " + ex.getMessage());
        }
    }

    private void prefillAmount() {
        Membership ms = (Membership) membershipBox.getSelectedItem();
        if (ms == null) return;
        try {
            Plan plan = new PlanDAO().findById(ms.getPlanId());
            if (plan != null) amountField.setText(plan.getPrice().toPlainString());
        } catch (Exception ignored) { }
    }

    public static boolean showDialog(Component parent) {
        PaymentFormPanel form = new PaymentFormPanel();
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                "Record payment", Dialog.ModalityType.APPLICATION_MODAL);

        JButton save = UiUtils.primary("Record", null);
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
        dialog.setSize(Math.max(480, dialog.getWidth()), dialog.getHeight());
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return form.saved;
    }

    private boolean persist() {
        Membership ms = (Membership) membershipBox.getSelectedItem();
        if (ms == null) return fail("Pick a membership.");

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText().trim());
        } catch (NumberFormatException e) {
            return fail("Amount must be a number, e.g. 30.00");
        }
        if (amount.signum() <= 0) return fail("Amount must be greater than zero.");

        LocalDate date = UiUtils.parseDate(dateField.getText());
        if (date == null) return fail("Date must be yyyy-MM-dd.");
        if (date.isAfter(LocalDate.now())) return fail("Payment date cannot be in the future.");

        Payment pay = new Payment();
        pay.setMembershipId(ms.getId());
        pay.setAmount(amount);
        pay.setPaymentDate(date);
        pay.setMethod((Payment.Method) methodBox.getSelectedItem());
        pay.setStatus((Payment.Status) statusBox.getSelectedItem());

        try {
            new PaymentDAO().insert(pay);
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
