package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// 23.4: Fetch and print all students from the table.
public class problem4 {
    static final String SELECT_ALL = "SELECT id, name, email FROM student ORDER BY id";

    public static void main(String[] args) {
        try (Connection connection = Db.connect();
             PreparedStatement select = connection.prepareStatement(SELECT_ALL);
             ResultSet rows = select.executeQuery()) {

            System.out.printf("%-5s %-25s %s%n", "ID", "NAME", "EMAIL");
            int count = 0;
            while (rows.next()) {                        // moves to the next row; false when there are none left
                System.out.printf("%-5d %-25s %s%n", rows.getInt("id"), rows.getString("name"), rows.getString("email"));
                count++;
            }
            System.out.println(count == 0 ? "The table is empty. Run problem3 to add students." : count + " student(s)");
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        }
    }
}
