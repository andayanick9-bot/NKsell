package com.nksell;

public enum Category {
    CROPS("Crops", "<green>"),
    MINERALS("Minerals", "<aqua>"),
    MOB_DROPS("Mob Drops", "<red>"),
    OTHERS("Blocks & Others", "<gray>");

    private final String display;
    private final String color;

    Category(String display, String color) {
        this.display = display;
        this.color = color;
    }

    public String display() {
        return display;
    }

    public String color() {
        return color;
    }

    public String colored() {
        return color + display;
    }
}
