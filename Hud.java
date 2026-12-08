package dev.nova.visuals.hud;

import dev.nova.visuals.module.Module;
import dev.nova.visuals.module.ModuleManager;
import dev.nova.visuals.ui.ClickGuiScreen;
import dev.nova.visuals.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Hud {
    private Hud() {}

    public static void render(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        Theme.tick();
        HudState.pollClicks(mc);
        boolean editing = mc.currentScreen instanceof ClickGuiScreen;
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();

        for (Module m : ModuleManager.all) {
            if (!(m instanceof HudModule h)) continue;
            h.vis = Theme.approach(h.vis, h.enabled ? 1f : 0f, Theme.dt, 12f);
            float v = Theme.fadeOn() ? h.vis : (h.enabled ? 1f : 0f);
            if (v < 0.01f) continue;

            if (!h.placed) { // первый проход за экраном: узнаём размер, затем ставим по умолчанию
                Theme.fade = 0f;
                h.draw(g, mc, true);
                Theme.fade = 1f;
                h.place(sw, sh);
                h.placed = true;
            }
            h.clamp(sw, sh);
            Theme.fade = v;
            try {
                h.draw(g, mc, editing);
            } finally {
                Theme.fade = 1f;
            }
        }
    }
}
