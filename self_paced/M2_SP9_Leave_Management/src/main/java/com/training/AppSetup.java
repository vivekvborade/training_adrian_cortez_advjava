package com.training;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.SQLException;
import javax.sql.DataSource;

// Runs once when Tomcat starts the app: connects, makes the tables and the practice accounts,
// and shares the DAOs (the model) with every servlet
@WebListener
public class AppSetup implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        try {
            DataSource dataSource = Database.fromProperties();
            Database.createSchema(dataSource);
            EmployeeDao employees = new EmployeeDao(dataSource);
            employees.addPracticeAccountsIfEmpty();
            context.setAttribute(EmployeeDao.class.getName(), employees);
            context.setAttribute(LeaveDao.class.getName(), new LeaveDao(dataSource));
        } catch (SQLException e) {
            context.log("The leave app could not start its database: " + e.getMessage());
        }
    }
}
