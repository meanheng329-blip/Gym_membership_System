package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.Booking;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    private static final String BASE =
            "SELECT b.id, b.member_id, b.class_id, b.booking_date, b.status, " +
            "       m.full_name AS member_name, c.name AS class_name, " +
            "       c.schedule_time AS class_time, t.full_name AS trainer_name " +
            "FROM booking b " +
            "JOIN member m    ON m.id = b.member_id " +
            "JOIN gym_class c ON c.id = b.class_id " +
            "LEFT JOIN trainer t ON t.id = c.trainer_id ";

    public List<Booking> findByClass(int classId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(BASE + "WHERE b.class_id = ? ORDER BY b.booking_date")) {
            ps.setInt(1, classId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public List<Booking> findByMember(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(BASE + "WHERE b.member_id = ? ORDER BY c.schedule_time DESC")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    /** Future classes the member is still booked into, soonest first. */
    public List<Booking> findUpcomingByMember(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                BASE + "WHERE b.member_id = ? AND b.status = 'BOOKED' " +
                       "AND c.schedule_time >= NOW() ORDER BY c.schedule_time")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public int countUpcomingByMember(int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "SELECT COUNT(*) FROM booking b JOIN gym_class c ON c.id = b.class_id " +
                "WHERE b.member_id = ? AND b.status = 'BOOKED' AND c.schedule_time >= NOW()")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public boolean alreadyBooked(int memberId, int classId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "SELECT 1 FROM booking WHERE member_id=? AND class_id=? AND status <> 'CANCELLED'")) {
            ps.setInt(1, memberId);
            ps.setInt(2, classId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Books a seat if capacity allows. Returns false when the class is full. */
    public boolean book(int memberId, int classId) throws SQLException {
        Connection conn = DBConnection.get();
        boolean autoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);
            int capacity = 0, booked = 0;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT capacity, (SELECT COUNT(*) FROM booking b " +
                    " WHERE b.class_id = c.id AND b.status <> 'CANCELLED') AS booked " +
                    "FROM gym_class c WHERE c.id = ? FOR UPDATE")) {
                ps.setInt(1, classId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        capacity = rs.getInt("capacity");
                        booked = rs.getInt("booked");
                    }
                }
            }
            if (booked >= capacity) {
                conn.rollback();
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO booking (member_id, class_id, booking_date, status) VALUES (?,?,?, 'BOOKED')")) {
                ps.setInt(1, memberId);
                ps.setInt(2, classId);
                ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
        }
    }

    public void updateStatus(int bookingId, Booking.Status status) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("UPDATE booking SET status=? WHERE id=?")) {
            ps.setString(1, status.name());
            ps.setInt(2, bookingId);
            ps.executeUpdate();
        }
    }

    /** A member cancelling their own booking \u2014 scoped so one member can't cancel another's. */
    public boolean cancelOwn(int bookingId, int memberId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                "UPDATE booking SET status='CANCELLED' WHERE id=? AND member_id=? AND status='BOOKED'")) {
            ps.setInt(1, bookingId);
            ps.setInt(2, memberId);
            return ps.executeUpdate() > 0;
        }
    }

    private List<Booking> mapAll(ResultSet rs) throws SQLException {
        List<Booking> list = new ArrayList<>();
        while (rs.next()) {
            Booking b = new Booking();
            b.setId(rs.getInt("id"));
            b.setMemberId(rs.getInt("member_id"));
            b.setClassId(rs.getInt("class_id"));
            b.setBookingDate(rs.getTimestamp("booking_date").toLocalDateTime());
            b.setStatus(Booking.Status.valueOf(rs.getString("status")));
            b.setMemberName(rs.getString("member_name"));
            b.setClassName(rs.getString("class_name"));
            Timestamp ct = rs.getTimestamp("class_time");
            b.setClassTime(ct == null ? null : ct.toLocalDateTime());
            b.setTrainerName(rs.getString("trainer_name"));
            list.add(b);
        }
        return list;
    }
}
