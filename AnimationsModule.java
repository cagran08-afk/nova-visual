package dev.nova.visuals.module;

public class AnimationsModule extends Module {
    public final Setting speed = num("Speed", 1.0, 0.5, 2.0, 0.1);
    public final Setting easing = mode("Easing", 0, "Smooth", "Snappy", "Soft");
    public final Setting fade = bool("Fade in/out", true);
    public final Setting slide = bool("Window slide", true);
    public final Setting dim = bool("Dim background", true);

    public AnimationsModule() {
        super("Animations", "Master switch for all UI animations", Category.INTERFACE);
    }
}
