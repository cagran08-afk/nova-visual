package dev.nova.visuals.module;

public class MainMenuModule extends Module {
    public final Setting background = mode("Background", 0, "Animated", "Static", "Gradient");
    public final Setting particles = num("Particles", 40, 0, 80, 4);

    public MainMenuModule() {
        super("Main Menu", "Custom title screen", Category.INTERFACE);
    }
}
