package io.github.freehij.authenticator.util;

import io.github.freehij.authenticator.data.Values;
import io.github.freehij.loader.util.Logger;

import java.sql.*;

public abstract class SQLDataBase implements DataBase {
    record DatabaseEntry(String hash, Cryptography.EncryptionType algorithm) { }

    final String logSrc;
    Connection connection;

    public SQLDataBase(final String logSrc) {
        this.logSrc = "Authenticator/" + logSrc;
    }

    abstract Connection openConnection() throws SQLException;

    synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = openConnection();
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS authenticator (" +
                        "`username` VARCHAR(255) PRIMARY KEY, " +
                        "`algorithm` VARCHAR(32) NOT NULL, " +
                        "`hash` VARCHAR(255) NOT NULL)");
            }
        }
        return connection;
    }

    DatabaseEntry getEntry(String name) {
        try (PreparedStatement statement = getConnection().prepareStatement(
                "SELECT `algorithm`, `hash` FROM authenticator WHERE `username` = ?")) {
            statement.setString(1, name);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                Cryptography.EncryptionType algorithm;
                try {
                    algorithm = Cryptography.EncryptionType.valueOf(result.getString("algorithm"));
                } catch (IllegalArgumentException e) {
                    algorithm = Cryptography.EncryptionType.SHA256;
                }
                return new DatabaseEntry(result.getString("hash"), algorithm);
            }
        } catch (SQLException e) {
            log("Failed to read database entry: " + name);
            return null;
        }
    }

    @Override
    public synchronized boolean isRegistered(String name) {
        try (PreparedStatement statement = getConnection().prepareStatement(
                "SELECT 1 FROM authenticator WHERE `username` = ?")) {
            statement.setString(1, name);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            log("Failed to check registration: " + name);
            return false;
        }
    }

    @Override
    public synchronized void set(String name, String password) {
        try (PreparedStatement statement = getConnection().prepareStatement(
                "REPLACE INTO authenticator (`username`, `algorithm`, `hash`) VALUES (?, ?, ?)")) {
            statement.setString(1, name);
            statement.setString(2, Values.encryptionType.name());
            statement.setString(3, Cryptography.hash(name, password));
            statement.executeUpdate();
        } catch (SQLException e) {
            log("Failed to set password: " + name);
        }
    }

    @Override
    public synchronized void remove(String name) {
        Sessions.eraseSession(name);
        try (PreparedStatement statement = getConnection().prepareStatement(
                "DELETE FROM authenticator WHERE `username` = ?")) {
            statement.setString(1, name);
            statement.executeUpdate();
        } catch (SQLException e) {
            log("Failed to remove database entry: " + name);
        }
    }

    @Override
    public synchronized boolean checkPassword(String name, String password) {
        DatabaseEntry entry = getEntry(name);
        return entry != null && entry.hash.equals(Cryptography.hash(name, password, entry.algorithm));
    }

    @Override
    public void save() { }

    @Override
    public synchronized void close() {
        if (connection == null) return;
        try {
            connection.close();
        } catch (SQLException e) {
            log("Failed to close database");
        }
        connection = null;
    }

    void log(String message) {
        Logger.info(message, logSrc);
    }
}
