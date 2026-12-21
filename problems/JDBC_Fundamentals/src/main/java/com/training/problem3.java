package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.NoSuchElementException;
import java.util.Scanner;

// 23.3: Insert 3 students using PreparedStatement.
public class problem3 {
    static final String INSERT = "INSERT INTO student (name, email) VALUES (?, ?)";

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try (Connection connection = Db.connect();
             // RETURN_GENERATED_KEYS: lets us read the id the database gave each new row
             PreparedStatement insert = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {

            int added = 0;
            while (added < 3) {
                System.out.println("Student " + (added + 1) + " of 3");
                String name = Input.readText(sc, "  Name : ", 100);
                String email = Input.readEmail(sc, "  Email: ");

                // the ? marks are filled in safely, so a name like O'Brien can't break the SQL
                insert.setString(1, name);
                insert.setString(2, email);
                try {
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        keys.next();
                        System.out.println("  Added " + name + " with id " + keys.getInt(1));
                    }
                    added++;
                } catch (SQLException e) {
                    if (!Db.DUPLICATE.equals(e.getSQLState())) {
                        throw e;
                    }
                    System.out.println("  That email is already used. Please enter this student again.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nInput closed. Students added before this were saved.");
        }
    }
}
