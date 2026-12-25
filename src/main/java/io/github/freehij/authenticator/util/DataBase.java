package io.github.freehij.authenticator.util;

public interface DataBase {
    boolean isRegistered(String name);

    void set(String name, String password);

    void remove(String name);

    boolean checkPassword(String name, String password);

    void save();

    default void close() { }
}
