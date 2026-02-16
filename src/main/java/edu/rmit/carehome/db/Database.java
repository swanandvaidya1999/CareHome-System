package edu.rmit.carehome.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

public final class Database {
    private Database() {}
    public static final String URL = "jdbc:sqlite:carehome.db";

    public static Connection get() throws SQLException {
        // Loads org.sqlite.JDBC implicitly when on classpath
        return DriverManager.getConnection(URL);
    }

    public static Connection get(String url) throws SQLException {
        return DriverManager.getConnection(Objects.requireNonNullElse(url, URL));
    }
}
