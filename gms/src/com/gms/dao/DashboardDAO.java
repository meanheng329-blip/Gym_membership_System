package com.gms.dao;

import com.gms.db.DBConnection;

import java.math.BigDecimal;
import java.sql.*;

/** Aggregate queries for the dashboard stat cards, plus membership expiry maintenance. */
public class DashboardDAO {

    public int countMembers() throws SQLException {
        return scalarInt("SELECT COUNT(*) FROM member");
    }

    public int countActiveMemberships() throws SQLException {
        return scalarInt("SELECT COUNT(*) FROM membership WHERE status = 'ACTIVE' AND end_date >= CURDATE()");
    }

    public int countTodayCheckIns() throws SQLException {
        return scalarInt("SELECT COUNT(*) FROM attendance WHERE DATE(check_in) = CURDATE()");
    }

    public BigDecimal monthlyRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount),0) FROM payment " +
                     "WHERE status = 'PAID' AND YEAR(payment_date) = YEAR(CURDATE()) " +
                     "AND MONTH(payment_date) = MONTH(CURDATE())";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    /** Auto-flags lapsed memberships and their members. Called on dashboard load. */
    public int expireOverdueMemberships() throws SQLException {
        int changed;
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "UPDATE membership SET status='EXPIRED' WHERE status='ACTIVE' AND end_date < CURDATE()")) {
            changed = ps.executeUpdate();
        }
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "UPDATE member m SET m.status='EXPIRED' WHERE m.status='ACTIVE' AND NOT EXISTS (" +
                "  SELECT 1 FROM membership ms WHERE ms.member_id = m.id " +
                "  AND ms.status='ACTIVE' AND ms.end_date >= CURDATE())")) {
            ps.executeUpdate();
        }
        return changed;
    }

    private int scalarInt(String sql) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
