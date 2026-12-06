package com.moewadeul.common.testsupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.sql.DataSource;

public final class RowLockHolder implements AutoCloseable {

    private final Connection connection;

    private RowLockHolder(Connection connection) {
        this.connection = connection;
    }

    public static RowLockHolder open(DataSource dataSource) throws SQLException {
        Connection connection = dataSource.getConnection();
        connection.setAutoCommit(false);
        return new RowLockHolder(connection);
    }

    public RowLockHolder lockForUpdate(String table, long id) throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement("SELECT id FROM " + table + " WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, id);
            statement.executeQuery().close();
        }
        return this;
    }

    @Override
    public void close() throws SQLException {
        try {
            connection.rollback();
            connection.setAutoCommit(true);
        } finally {
            connection.close();
        }
    }
}
