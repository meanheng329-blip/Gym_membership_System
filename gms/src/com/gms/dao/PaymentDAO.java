package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.Payment;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAO {

    private static final String BASE =
            "SELECT pay.id, pay.membership_id, pay.amount, pay.payment_date, pay.method, pay.status, " +
            "       m.full_name AS member_name, p.name AS plan_name " +
            "FROM payment pay " +
            "JOIN membership ms ON ms.id = pay.membership_id " +
            "JOIN member m      ON m.id  = ms.member_id " +
            "JOIN plan p        ON p.id  = ms.plan_id ";

    /** All filters optional: memberId 0 = any, null dates = unbounded. */
    public List<Payment> filter(int memberId, LocalDate from, LocalDate to) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE 1=1 ");
        if (memberId > 0) sql.append("AND ms.member_id = ? ");
        if (from != null) sql.append("AND pay.payment_date >= ? ");
        if (to != null)   sql.append("AND pay.payment_date <= ? ");
        sql.append("ORDER BY pay.payment_date DESC, pay.id DESC");

        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql.toString())) {
            int i = 1;
            if (memberId > 0) ps.setInt(i++, memberId);
            if (from != null) ps.setDate(i++, Date.valueOf(from));
            if (to != null)   ps.setDate(i, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                List<Payment> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        }
    }

    public BigDecimal totalOf(List<Payment> payments) {
        return payments.stream()
                .filter(p -> p.getStatus() == Payment.Status.PAID)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int insert(Payment pay) throws SQLException {
        String sql = "INSERT INTO payment (membership_id, amount, payment_date, method, status) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, pay.getMembershipId());
            ps.setBigDecimal(2, pay.getAmount());
            ps.setDate(3, Date.valueOf(pay.getPaymentDate()));
            ps.setString(4, pay.getMethod().name());
            ps.setString(5, pay.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) pay.setId(keys.getInt(1));
            }
            return pay.getId();
        }
    }

    public void updateStatus(int paymentId, Payment.Status status) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("UPDATE payment SET status=? WHERE id=?")) {
            ps.setString(1, status.name());
            ps.setInt(2, paymentId);
            ps.executeUpdate();
        }
    }

    public void delete(int paymentId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("DELETE FROM payment WHERE id=?")) {
            ps.setInt(1, paymentId);
            ps.executeUpdate();
        }
    }

    private Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        p.setMembershipId(rs.getInt("membership_id"));
        p.setAmount(rs.getBigDecimal("amount"));
        p.setPaymentDate(rs.getDate("payment_date").toLocalDate());
        p.setMethod(Payment.Method.valueOf(rs.getString("method")));
        p.setStatus(Payment.Status.valueOf(rs.getString("status")));
        p.setMemberName(rs.getString("member_name"));
        p.setPlanName(rs.getString("plan_name"));
        return p;
    }
}
