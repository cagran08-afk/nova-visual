package dev.nova.visuals.module;

import dev.nova.visuals.hud.Elements;
import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    public static final List<Module> all = new ArrayList<>();
    public static ThemeModule theme;
    public static AnimationsModule anim;
    public static HudSettingsModule hudSettings;
    public static MainMenuModule mainMenu;

    private ModuleManager() {}

    private static <T extends Module> T add(T m) { all.add(m); return m; }

    public static void init() {
        all.clear();
        theme = add(new ThemeModule());
        anim = add(new AnimationsModule());
        mainMenu = add(new MainMenuModule());
        hudSettings = add(new HudSettingsModule());

        add(Elements.fps());
        add(Elements.cps());
        add(Elements.speed());
        add(Elements.coords());
        add(Elements.direction());
        add(Elements.serverInfo()).off();
        add(Elements.armor());
        add(Elements.effects());
        add(Elements.itemInfo()).off();
        add(Elements.keystrokes());
        add(Elements.targetHud());
    }
}
