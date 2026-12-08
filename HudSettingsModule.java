package dev.nova.visuals.module;

import dev.nova.visuals.hud.HudModule;

public class HudSettingsModule extends Module {
    public final Setting snap = bool("Snap to grid", true);
    public final Setting grid = num("Grid size", 4, 2, 16, 2);
    public final Setting shadow = bool("Text shadow", false);

    public HudSettingsModule() {
        super("HUD Settings", "Dragging, grid and text options for all HUD elements", Category.HUD);
        toggleable = false;
        button("Reset HUD positions", () -> {
            for (Module m : ModuleManager.all) if (m instanceof HudModule h) h.placed = false;
        });
    }
}
