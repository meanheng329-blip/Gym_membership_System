package com.gms.dao;

import com.gms.db.DBConnection;
import com.gms.model.GymClass;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GymClassDAO {

    private static final String BASE =
            "SELECT c.id, c.trainer_id, c.name, c.capacity, c.schedule_time, " +
            "       t.full_name AS trainer_name, " +
            "       (SELECT COUNT(*) FROM booking b WHERE b.class_id = c.id AND b.status <> 'CANCELLED') AS booked " +
            "FROM gym_class c LEFT JOIN trainer t ON t.id = c.trainer_id ";

    public List<GymClass> findAll() throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(BASE + "ORDER BY c.schedule_time");
             ResultSet rs = ps.executeQuery()) {
            return mapAll(rs);
        }
    }

    public List<GymClass> findUpcoming() throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(
                BASE + "WHERE c.schedule_time >= NOW() ORDER BY c.schedule_time")) {
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    public GymClass findById(int id) throws SQLException {
        try (PreparedStatement ps = DBConnection.get().prepareStatement(BASE + "WHERE c.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int insert(GymClass c) throws SQLException {
        String sql = "INSERT INTO gym_class (trainer_id, name, capacity, schedule_time) VALUES (?,?,?,?)";
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, c);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) c.setId(keys.getInt(1));
            }
            return c.getId();
        }
    }

    public void update(GymClass c) throws SQLException {
        String sql = "UPDATE gym_class SET trainer_id=?, name=?, capacity=?, schedule_time=? WHERE id=?";
        try (PreparedStatement ps = DBConnection.get().prepareStatement(sql)) {
            bind(ps, c);
            ps.setInt(5, c.getId());
            ps.executeUpdate();
        }
    }

    public void assignTrainer(int classId, Integer trainerId) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("UPDATE gym_class SET trainer_id=? WHERE id=?")) {
            if (trainerId == null || trainerId == 0) ps.setNull(1, Types.INTEGER);
            else ps.setInt(1, trainerId);
            ps.setInt(2, classId);
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (PreparedStatement ps = DBConnection.get()
                .prepareStatement("DELETE FROM gym_class WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, GymClass c) throws SQLException {
        if (c.getTrainerId() == null || c.getTrainerId() == 0) ps.setNull(1, Types.INTEGER);
        else ps.setInt(1, c.getTrainerId());
        ps.setString(2, c.getName());
        ps.setInt(3, c.getCapacity());
        ps.setTimestamp(4, Timestamp.valueOf(c.getScheduleTime()));
    }

    private List<GymClass> mapAll(ResultSet rs) throws SQLException {
        List<GymClass> list = new ArrayList<>();
        while (rs.next()) list.add(map(rs));
        return list;
    }

    private GymClass map(ResultSet rs) throws SQLException {
        GymClass c = new GymClass();
        c.setId(rs.getInt("id"));
        int trainerId = rs.getInt("trainer_id");
        c.setTrainerId(rs.wasNull() ? null : trainerId);
        c.setName(rs.getString("name"));
        c.setCapacity(rs.getInt("capacity"));
        c.setScheduleTime(rs.getTimestamp("schedule_time").toLocalDateTime());
        c.setTrainerName(rs.getString("trainer_name"));
        c.setBookedCount(rs.getInt("booked"));
        return c;
    }
}
