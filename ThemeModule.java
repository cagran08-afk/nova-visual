package dev.nova.visuals.module;

public class ThemeModule extends Module {
    public final Setting accent = mode("Accent", 2, "Primary", "Secondary", "Gradient");
    public final Setting primary = color("Primary color", 0x9B5CFF);
    public final Setting secondary = color("Secondary color", 0x55D6FF);
    public final Setting glow = mode("Glow", 2, "Off", "Low", "High");
    public final Setting opacity = num("Opacity", 80, 40, 100, 5);
    public final Setting rounding = num("Rounding", 6, 0, 10, 1);

    public ThemeModule() {
        super("Theme", "Colors, glow and panel style", Category.INTERFACE);
        toggleable = false;
    }
}
