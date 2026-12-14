package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.Trainer;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TrainerDAO {

    private static final String COLUMNS = "id, full_name, specialization, phone, email";

    public List<Trainer> findAll() throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("SELECT " + COLUMNS + " FROM trainer ORDER BY full_name");
             ResultSet rs = ps.executeQuery()) {
            List<Trainer> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        }
    }

    public int insert(Trainer t) throws SQLException {
        String sql = "INSERT INTO trainer (full_name, specialization, phone, email) VALUES (?,?,?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, t);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) t.setId(keys.getInt(1));
            }
            return t.getId();
        }
    }

    public void update(Trainer t) throws SQLException {
        String sql = "UPDATE trainer SET full_name=?, specialization=?, phone=?, email=? WHERE id=?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            bind(ps, t);
            ps.setInt(5, t.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("DELETE FROM trainer WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Trainer t) throws SQLException {
        ps.setString(1, t.getFullName());
        ps.setString(2, t.getSpecialization());
        ps.setString(3, t.getPhone());
        ps.setString(4, t.getEmail());
    }

    private Trainer map(ResultSet rs) throws SQLException {
        Trainer t = new Trainer();
        t.setId(rs.getInt("id"));
        t.setFullName(rs.getString("full_name"));
        t.setSpecialization(rs.getString("specialization"));
        t.setPhone(rs.getString("phone"));
        t.setEmail(rs.getString("email"));
        return t;
    }
}
