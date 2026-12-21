package com.training;

import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

// Tomcat calls these when a session starts and when one ends (logout, or 30 minutes
// without a request). Each session is one visitor, so this counts the active users.
@WebListener
public class ActiveUserListener implements HttpSessionListener {
    @Override
    public void sessionCreated(HttpSessionEvent event) {
        counter(event).started();
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        counter(event).ended();
    }

    private static SessionCounter counter(HttpSessionEvent event) {
        return (SessionCounter) event.getSession().getServletContext().getAttribute(SessionCounter.class.getName());
    }
}
