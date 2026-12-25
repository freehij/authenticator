package io.github.freehij.authenticator.util;

import java.sql.*;

public class MySQLDataBase extends SQLDataBase {
    final String url, username, password;

    public MySQLDataBase(final String url, final String username, final String password) {
        super("MySQL");
        this.url = url;
        this.username = username;
        this.password = password;
    }

    @Override
    Connection openConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found", e);
        }
        return DriverManager.getConnection(url, username, password);
    }
}
