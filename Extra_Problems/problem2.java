import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;
 
public class ProductDBv2 {
    static class DBConnection {
 
        private static final String URL = "jdbc:postgresql://localhost:5432/myProduct";
        private static final String USER = "postgres";
        private static final String PASSWORD = "password";
   
        // Utility class: no objects needed
        private DBConnection() { }
   
        public static Connection getConnection() throws SQLException {
            return DriverManager.getConnection(URL, USER, PASSWORD);
        }
    }
 
    static class ProductDAO {
        public static final String query = "Select * FROM product";
 
        public static void getProducts() {
            try (Connection con = DBConnection.getConnection();
                    PreparedStatement  st = con. prepareStatement(query);
                    ResultSet rs = st.executeQuery();
                ) {
                    while (rs.next()) {
                        // product_id(int), product_name(string), product_code (string)
                        int product_id = rs.getInt("product_id");
                        String product_name = rs.getString("product_name");
                        String product_code = rs.getString("product_code");
                        System.out.println("product_id: " + product_id + ", product_name: " + product_name + ", product_code: " + product_code);
                    }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
 
        public static void insertProduct() {
            try (Connection con = DBConnection.getConnection();
                ) {
                    Scanner s = new Scanner(System.in);
                    System.out.println("Enter id: ");
                    int product_id = s.nextInt();
                    System.out.println("Enter name: ");
                    String product_name = s.next();
                    System.out.println("Enter code: ");
                    String product_code = s.next();
 
                    //String query = "INSERT INTO product (product_id, product_name, product_code) VALUES (" + product_id + ", '" + product_name + "', '" + product_code + "')";
                    System.out.println(query);
   
                    String query = "INSERT INTO product (product_id, product_name, product_code) VALUES(?,?,?)";
       
                    PreparedStatement st = con.prepareStatement(query);
                    st.setInt(1,product_id);
                    st.setString(2,product_name);
                    st.setString(3,product_code);
 
                    int result = st.executeUpdate();
 
                    System.out.println("result: " + result);
 
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
        }
 
        public static void deleteProduct() {
            try (Connection con = DBConnection.getConnection();
                ) {
                    Scanner s = new Scanner(System.in);
                    System.out.println("Enter product_id: ");
                    int product_id = s.nextInt();
 
                    String query = "DELETE FROM product WHERE product_id = ?";
 
                    PreparedStatement st = con.prepareStatement(query);
                    st.setInt(1, product_id);
 
                    int result = st.executeUpdate();
                    System.out.println("result: " + result);
 
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
        }
 
        public static void updateProduct() {
            try (Connection con = DBConnection.getConnection();
                ) {
                    Scanner s = new Scanner(System.in);
                    System.out.println("Enter product_id to update: ");
                    int product_id = s.nextInt();
 
                    System.out.println("Enter new product name: ");
                    String product_name = s.next();
                    System.out.println("Enter new product code: ");
                    String product_code = s.next();
 
                    String query = "UPDATE product SET product_name = ?, product_code = ? WHERE product_id = ?";
 
                    PreparedStatement st = con.prepareStatement(query);
                    st.setString(1, product_name);
                    st.setString(2, product_code);
                    st.setInt(3, product_id);
 
                    int result = st.executeUpdate();
                    System.out.println("result: " + result);
 
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
        }
    }
 
    static class Menu {
 
        public void startMenu() {
            Scanner s = new Scanner(System.in);
            while (true) {
                System.out.println("Enter your choice: ");
                System.out.println("1: display, 2: insert, 3: update, 4: delete, 5: exit");
                int choice = Integer.parseInt(s.nextLine());
                switch (choice) {
                    case 1 -> {
                        ProductDAO.getProducts();
                        System.out.println();
                    }
                    case 2 -> {
                        ProductDAO.insertProduct();
                        System.out.println();
                    }
                    case 3 -> {
                        ProductDAO.updateProduct();
                        System.out.println();
                    }
                    case 4 -> {
                        ProductDAO.deleteProduct();
                        System.out.println();
                    }
                    case 5 -> {
                        return;
                    }
                    default -> {
                        System.out.println("Enter a number 1-4 ");
                    }
                }
            }
        }
    }
 
    public static void main(String[] args) {
        // Scanner s = new Scanner(System.in);
        Menu menu = new Menu();
        menu.startMenu();
    }
}