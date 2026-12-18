/**
 * Day 1 practice problem: the difference between JDK, JRE and JVM in 5 lines.
 */
public class JavaPlatform {
    public static void main(String[] args) {
        System.out.println("1. JVM (Java Virtual Machine): loads, verifies and runs bytecode (.class files); there is a different JVM for each OS.");
        System.out.println("2. JRE (Java Runtime Environment): JVM + core libraries (java.lang, java.util, java.io) - everything needed to RUN a program.");
        System.out.println("3. JDK (Java Development Kit): JRE + tools (javac, java, javap, jar, javadoc, jshell) - needed to WRITE and COMPILE programs.");
        System.out.println("4. They are nested: JDK contains the JRE, and the JRE contains the JVM. Users need a runtime; developers need the JDK.");
        System.out.println("5. Bytecode is platform-independent, the JVM is platform-dependent - that is how Java is 'Write Once, Run Anywhere'.");
    }
}