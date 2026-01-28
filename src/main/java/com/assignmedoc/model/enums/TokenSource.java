package com.assignmedoc.model.enums;

public enum TokenSource {
    EMERGENCY(100, "Emergency"),
    PAID(80, "Paid"),
    FOLLOW_UP(70, "Follow-up"),
    ONLINE(50, "Online"),
    WALK_IN(40, "Walk-in");

    private final int weight;
    private final String displayName;

    TokenSource(int weight, String displayName) {
        this.weight = weight;
        this.displayName = displayName;
    }

    public int getWeight() {
        return weight;
    }

    public String getDisplayName() {
        return displayName;
    }
}
