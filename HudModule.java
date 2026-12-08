package dev.nova.visuals.hud;

import dev.nova.visuals.module.Category;
import dev.nova.visuals.module.Module;
import dev.nova.visuals.module.Setting;
import dev.nova.visuals.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public abstract class HudModule extends Module {
    public int x = -10000, y = -10000, w = 40, h = 18;
    public boolean placed;
    /** Прозрачность элемента при включении/выключении (fade in/out). */
    public float vis;
    /** Прозрачность содержимого (элемент появляется/исчезает по ситуации). */
    protected float cv;

    public final Setting bg = bool("Background", true);

    private final float fx, fy;
    private final int ox, oy;

    protected HudModule(String name, String desc, Category c, float fx, float fy, int ox, int oy) {
        super(name, desc, c);
        this.fx = fx; this.fy = fy; this.ox = ox; this.oy = oy;
    }

    /** Рисует элемент в (x, y) и обновляет w/h. editing=true когда открыт ClickGUI. */
    public abstract void draw(DrawContext g, MinecraftClient mc, boolean editing);

    protected void box(DrawContext g, int w, int h) {
        this.w = w; this.h = h;
        if (bg.b) Theme.panel(g, x, y, w, h);
    }

    /** true, если содержимое ещё видно (учитывает плавное исчезновение). */
    protected boolean fadeContent(boolean want, boolean editing) {
        cv = Theme.approach(cv, (want || editing) ? 1f : 0f, Theme.dt, 12f);
        if (!Theme.fadeOn()) cv = (want || editing) ? 1f : 0f;
        return cv > 0.01f;
    }
    protected float pushFade() { float p = Theme.fade; Theme.fade = p * cv; return p; }
    protected void popFade(float p) { Theme.fade = p; }

    public void place(int sw, int sh) {
        x = Math.round(6 + fx * (sw - w - 12)) + ox;
        y = Math.round(6 + fy * (sh - h - 12)) + oy;
    }

    public void clamp(int sw, int sh) {
        x = Math.max(0, Math.min(x, Math.max(0, sw - w)));
        y = Math.max(0, Math.min(y, Math.max(0, sh - h)));
    }
}
