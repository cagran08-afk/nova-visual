package dev.nova.visuals.module;

public enum Category {
    DISPLAY("Display"), PLAYER("Player"), COMBAT("Combat"), HUD("HUD"), INTERFACE("Interface");
    public final String label;
    Category(String l) { label = l; }
}
