package com.training;

public enum LeaveType {
    CASUAL("Casual leave"), SICK("Sick leave"), EARNED("Earned leave");

    private final String label;

    LeaveType(String label) {
        this.label = label;
    }

    public String getLabel() {                           // ${type.label} in a JSP
        return label;
    }
}
