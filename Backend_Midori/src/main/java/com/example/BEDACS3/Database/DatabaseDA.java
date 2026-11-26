package com.example.BEDACS3.Database;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Component
public class DatabaseDA {

    private static volatile String url = System.getenv().getOrDefault("DB_URL", "jdbc:mysql://localhost:3306/midorimart");
    private static volatile String user = System.getenv().getOrDefault("DB_USERNAME", "root");
    private static volatile String pass = System.getenv().getOrDefault("DB_PASSWORD", "");

    @Value("${app.db.url:jdbc:mysql://localhost:3306/midorimart}")
    public void setUrl(String dbUrl) {
        if (dbUrl != null && !dbUrl.isBlank()) {
            url = dbUrl;
        }
    }

    @Value("${app.db.username:root}")
    public void setUser(String dbUser) {
        if (dbUser != null && !dbUser.isBlank()) {
            user = dbUser;
        }
    }

    @Value("${app.db.password:}")
    public void setPass(String dbPass) {
        if (dbPass != null) {
            pass = dbPass;
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, pass);
    }
}
