package com.training;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.SQLException;
import javax.sql.DataSource;

// Runs once when Tomcat starts the app: connects, makes the tables, and shares the DAOs
@WebListener
public class AppSetup implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        try {
            DataSource dataSource = Database.fromProperties();
            Database.createSchema(dataSource);
            context.setAttribute(ProductDao.class.getName(), new ProductDao(dataSource));
            context.setAttribute(OrderDao.class.getName(), new OrderDao(dataSource));
        } catch (SQLException e) {
            context.log("The shop could not start its database: " + e.getMessage());
            // the servlets see that the DAOs are missing and show a friendly page
        }
    }
}
