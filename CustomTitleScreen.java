package dev.nova.visuals.ui;

import dev.nova.visuals.module.MainMenuModule;
import dev.nova.visuals.module.ModuleManager;
import dev.nova.visuals.util.Edge;
import dev.nova.visuals.util.Input;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public class CustomTitleScreen extends Screen {
    private static final String[] LABELS = {"Singleplayer", "Multiplayer", "Options", "Nova Settings", "Quit"};
    private final float[] hov = new float[LABELS.length];
    private final Edge click = new Edge(true);
    private float intro;
    private final long born = System.currentTimeMillis();

    public CustomTitleScreen() { super(Text.literal("Nova")); }

    @Override public boolean shouldCloseOnEsc() { return false; }

    private void act(int i) {
        switch (i) {
            case 0 -> client.setScreen(new SelectWorldScreen(this));
            case 1 -> client.setScreen(new MultiplayerScreen(this));
            case 2 -> client.setScreen(new OptionsScreen(this, client.options));
            case 3 -> client.setScreen(new ClickGuiScreen(this));
            default -> client.scheduleStop();
        }
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        Theme.tick();
        float dt = Theme.dt;
        intro = Theme.approach(intro, 1f, dt, 2.2f);
        boolean lc = click.fire(Input.mouse(0));
        double t = (System.currentTimeMillis() - born) / 1000.0;
        MainMenuModule mm = ModuleManager.mainMenu;

        drawBackground(g, t, mm);

        int bx = 56, bw = Math.min(214, width - 90), bh = 30, gap = 8;
        int total = LABELS.length * (bh + gap) - gap;
        int sy = Math.max(110, height / 2 - total / 2 + 36);

        // логотип
        float lt = Theme.ease(intro * 1.4f);
        int lx = Math.round(bx - (1 - lt) * 30);
        Theme.bigText(g, "NOVA", lx, sy - 84, 4f, Theme.accent());
        Theme.text(g, "VISUAL CLIENT", lx + 3, sy - 44, Theme.DIM);
        Theme.fill(g, lx + 3, sy - 32, lx + 3 + Math.round(60 * lt), sy - 31, Theme.alpha(Theme.accent(), 200));

        for (int i = 0; i < LABELS.length; i++) {
            float st = Theme.ease(Math.max(0f, Math.min(1f, intro * 1.8f - i * 0.18f)));
            int by = sy + i * (bh + gap);
            boolean over = Theme.in(mx, my, bx, by, bw, bh);
            hov[i] = Theme.approach(hov[i], over ? 1f : 0f, dt, 14f);
            int px = bx + Math.round(-(1 - st) * 50 + hov[i] * 8);

            Theme.roundRect(g, px, by, bw, bh, 8, Theme.alpha(Theme.BG2, 0xD8));
            Theme.roundRect(g, px, by, bw, bh, 8, Theme.alpha(Theme.accent(), Math.round(hov[i] * 60)));
            Theme.roundRect(g, px, by + 6, 2 + Math.round(hov[i] * 2), bh - 12, 1, Theme.accent());
            Theme.text(g, LABELS[i], px + 16, by + 11, Theme.mix(Theme.DIM, Theme.TEXT, hov[i]));
            Theme.text(g, ">", px + bw - 18, by + 11, Theme.alpha(Theme.accent(), Math.round(hov[i] * 255)));

            if (over && lc && st > 0.9f) { act(i); return; }
        }

        String ver = "Minecraft 1.21.11";
        Theme.text(g, ver, width - Theme.width(ver) - 8, height - 14, Theme.alpha(Theme.DIM, 160));
        Theme.text(g, "RShift - Nova settings", 8, height - 14, Theme.alpha(Theme.DIM, 160));

        // мягкое появление экрана из тьмы
        if (Theme.fadeOn() && intro < 1f) {
            int a = Math.round(255 * (1f - Theme.ease(Math.min(1f, intro * 2.5f))));
            g.fill(0, 0, width, height, Theme.alpha(0x000000, a));
        }
    }

    private void drawBackground(DrawContext g, double t, MainMenuModule mm) {
        g.fillGradient(0, 0, width, height, 0xFF171326, 0xFF0A0B10);
        int style = mm == null ? 0 : mm.background.mode; // 0 animated, 1 static, 2 gradient only
        if (style == 2) return;
        double tt = style == 0 ? t : 0;
        orb(g, (int) (width * 0.72 + Math.sin(tt * 0.5) * 50), (int) (height * 0.34 + Math.cos(tt * 0.4) * 30), 120, Theme.accent1());
        orb(g, (int) (width * 0.55 + Math.cos(tt * 0.35) * 40), (int) (height * 0.62 + Math.sin(tt * 0.45) * 36), 90, Theme.accent2());
        orb(g, (int) (width * 0.92 + Math.sin(tt * 0.3) * 20), (int) (height * 0.9), 100, Theme.accent1());

        int count = mm == null ? 40 : mm.particles.i();
        int w = Math.max(1, width), h = Math.max(1, height);
        for (int i = 0; i < count; i++) {
            float sp = 6 + (i * 7 % 13);
            int px = (int) (((i * 977) % w + tt * sp) % w);
            int py = (int) ((i * 613) % h + Math.sin(tt * 0.7 + i) * 6);
            int a = 30 + (i * 37 % 60);
            g.fill(px, py, px + 2, py + 2, Theme.alpha(i % 3 == 0 ? Theme.accent2() : 0xFFFFFF, a));
        }
    }

    private static void orb(DrawContext g, int cx, int cy, int r, int color) {
        for (int k = 0; k < 4; k++) Theme.circle(g, cx, cy, Math.round(r * (1f - k * 0.22f)), Theme.alpha(color, 9));
    }
}
