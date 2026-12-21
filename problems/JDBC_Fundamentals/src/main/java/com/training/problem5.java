package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.Scanner;

// 23.5: Update a student's email by id and print how many rows changed.
public class problem5 {
    static final String UPDATE = "UPDATE student SET email = ? WHERE id = ?";

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        try (Connection connection = Db.connect();
             PreparedStatement update = connection.prepareStatement(UPDATE)) {

            int id = Input.readInt(sc, "Student id: ");
            String email = Input.readEmail(sc, "New email: ");

            update.setString(1, email);
            update.setInt(2, id);
            int changed = update.executeUpdate();        // the number of rows the UPDATE changed

            System.out.println("Rows changed: " + changed);
            if (changed == 0) {
                System.out.println("There is no student with id " + id + ".");
            }
        } catch (SQLException e) {
            if (Db.DUPLICATE.equals(e.getSQLState())) {
                System.out.println("Error: another student already has that email. Nothing was changed.");
            } else {
                System.out.println("Error: " + Db.explain(e));
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nInput closed. Nothing was changed.");
        }
    }
}
