import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class ProductDB {
    // one Scanner shared by the whole program
    private static final Scanner SC = new Scanner(System.in);

    static class DBConnection {

        private static final String URL = "jdbc:postgresql://localhost:5432/myProduct";
        private static final String USER = "postgres";
        // read from an environment variable so the password is never in the code
        private static final String PASSWORD = System.getenv("DB_PASSWORD");

        // Utility class: no objects needed
        private DBConnection() { }

        public static Connection getConnection() throws SQLException {
            if (PASSWORD == null) {
                throw new SQLException("Set the DB_PASSWORD environment variable first");
            }
            return DriverManager.getConnection(URL, USER, PASSWORD);
        }
    }

    static class ProductDAO {

        public static void getProducts() {
            String query = "SELECT product_id, product_name, product_code FROM product ORDER BY product_id";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement st = con.prepareStatement(query);
                 ResultSet rs = st.executeQuery()) {

                while (rs.next()) {
                    int product_id = rs.getInt("product_id");
                    String product_name = rs.getString("product_name");
                    String product_code = rs.getString("product_code");
                    System.out.println("product_id: " + product_id + ", product_name: " + product_name + ", product_code: " + product_code);
                }
            } catch (SQLException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        public static void insertProduct() {
            int product_id = readInt("Enter id: ");
            String product_name = readText("Enter name: ");
            String product_code = readText("Enter code: ");

            String query = "INSERT INTO product (product_id, product_name, product_code) VALUES (?, ?, ?)";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement st = con.prepareStatement(query)) {

                st.setInt(1, product_id);        // 1st ?
                st.setString(2, product_name);   // 2nd ?
                st.setString(3, product_code);   // 3rd ?

                int result = st.executeUpdate(); // no query in the brackets here
                System.out.println("Rows inserted: " + result);
            } catch (SQLException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        public static void updateProduct() {
            int product_id = readInt("Enter product_id to update: ");
            String product_name = readText("Enter new product name: ");
            String product_code = readText("Enter new product code: ");

            String query = "UPDATE product SET product_name = ?, product_code = ? WHERE product_id = ?";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement st = con.prepareStatement(query)) {

                st.setString(1, product_name);
                st.setString(2, product_code);
                st.setInt(3, product_id);        // product_id is the 3rd ? here

                int result = st.executeUpdate();
                System.out.println("Rows updated: " + result);
            } catch (SQLException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        public static void deleteProduct() {
            int product_id = readInt("Enter product_id: ");

            String query = "DELETE FROM product WHERE product_id = ?";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement st = con.prepareStatement(query)) {

                st.setInt(1, product_id);

                int result = st.executeUpdate();
                System.out.println("Rows deleted: " + result);
            } catch (SQLException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    static class Menu {

        public void startMenu() {
            while (true) {
                System.out.println("1: display, 2: insert, 3: update, 4: delete, 5: exit");
                int choice = readInt("Enter your choice: ");
                switch (choice) {
                    case 1 -> ProductDAO.getProducts();
                    case 2 -> ProductDAO.insertProduct();
                    case 3 -> ProductDAO.updateProduct();
                    case 4 -> ProductDAO.deleteProduct();
                    case 5 -> {
                        return;
                    }
                    default -> System.out.println("Enter a number 1-5");
                }
                System.out.println();
            }
        }
    }

    // asks again until the user types a whole number
    static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(SC.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    // reads the whole line, so names with spaces work
    static String readText(String prompt) {
        System.out.print(prompt);
        return SC.nextLine().trim();
    }

    public static void main(String[] args) {
        Menu menu = new Menu();
        menu.startMenu();
    }
}