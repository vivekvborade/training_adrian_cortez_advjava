import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class OrderAnalytics {
    static final long BIG_ORDER = 5000;

    public static void main(String[] args) {
        List<Customer> customers = SeedData.customers();
        List<Product> products = SeedData.products();
        List<Order> orders = SeedData.orders(customers, products);
        System.out.println("Data: " + customers.size() + " customers, " + products.size()
                + " products, " + orders.size() + " orders");

        title("1. Total revenue");
        System.out.println(money(totalRevenue(orders)));

        title("2. Revenue per category");
        revenuePerCategory(orders).forEach((category, revenue) ->
                System.out.printf("%-12s %12s%n", category, money(revenue)));

        title("3. Top 5 customers");
        topCustomers(orders, 5).forEach(entry ->
                System.out.printf("%-12s %12s%n", entry.getKey().name(), money(entry.getValue())));

        title("4. Products never ordered");
        neverOrdered(products, orders).forEach(p -> System.out.println(p.name()));

        title("5. Orders above " + money(BIG_ORDER));
        Map<Boolean, List<Order>> split = splitBySize(orders);
        System.out.println("Above       : " + split.get(true).size() + " orders");
        System.out.println("Not above   : " + split.get(false).size() + " orders");
        split.get(true).forEach(o ->
                System.out.printf("  Order %-4d %-10s %12s%n", o.id(), o.customer().name(), money(o.total())));

        title("6. Products by category, then highest price first");
        sortedProducts(products).forEach(p ->
                System.out.printf("%-12s %-18s %12s%n", p.category(), p.name(), money(p.price())));
    }

    // ---------- the reports: streams only, no loops ----------

    static long totalRevenue(List<Order> orders) {
        return orders.stream()
                .mapToLong(Order::total)
                .sum();
    }

    // flatMap turns "a stream of orders" into "a stream of all their items"
    static Map<String, Long> revenuePerCategory(List<Order> orders) {
        return orders.stream()
                .flatMap(order -> order.items().stream())
                .collect(Collectors.groupingBy(
                        item -> item.product().category(),       // the group
                        TreeMap::new,                            // keeps categories in A to Z order
                        Collectors.summingLong(OrderItem::total)));      // added up for each group
    }

    static List<Map.Entry<Customer, Long>> topCustomers(List<Order> orders, int howMany) {
        Map<Customer, Long> spending = orders.stream()
                .collect(Collectors.groupingBy(Order::customer, Collectors.summingLong(Order::total)));

        return spending.entrySet().stream()
                .sorted(Map.Entry.<Customer, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(entry -> entry.getKey().name()))          // if two spent the same
                .limit(howMany)
                .toList();
    }

    static List<Product> neverOrdered(List<Product> products, List<Order> orders) {
        Set<Product> ordered = orders.stream()
                .flatMap(order -> order.items().stream())
                .map(OrderItem::product)
                .collect(Collectors.toSet());

        return products.stream()
                .filter(product -> !ordered.contains(product))
                .toList();
    }

    // partitioningBy always gives two groups: true and false
    static Map<Boolean, List<Order>> splitBySize(List<Order> orders) {
        return orders.stream()
                .collect(Collectors.partitioningBy(order -> order.total() > BIG_ORDER));
    }

    static List<Product> sortedProducts(List<Product> products) {
        return products.stream()
                .sorted(Comparator.comparing(Product::category)
                        .thenComparing(Product::price, Comparator.reverseOrder()))
                .toList();
    }

    // ---------- printing ----------

    private static void title(String text) {
        System.out.println();
        System.out.println(text);
        System.out.println("-".repeat(text.length()));
    }

    private static String money(long rupees) {
        return String.format("Rs %,d", rupees);
    }
}

record Customer(int id, String name) {
}

record Product(int id, String name, String category, long price) {       // price in whole rupees
}

record OrderItem(Product product, int quantity) {
    long total() {
        return product.price() * quantity;
    }
}

record Order(int id, Customer customer, List<OrderItem> items) {
    long total() {
        return items.stream().mapToLong(OrderItem::total).sum();
    }
}

// Makes the sample data.
final class SeedData {
    private static final int ORDER_COUNT = 50;
    private static final int NOT_SOLD = 3;               // the last 3 products are never ordered

    private SeedData() {
    }

    static List<Customer> customers() {
        List<String> names = List.of("Adrian", "Maria", "Sara", "Leo", "John",
                "Priya", "Ravi", "Anita", "Carlos", "Emma");
        return IntStream.range(0, names.size())
                .mapToObj(i -> new Customer(i + 1, names.get(i)))
                .toList();
    }

    static List<Product> products() {
        return List.of(
                new Product(1, "Headphones", "Electronics", 2499),
                new Product(2, "Keyboard", "Electronics", 1799),
                new Product(3, "Mouse", "Electronics", 799),
                new Product(4, "Phone charger", "Electronics", 999),
                new Product(5, "Java book", "Books", 650),
                new Product(6, "SQL book", "Books", 550),
                new Product(7, "Novel", "Books", 350),
                new Product(8, "Comic", "Books", 199),
                new Product(9, "T-shirt", "Clothing", 499),
                new Product(10, "Jeans", "Clothing", 1499),
                new Product(11, "Jacket", "Clothing", 2999),
                new Product(12, "Socks", "Clothing", 149),
                new Product(13, "Coffee mug", "Home", 299),
                new Product(14, "Desk lamp", "Home", 1199),
                new Product(15, "Pillow", "Home", 699),
                new Product(16, "Football", "Sports", 899),
                new Product(17, "Yoga mat", "Sports", 1099),
                new Product(18, "Smart watch", "Electronics", 8999),
                new Product(19, "Wall clock", "Home", 849),
                new Product(20, "Tennis racket", "Sports", 3499));
    }

    static List<Order> orders(List<Customer> customers, List<Product> products) {
        Random random = new Random(42);                  // a fixed seed gives the same orders every run
        return IntStream.rangeClosed(1, ORDER_COUNT)
                .mapToObj(id -> new Order(
                        id,
                        customers.get(random.nextInt(customers.size())),
                        randomItems(products, random)))
                .toList();
    }

    // 1 to 3 different products, with a quantity of 1 to 3 each
    private static List<OrderItem> randomItems(List<Product> products, Random random) {
        int howMany = random.nextInt(1, 4);              // 4 is not included
        return random.ints(0, products.size() - NOT_SOLD)
                .distinct()
                .limit(howMany)
                .mapToObj(i -> new OrderItem(products.get(i), random.nextInt(1, 4)))
                .toList();
    }
}
