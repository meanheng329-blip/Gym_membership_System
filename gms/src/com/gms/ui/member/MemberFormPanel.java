package com.gms.ui.member;

import com.gms.dao.MemberDAO;
import com.gms.model.Member;
import com.gms.ui.Theme;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

public class MemberFormPanel extends JPanel {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[\\w.-]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s()]{7,20}$");

    private final JTextField nameField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextField phoneField = new JTextField(20);
    private final JTextField dobField = new JTextField(20);
    private final JTextField joinField = new JTextField(20);
    private final JComboBox<Member.Status> statusBox = new JComboBox<>(Member.Status.values());
    private final JLabel errorLabel = new JLabel(" ");

    private final MemberDAO dao = new MemberDAO();
    private final Member member;
    private boolean saved;

    private MemberFormPanel(Member existing) {
        this.member = existing == null ? new Member() : existing;
        setLayout(new MigLayout("wrap 2, gap 10, insets 15", "[110!][grow, fill]"));
        setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        dobField.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        joinField.putClientProperty("JTextField.placeholderText", "yyyy-MM-dd");
        errorLabel.setForeground(Theme.DANGER);

        add(new JLabel("Full name *"));   add(nameField);
        add(new JLabel("Email"));         add(emailField);
        add(new JLabel("Phone"));         add(phoneField);
        add(new JLabel("Date of birth")); add(dobField);
        add(new JLabel("Join date *"));   add(joinField);
        add(new JLabel("Status"));        add(statusBox);
        add(errorLabel, "span 2, growx");

        load();
    }

    private void load() {
        nameField.setText(nz(member.getFullName()));
        emailField.setText(nz(member.getEmail()));
        phoneField.setText(nz(member.getPhone()));
        dobField.setText(member.getDateOfBirth() == null ? "" : member.getDateOfBirth().format(FMT));
        joinField.setText((member.getJoinDate() == null ? LocalDate.now() : member.getJoinDate()).format(FMT));
        statusBox.setSelectedItem(member.getStatus());
    }

    /** Returns the saved member, or null if the user cancelled. */
    public static Member showDialog(Component parent, Member existing) {
        MemberFormPanel form = new MemberFormPanel(existing);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                existing == null ? "Add member" : "Edit member", Dialog.ModalityType.APPLICATION_MODAL);

        JButton save = new JButton(existing == null ? "Create" : "Save changes");
        save.setBackground(Theme.ACCENT);
        save.setForeground(Color.WHITE);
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
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);

        return form.saved ? form.member : null;
    }

    private boolean persist() {
        try {
            if (!validateAndBind()) return false;
            if (member.getId() == 0) dao.insert(member);
            else dao.update(member);
            saved = true;
            return true;
        } catch (Exception ex) {
            errorLabel.setText("Save failed: " + ex.getMessage());
            return false;
        }
    }

    private boolean validateAndBind() throws Exception {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();

        if (name.length() < 2) return fail("Full name is required.");
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) return fail("Email format looks invalid.");
        if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) return fail("Phone must be 7-20 digits.");
        if (!email.isEmpty() && dao.emailTaken(email, member.getId()))
            return fail("Another member already uses that email.");

        LocalDate dob = parse(dobField.getText().trim());
        if (!dobField.getText().isBlank() && dob == null) return fail("Date of birth must be yyyy-MM-dd.");
        if (dob != null && dob.isAfter(LocalDate.now())) return fail("Date of birth cannot be in the future.");

        LocalDate join = parse(joinField.getText().trim());
        if (join == null) return fail("Join date is required (yyyy-MM-dd).");
        if (dob != null && !join.isAfter(dob)) return fail("Join date must be after date of birth.");

        member.setFullName(name);
        member.setEmail(email.isEmpty() ? null : email);
        member.setPhone(phone.isEmpty() ? null : phone);
        member.setDateOfBirth(dob);
        member.setJoinDate(join);
        member.setStatus((Member.Status) statusBox.getSelectedItem());
        return true;
    }

    private boolean fail(String message) {
        errorLabel.setText(message);
        return false;
    }

    private static LocalDate parse(String text) {
        if (text == null || text.isBlank()) return null;
        try { return LocalDate.parse(text, FMT); }
        catch (DateTimeParseException e) { return null; }
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
