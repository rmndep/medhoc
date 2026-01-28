package com.assignmedoc.model.enums;

public enum TokenStatus {
    ACTIVE("Active"),
    CANCELLED("Cancelled"),
    NO_SHOW("No Show"),
    COMPLETED("Completed"),
    WAITLISTED("Waitlisted");

    private final String displayName;

    TokenStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
