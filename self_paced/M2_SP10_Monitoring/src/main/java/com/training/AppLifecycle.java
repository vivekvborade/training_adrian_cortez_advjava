package com.training;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Collections;
import java.util.Properties;

// contextInitialized: runs once when Tomcat starts the app  -> opens the connection pool
// contextDestroyed:   runs once when Tomcat stops the app   -> closes it again
// Without the close, every redeploy would leave old connections and a pool thread behind.
@WebListener
public class AppLifecycle implements ServletContextListener {
    static final String POOL = "pool";
    static final String STARTED = "startedAt";

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        // the counters first, so they work even if the database is down
        context.setAttribute(RequestStats.class.getName(), new RequestStats());
        context.setAttribute(SessionCounter.class.getName(), new SessionCounter());
        context.setAttribute(STARTED, Instant.now());
        try {
            HikariDataSource pool = openPool();
            createTable(pool);
            context.setAttribute(POOL, pool);
            context.log("Connection pool started: " + pool.getPoolName());
        } catch (SQLException | RuntimeException e) {
            context.log("The connection pool could not start: " + e.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        if (context.getAttribute(POOL) instanceof HikariDataSource pool) {
            pool.close();                                  // closes every connection and the pool's own thread
            context.log("Connection pool closed: " + pool.getPoolName());
        }
        // The PostgreSQL driver came inside this WAR and registered itself with DriverManager.
        // Unregister it, or Tomcat keeps this app's classes in memory after it is removed.
        ClassLoader appLoader = Thread.currentThread().getContextClassLoader();
        for (Driver driver : Collections.list(DriverManager.getDrivers())) {
            if (driver.getClass().getClassLoader() == appLoader) {
                try {
                    DriverManager.deregisterDriver(driver);
                    context.log("JDBC driver unregistered: " + driver.getClass().getName());
                } catch (SQLException e) {
                    context.log("Could not unregister " + driver.getClass().getName(), e);
                }
            }
        }
    }

    private static HikariDataSource openPool() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = AppLifecycle.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new SQLException("db.properties not found. Copy db.properties.example to "
                        + "src/main/resources/db.properties and rebuild the WAR.");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("could not read db.properties", e);
        }
        HikariConfig config = new HikariConfig();
        // Named here because DriverManager, which belongs to Tomcat, does not find a driver
        // that is inside this WAR by itself ("Failed to get driver instance").
        config.setDriverClassName("org.postgresql.Driver");
        config.setJdbcUrl(settings.getProperty("url"));
        config.setUsername(settings.getProperty("user"));
        config.setPassword(settings.getProperty("password"));
        config.setPoolName("MonitoringPool");
        config.setMaximumPoolSize(5);
        config.setConnectionTimeout(5_000);
        return new HikariDataSource(config);
    }

    private static void createTable(HikariDataSource pool) throws SQLException {
        try (Connection connection = pool.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS monitor_book (
                        id     SERIAL       PRIMARY KEY,
                        title  VARCHAR(100) NOT NULL,
                        author VARCHAR(100) NOT NULL
                    )""");
            statement.executeUpdate("""
                    INSERT INTO monitor_book (title, author)
                    SELECT * FROM (VALUES ('Effective Java', 'Joshua Bloch'), ('Clean Code', 'Robert C. Martin'),
                                          ('Head First Java', 'Kathy Sierra'), ('Java Concurrency in Practice', 'Brian Goetz'))
                                  AS v(title, author)
                    WHERE NOT EXISTS (SELECT 1 FROM monitor_book)""");
        }
    }
}
