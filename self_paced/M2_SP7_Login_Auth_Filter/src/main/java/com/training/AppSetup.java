package com.training;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.time.Clock;
import java.time.Duration;

// Runs once when Tomcat starts the app: makes the user store and the token store
// and puts them where every servlet and filter can find them.
@WebListener
public class AppSetup implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        var context = event.getServletContext();
        context.setAttribute(UserStore.class.getName(), new UserStore());
        context.setAttribute(RememberMeTokens.class.getName(),
                new RememberMeTokens(Clock.systemUTC(), Duration.ofDays(14)));
    }
}
