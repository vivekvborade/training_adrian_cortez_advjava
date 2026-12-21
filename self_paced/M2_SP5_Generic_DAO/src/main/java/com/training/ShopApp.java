package com.training;

import com.zaxxer.hikari.HikariDataSource;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

// SP5: a menu over the two DAOs. Everything goes through GenericDao methods, plus
// findByCategory (one-to-many) and stockValue (the PostgreSQL function).
public class ShopApp {
    private final CategoryDao categories;
    private final ProductDao products;
    private final Scanner sc;

    ShopApp(CategoryDao categories, ProductDao products, Scanner sc) {
        this.categories = categories;
        this.products = products;
        this.sc = sc;
    }

    public static void main(String[] args) {
        try (HikariDataSource pool = Database.pool()) {   // closing the pool closes all its connections
            Database.createSchema(pool);
            ShopApp app = new ShopApp(new CategoryDao(pool), new ProductDao(pool), new Scanner(System.in));
            app.addStarterData();
            app.run();
        } catch (SQLException e) {
            System.out.println("Error: " + Database.explain(e));
        }
    }

    void run() {
        try {
            while (true) {
                System.out.println();
                System.out.println("1) Show all  2) Add category  3) Add product  4) Change product  "
                        + "5) Delete product  6) Delete category  7) Exit");
                String choice = ask("Choose an option: ");
                try {
                    switch (choice) {
                        case "1" -> showAll();
                        case "2" -> System.out.println("Added " + categories.save(new Category(0, askText("Category name: ", 50))));
                        case "3" -> addProduct();
                        case "4" -> changeProduct();
                        case "5" -> System.out.println(products.deleteById(askInt("Product id: ")) ? "Deleted." : "There is no product with that id.");
                        case "6" -> System.out.println(categories.deleteById(askInt("Category id: ")) ? "Deleted." : "There is no category with that id.");
                        case "7" -> {
                            System.out.println("Goodbye!");
                            return;
                        }
                        default -> System.out.println("Please choose 1 to 7.");
                    }
                } catch (SQLException e) {
                    System.out.println("Error: " + Database.explain(e) + " Nothing was changed.");
                }
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println("\nInput closed. Goodbye!");
        }
    }

    private void showAll() throws SQLException {
        List<Category> all = categories.findAll();
        if (all.isEmpty()) {
            System.out.println("There are no categories yet.");
        }
        for (Category category : all) {
            System.out.printf("%n[%d] %s  -  stock value Rs %,.2f%n", category.id(), category.name(),
                    categories.stockValue(category.id()));
            List<Product> inCategory = products.findByCategory(category.id());
            if (inCategory.isEmpty()) {
                System.out.println("      (no products)");
            }
            for (Product p : inCategory) {
                System.out.printf("      %3d  %-25s Rs %,11.2f  x %d%n", p.id(), p.name(), p.price(), p.quantity());
            }
        }
    }

    private void addProduct() throws SQLException {
        int categoryId = askInt("Category id: ");
        if (categories.findById(categoryId).isEmpty()) {
            System.out.println("There is no category with that id.");
            return;
        }
        Product saved = products.save(new Product(0, categoryId, askText("Product name: ", 100),
                askPrice("Price: "), askQuantity("Quantity: ")));
        System.out.println("Added product " + saved.id() + ".");
    }

    private void changeProduct() throws SQLException {
        Optional<Product> found = products.findById(askInt("Product id: "));
        if (found.isEmpty()) {
            System.out.println("There is no product with that id.");
            return;
        }
        Product old = found.get();
        System.out.println("Now: " + old.name() + ", Rs " + old.price() + " x " + old.quantity());
        Product changed = new Product(old.id(), old.categoryId(), old.name(),
                askPrice("New price: "), askQuantity("New quantity: "));
        System.out.println(products.update(changed) ? "Updated." : "That product was deleted in the meantime.");
    }

    void addStarterData() throws SQLException {
        if (!categories.findAll().isEmpty()) {
            return;
        }
        Category electronics = categories.save(new Category(0, "Electronics"));
        Category books = categories.save(new Category(0, "Books"));
        categories.save(new Category(0, "Kitchen"));
        products.save(new Product(0, electronics.id(), "Laptop", new BigDecimal("55999.00"), 4));
        products.save(new Product(0, electronics.id(), "Mouse", new BigDecimal("499.00"), 20));
        products.save(new Product(0, books.id(), "Java for Beginners", new BigDecimal("799.50"), 10));
    }

    // ---------- input ----------

    private String ask(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private String askText(String prompt, int maxLength) {
        while (true) {
            String text = ask(prompt);
            if (!text.isEmpty() && text.length() <= maxLength) {
                return text;
            }
            System.out.println("  Please enter 1 to " + maxLength + " characters.");
        }
    }

    private int askInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(ask(prompt));
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a whole number.");
            }
        }
    }

    private int askQuantity(String prompt) {
        while (true) {
            int quantity = askInt(prompt);
            if (quantity >= 0) {
                return quantity;
            }
            System.out.println("  The quantity can't be negative.");
        }
    }

    private BigDecimal askPrice(String prompt) {
        while (true) {
            try {
                BigDecimal price = new BigDecimal(ask(prompt));
                if (price.signum() > 0 && price.scale() <= 2 && price.compareTo(new BigDecimal("99999999.99")) <= 0) {
                    return price;
                }
            } catch (NumberFormatException e) {
                // ask again below
            }
            System.out.println("  Please enter a price above 0 with at most 2 decimals, like 499 or 99.50.");
        }
    }
}
