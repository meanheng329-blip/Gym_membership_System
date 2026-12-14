package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.Member;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MemberDAO {

    private static final String COLUMNS =
            "id, full_name, email, phone, date_of_birth, join_date, status";

    public List<Member> findAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM member ORDER BY full_name";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return mapAll(rs);
        }
    }

    public List<Member> search(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) return findAll();
        String sql = "SELECT " + COLUMNS + " FROM member " +
                     "WHERE full_name LIKE ? OR email LIKE ? OR phone LIKE ? ORDER BY full_name";
        String like = "%" + keyword.trim() + "%";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public Member findById(int id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM member WHERE id = ?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public boolean emailTaken(String email, int excludeId) throws SQLException {
        if (email == null || email.isBlank()) return false;
        String sql = "SELECT 1 FROM member WHERE email = ? AND id <> ?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Member m) throws SQLException {
        String sql = "INSERT INTO member (full_name, email, phone, date_of_birth, join_date, status) " +
                     "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, m);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) m.setId(keys.getInt(1));
            }
            return m.getId();
        }
    }

    public void update(Member m) throws SQLException {
        String sql = "UPDATE member SET full_name=?, email=?, phone=?, date_of_birth=?, " +
                     "join_date=?, status=? WHERE id=?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            bind(ps, m);
            ps.setInt(7, m.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("DELETE FROM member WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Member m) throws SQLException {
        ps.setString(1, m.getFullName());
        ps.setString(2, m.getEmail());
        ps.setString(3, m.getPhone());
        setDate(ps, 4, m.getDateOfBirth());
        setDate(ps, 5, m.getJoinDate() == null ? LocalDate.now() : m.getJoinDate());
        ps.setString(6, m.getStatus().name());
    }

    private static void setDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) ps.setNull(index, Types.DATE);
        else ps.setDate(index, Date.valueOf(value));
    }

    private List<Member> mapAll(ResultSet rs) throws SQLException {
        List<Member> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
    }

    private Member map(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setId(rs.getInt("id"));
        m.setFullName(rs.getString("full_name"));
        m.setEmail(rs.getString("email"));
        m.setPhone(rs.getString("phone"));
        Date dob = rs.getDate("date_of_birth");
        m.setDateOfBirth(dob == null ? null : dob.toLocalDate());
        Date jd = rs.getDate("join_date");
        m.setJoinDate(jd == null ? null : jd.toLocalDate());
        m.setStatus(Member.Status.valueOf(rs.getString("status")));
        return m;
    }
}
