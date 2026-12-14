package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.Membership;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MembershipDAO {

    private static final String BASE =
            "SELECT ms.id, ms.member_id, ms.plan_id, ms.start_date, ms.end_date, ms.status, " +
            "       m.full_name AS member_name, p.name AS plan_name " +
            "FROM membership ms " +
            "JOIN member m ON m.id = ms.member_id " +
            "JOIN plan p   ON p.id = ms.plan_id ";

    public List<Membership> findAll() throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(BASE + "ORDER BY ms.end_date DESC");
             ResultSet rs = ps.executeQuery()) {
            return mapAll(rs);
        }
    }

    /** memberId 0 = any; status null/blank = any. */
    public List<Membership> filter(int memberId, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE 1=1 ");
        if (memberId > 0) sql.append("AND ms.member_id = ? ");
        boolean byStatus = status != null && !status.isBlank();
        if (byStatus) sql.append("AND ms.status = ? ");
        sql.append("ORDER BY ms.end_date DESC");

        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql.toString())) {
            int i = 1;
            if (memberId > 0) ps.setInt(i++, memberId);
            if (byStatus) ps.setString(i, status);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public Membership findById(int id) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(BASE + "WHERE ms.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Latest ACTIVE membership for a member, or null. */
    public Membership findActiveByMember(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                BASE + "WHERE ms.member_id = ? AND ms.status = 'ACTIVE' " +
                       "ORDER BY ms.end_date DESC LIMIT 1")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int insert(Membership ms) throws SQLException {
        String sql = "INSERT INTO membership (member_id, plan_id, start_date, end_date, status) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, ms.getMemberId());
            ps.setInt(2, ms.getPlanId());
            ps.setDate(3, Date.valueOf(ms.getStartDate()));
            ps.setDate(4, Date.valueOf(ms.getEndDate()));
            ps.setString(5, ms.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) ms.setId(keys.getInt(1));
            }
            markMemberActive(ms.getMemberId());
            return ms.getId();
        }
    }

    public void update(Membership ms) throws SQLException {
        String sql = "UPDATE membership SET member_id=?, plan_id=?, start_date=?, end_date=?, status=? WHERE id=?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            ps.setInt(1, ms.getMemberId());
            ps.setInt(2, ms.getPlanId());
            ps.setDate(3, Date.valueOf(ms.getStartDate()));
            ps.setDate(4, Date.valueOf(ms.getEndDate()));
            ps.setString(5, ms.getStatus().name());
            ps.setInt(6, ms.getId());
            ps.executeUpdate();
        }
    }

    public void cancel(int membershipId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "UPDATE membership SET status='CANCELLED' WHERE id=?")) {
            ps.setInt(1, membershipId);
            ps.executeUpdate();
        }
    }

    /**
     * Renews an existing membership: the old row is closed and a new one starts the day
     * after the old end date (or today if it already lapsed).
     */
    public Membership renew(Membership current, int planId, int durationMonths) throws SQLException {
        LocalDate start = current.getEndDate().isBefore(LocalDate.now())
                ? LocalDate.now()
                : current.getEndDate().plusDays(1);

        Membership next = new Membership();
        next.setMemberId(current.getMemberId());
        next.setPlanId(planId);
        next.setStartDate(start);
        next.setEndDate(start.plusMonths(durationMonths).minusDays(1));
        next.setStatus(Membership.Status.ACTIVE);

        Connection conn = DBConnection.get();
        boolean autoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE membership SET status='EXPIRED' WHERE id=? AND status='ACTIVE'")) {
                ps.setInt(1, current.getId());
                ps.executeUpdate();
            }
            insert(next);
            conn.commit();
            return next;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    private void markMemberActive(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "UPDATE member SET status='ACTIVE' WHERE id=? AND status <> 'INACTIVE'")) {
            ps.setInt(1, memberId);
            ps.executeUpdate();
        }
    }

    private List<Membership> mapAll(ResultSet rs) throws SQLException {
        List<Membership> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
    }

    private Membership map(ResultSet rs) throws SQLException {
        Membership ms = new Membership();
        ms.setId(rs.getInt("id"));
        ms.setMemberId(rs.getInt("member_id"));
        ms.setPlanId(rs.getInt("plan_id"));
        ms.setStartDate(rs.getDate("start_date").toLocalDate());
        ms.setEndDate(rs.getDate("end_date").toLocalDate());
        ms.setStatus(Membership.Status.valueOf(rs.getString("status")));
        ms.setMemberName(rs.getString("member_name"));
        ms.setPlanName(rs.getString("plan_name"));
        return ms;
    }
}
