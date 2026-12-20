public class IntegerCacheDemo {
    public static void main(String[] args) {
        Integer a = 127;             // autoboxing: int -> Integer
        Integer b = 127;
        Integer c = 128;
        Integer d = 128;

        System.out.println("127 == 127      : " + (a == b));
        System.out.println("128 == 128      : " + (c == d));
        System.out.println("128 equals 128  : " + c.equals(d));

        // == on two Integer objects asks "are they the same object?"
        // Java keeps ready-made Integer objects for -128 to 127 and reuses them,
        // so a and b are the same object. 128 is outside that range, so c and d
        // are two separate objects. equals() compares the values, so use that.
    }
}
