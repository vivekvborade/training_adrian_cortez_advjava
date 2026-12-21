package com.training;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

// A normal page: it starts a session (one more active user) and reads from the pool
@WebServlet("/home")
public class HomeServlet extends HttpServlet {
    public record Book(String title, String author) {
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();       // makes a session on the first visit
        Integer visits = (Integer) session.getAttribute("visits");
        session.setAttribute("visits", visits == null ? 1 : visits + 1);

        DataSource pool = (DataSource) getServletContext().getAttribute(AppLifecycle.POOL);
        if (pool == null) {
            request.setAttribute("problem", "The book list is not available: the database could not be reached.");
        } else {
            try (Connection connection = pool.getConnection();      // borrowed from the pool ...
                 PreparedStatement select = connection.prepareStatement("SELECT title, author FROM monitor_book ORDER BY title");
                 ResultSet rows = select.executeQuery()) {
                List<Book> books = new ArrayList<>();
                while (rows.next()) {
                    books.add(new Book(rows.getString(1), rows.getString(2)));
                }
                request.setAttribute("books", books);
            } catch (SQLException e) {                                // ... and given back here
                log("Could not read the books", e);
                request.setAttribute("problem", "The book list is not available right now.");
            }
        }
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
