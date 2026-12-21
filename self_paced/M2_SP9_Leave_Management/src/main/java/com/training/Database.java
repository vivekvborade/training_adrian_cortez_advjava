package com.training;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import javax.sql.DataSource;
import org.postgresql.ds.PGSimpleDataSource;

// The DataSource from db.properties, and the two tables
public final class Database {
    private Database() {
    }

    public static DataSource fromProperties() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new SQLException("db.properties not found. Copy db.properties.example to "
                        + "src/main/resources/db.properties, put in your own settings and rebuild the WAR.");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("could not read db.properties", e);
        }
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(settings.getProperty("url"));
        dataSource.setUser(settings.getProperty("user"));
        dataSource.setPassword(settings.getProperty("password"));
        return dataSource;
    }

    public static void createSchema(DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            // an employee's manager is another row of the same table
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS leave_employee (
                        id            SERIAL       PRIMARY KEY,
                        username      VARCHAR(30)  NOT NULL UNIQUE,
                        full_name     VARCHAR(80)  NOT NULL,
                        role          VARCHAR(10)  NOT NULL CHECK (role IN ('EMPLOYEE', 'MANAGER')),
                        manager_id    INT          REFERENCES leave_employee(id),
                        password_hash VARCHAR(200) NOT NULL
                    )""");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS leave_request (
                        id              SERIAL       PRIMARY KEY,
                        employee_id     INT          NOT NULL REFERENCES leave_employee(id),
                        type            VARCHAR(10)  NOT NULL CHECK (type IN ('CASUAL', 'SICK', 'EARNED')),
                        from_date       DATE         NOT NULL,
                        to_date         DATE         NOT NULL,
                        days            INT          NOT NULL CHECK (days > 0),
                        reason          VARCHAR(500) NOT NULL,
                        status          VARCHAR(10)  NOT NULL DEFAULT 'PENDING'
                                        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
                        decided_by      INT          REFERENCES leave_employee(id),
                        decided_at      TIMESTAMP,
                        manager_comment VARCHAR(300),
                        created_at      TIMESTAMP    NOT NULL DEFAULT now(),
                        CHECK (to_date >= from_date)
                    )""");
        }
    }

    static String explain(SQLException e) {
        String state = String.valueOf(e.getSQLState());
        if (state.startsWith("08")) {
            return "the app can't reach its database right now.";
        }
        if (state.equals("28P01")) {
            return "wrong database user name or password. Check db.properties.";
        }
        return "a database error happened.";
    }
}
