public class BookDemo {
    public static void main(String[] args) {
        Book b = new Book("Clean Code", "Robert C. Martin", 39.99);
        System.out.println(b);       // println calls toString() automatically
    }
}

class Book {
    private String title;
    private String author;
    private double price;

    Book(String title, String author, double price) {
        this.title = title;
        this.author = author;
        this.price = price;
    }

    @Override
    public String toString() {       // without this, printing gives Book@1b6d3586
        return "Book{title='" + title + "', author='" + author + "', price=" + price + "}";
    }
}

