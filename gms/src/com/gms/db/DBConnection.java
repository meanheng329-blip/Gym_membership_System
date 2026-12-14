package com.gms.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {
    private static final String URL =
            "jdbc:mysql://localhost:3306/gms?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = "heng1234";

    private static Connection connection;

    private DBConnection() {}

    public static synchronized Connection get() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            }
            return connection;
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL driver JAR not on classpath", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot connect to database: " + e.getMessage(), e);
        }
    }

    public static synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException ignored) {
        } finally {
            connection = null;
        }
    }
}
