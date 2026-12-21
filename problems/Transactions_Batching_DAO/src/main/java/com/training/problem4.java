package com.training;

import java.sql.SQLException;

// 24.4: Create a StudentDao interface with save, findById, findAll, delete and implement it.
public class problem4 {
    public static void main(String[] args) {
        try {
            // Db::connect uses DriverManager: a new connection for every call
            StudentDao dao = new JdbcStudentDao(Db::connect);
            StudentMenu.run(dao);
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        }
    }
}
