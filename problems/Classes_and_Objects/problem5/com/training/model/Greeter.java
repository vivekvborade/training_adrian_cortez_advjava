package com.training.model;

public class Greeter {                       // public so other packages can use it
    private String name;

    public Greeter(String name) {            // the constructor must be public too
        this.name = name;
    }

    public String greet() {
        return "Hello, " + name + "!";
    }

    public int ageInYears(int age, int years) {
        return age + years;
    }
}