package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.Plan;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PlanDAO {

    public List<Plan> findAll() throws SQLException {
        String sql = "SELECT id, name, duration_months, price, description FROM plan ORDER BY duration_months";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Plan> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        }
    }

    public Plan findById(int id) throws SQLException {
        String sql = "SELECT id, name, duration_months, price, description FROM plan WHERE id = ?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int insert(Plan p) throws SQLException {
        String sql = "INSERT INTO plan (name, duration_months, price, description) VALUES (?,?,?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getName());
            ps.setInt(2, p.getDurationMonths());
            ps.setBigDecimal(3, p.getPrice());
            ps.setString(4, p.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) p.setId(keys.getInt(1));
            }
            return p.getId();
        }
    }

    private Plan map(ResultSet rs) throws SQLException {
        Plan p = new Plan();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setDurationMonths(rs.getInt("duration_months"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setDescription(rs.getString("description"));
        return p;
    }
}
