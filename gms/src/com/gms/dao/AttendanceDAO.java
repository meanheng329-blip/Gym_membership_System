package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.Attendance;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AttendanceDAO {

    private static final String BASE =
            "SELECT a.id, a.member_id, a.check_in, a.check_out, m.full_name AS member_name " +
            "FROM attendance a JOIN member m ON m.id = a.member_id ";

    public List<Attendance> findByDate(LocalDate day) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(BASE + "WHERE DATE(a.check_in) = ? ORDER BY a.check_in DESC")) {
            ps.setDate(1, Date.valueOf(day));
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public List<Attendance> findByMember(int memberId, int limit) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(BASE + "WHERE a.member_id = ? ORDER BY a.check_in DESC LIMIT ?")) {
            ps.setInt(1, memberId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    /** The member's open session (checked in, not out), or null. */
    public Attendance findOpenSession(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                BASE + "WHERE a.member_id = ? AND a.check_out IS NULL ORDER BY a.check_in DESC LIMIT 1")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Completed or in-progress visits in the current calendar month. */
    public int countThisMonth(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "SELECT COUNT(*) FROM attendance WHERE member_id = ? " +
                "AND YEAR(check_in) = YEAR(CURDATE()) AND MONTH(check_in) = MONTH(CURDATE())")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countTotal(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("SELECT COUNT(*) FROM attendance WHERE member_id = ?")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int checkIn(int memberId) throws SQLException {
        String sql = "INSERT INTO attendance (member_id, check_in) VALUES (?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, memberId);
            ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void checkOut(int attendanceId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "UPDATE attendance SET check_out=? WHERE id=? AND check_out IS NULL")) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(2, attendanceId);
            ps.executeUpdate();
        }
    }

    private List<Attendance> mapAll(ResultSet rs) throws SQLException {
        List<Attendance> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
    }

    private Attendance map(ResultSet rs) throws SQLException {
        Attendance a = new Attendance();
        a.setId(rs.getInt("id"));
        a.setMemberId(rs.getInt("member_id"));
        a.setCheckIn(rs.getTimestamp("check_in").toLocalDateTime());
        Timestamp out = rs.getTimestamp("check_out");
        a.setCheckOut(out == null ? null : out.toLocalDateTime());
        a.setMemberName(rs.getString("member_name"));
        return a;
    }
}
