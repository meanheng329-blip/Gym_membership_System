package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.UserAccount;
import com.gms.util.PasswordUtil;

import java.sql.*;

public class UserAccountDAO {

    private static final String FIND_BY_USERNAME =
            "SELECT ua.id, ua.username, ua.password_hash, ua.role, ua.member_id, m.full_name " +
            "FROM user_account ua LEFT JOIN member m ON m.id = ua.member_id " +
            "WHERE ua.username = ?";

    /** @return the account if credentials match, otherwise null. */
    public UserAccount authenticate(String username, String plainPassword) throws SQLException {
        UserAccount account = findByUsername(username);
        if (account == null) return null;
        return PasswordUtil.verify(plainPassword, account.getPasswordHash()) ? account : null;
    }

    public UserAccount findByUsername(String username) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(FIND_BY_USERNAME)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int create(UserAccount account, String plainPassword) throws SQLException {
        String sql = "INSERT INTO user_account (username, password_hash, role, member_id) VALUES (?,?,?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, account.getUsername());
            ps.setString(2, PasswordUtil.hash(plainPassword));
            ps.setString(3, account.getRole().name());
            if (account.getMemberId() == null) ps.setNull(4, Types.INTEGER);
            else ps.setInt(4, account.getMemberId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) account.setId(keys.getInt(1));
            }
            return account.getId();
        }
    }

    public void changePassword(int userId, String newPlainPassword) throws SQLException {
        String sql = "UPDATE user_account SET password_hash = ? WHERE id = ?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hash(newPlainPassword));
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    private UserAccount map(ResultSet rs) throws SQLException {
        UserAccount u = new UserAccount();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRole(UserAccount.Role.valueOf(rs.getString("role")));
        int memberId = rs.getInt("member_id");
        u.setMemberId(rs.wasNull() ? null : memberId);
        u.setDisplayName(rs.getString("full_name"));
        return u;
    }
}
