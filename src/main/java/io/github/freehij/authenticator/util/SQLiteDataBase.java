package io.github.freehij.authenticator.util;

import java.io.IOException;
import java.nio.file.*;
import java.sql.*;

public class SQLiteDataBase extends SQLDataBase {
    final String fileName;

    public SQLiteDataBase(final String fileName) {
        super("SQLite");
        this.fileName = fileName;
        try {
            Path path = Paths.get(fileName);
            if (path.getParent() != null) Files.createDirectories(path.getParent());
        } catch (IOException e) {
            log("Failed to create database directory: " + fileName);
        }
    }

    @Override
    Connection openConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found", e);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + fileName);
    }
}
