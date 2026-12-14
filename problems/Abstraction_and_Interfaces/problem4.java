public class MultiInterfaceDemo {
    public static void main(String[] args) {
        AllInOnePrinter device = new AllInOnePrinter();
        device.print();
        device.scan();

        Printable p = device;        // the same object can be used as either type
        Scannable s = device;
        p.print();
        s.scan();
    }
}

interface Printable {
    void print();
}

interface Scannable {
    void scan();
}

// a class can extend only one class, but it can implement many interfaces
class AllInOnePrinter implements Printable, Scannable {
    @Override
    public void print() {
        System.out.println("Printing document...");
    }

    @Override
    public void scan() {
        System.out.println("Scanning document...");
    }
}

