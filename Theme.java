package dev.nova.visuals.ui;

import dev.nova.visuals.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Цвета, анимационные утилиты и примитивы отрисовки. Все примитивы учитывают глобальный {@link #fade}. */
public final class Theme {
    private Theme() {}

    public static final int BG = 0xFF101116, BG2 = 0xFF191B24;
    public static final int TEXT = 0xFFFFFFFF, DIM = 0xFFA9ADBD;

    /** Глобальный множитель прозрачности (fade in/out), 1 = без изменений. */
    public static float fade = 1f;

    // ---------- время ----------
    public static float dt = 0.016f;
    private static long last = System.nanoTime();

    public static void tick() {
        long n = System.nanoTime();
        if (n - last < 1_000_000L) return; // в этом кадре уже обновляли
        dt = Math.min(0.1f, (n - last) / 1e9f);
        last = n;
    }

    // ---------- настройки анимаций ----------
    public static boolean animOn() { return ModuleManager.anim == null || ModuleManager.anim.enabled; }
    public static boolean fadeOn() { return animOn() && (ModuleManager.anim == null || ModuleManager.anim.fade.b); }
    public static boolean slideOn() { return animOn() && (ModuleManager.anim == null || ModuleManager.anim.slide.b); }
    public static boolean dimOn() { return ModuleManager.anim == null || ModuleManager.anim.dim.b; }
    private static float speedMul() { return ModuleManager.anim == null ? 1f : (float) ModuleManager.anim.speed.n; }

    /** Экспоненциальное приближение; при выключенных анимациях значение мгновенно равно цели. */
    public static float approach(float cur, float target, float dt, float speed) {
        if (!animOn()) return target;
        float r = cur + (target - cur) * Math.min(1f, dt * speed * speedMul());
        return Math.abs(r - target) < 0.002f ? target : r;
    }

    public static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        int mode = ModuleManager.anim == null ? 0 : ModuleManager.anim.easing.mode;
        return switch (mode) {
            case 1 -> { float u = 1f - t; yield 1f - u * u * u * u * u; }
            case 2 -> 0.5f - 0.5f * (float) Math.cos(Math.PI * t);
            default -> { float u = 1f - t; yield 1f - u * u * u; }
        };
    }

    // ---------- цвета ----------
    public static int alpha(int c, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (c & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >> s) & 0xFF, cb = (b >> s) & 0xFF;
            r |= (Math.round(ca + (cb - ca) * t) & 0xFF) << s;
        }
        return r;
    }

    private static int primary() { return ModuleManager.theme == null ? 0xFF9B5CFF : ModuleManager.theme.primary.color(); }
    private static int secondary() { return ModuleManager.theme == null ? 0xFF55D6FF : ModuleManager.theme.secondary.color(); }

    /** Основной акцент (может плавно переливаться между двумя цветами). */
    public static int accent() {
        if (ModuleManager.theme == null) return primary();
        return switch (ModuleManager.theme.accent.mode) {
            case 0 -> primary();
            case 1 -> secondary();
            default -> mix(primary(), secondary(), (float) (Math.sin(System.currentTimeMillis() / 1400.0) * 0.5 + 0.5));
        };
    }
    public static int accent2() { return secondary(); }
    public static int accent1() { return primary(); }

    public static float opacity() { return ModuleManager.theme == null ? 0.8f : (float) ModuleManager.theme.opacity.n / 100f; }
    public static int radius() { return ModuleManager.theme == null ? 6 : ModuleManager.theme.rounding.i(); }
    /** 0 = выключено, 2 = мягкое, 4 = сильное. */
    public static int glowLayers() { return ModuleManager.theme == null ? 4 : ModuleManager.theme.glow.mode * 2; }
    public static boolean shadow() { return ModuleManager.hudSettings != null && ModuleManager.hudSettings.shadow.b; }

    private static int f(int c) {
        if (fade >= 0.999f) return c;
        return (Math.round((c >>> 24) * Math.max(0f, fade)) << 24) | (c & 0xFFFFFF);
    }

    // ---------- примитивы ----------
    public static void fill(DrawContext g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1, y1, x2, y2, f(c));
    }

    public static void roundRect(DrawContext g, int x, int y, int w, int h, int r, int c) {
        c = f(c);
        if ((c >>> 24) == 0 || w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { g.fill(x, y, x + w, y + h, c); return; }
        g.fill(x, y + r, x + w, y + h - r, c);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, c);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, c);
        }
    }

    /** Круг полосами по 2px: дёшево, годится для больших мягких «орбов». */
    public static void circle(DrawContext g, int cx, int cy, int r, int c) {
        c = f(c);
        if ((c >>> 24) == 0) return;
        for (int dy = -r; dy < r; dy += 2) {
            int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(cx - half, cy + dy, cx + half, cy + dy + 2, c);
        }
    }

    /** Мягкое свечение вокруг прямоугольника (слои с накоплением прозрачности). */
    public static void glow(DrawContext g, int x, int y, int w, int h, int r, int color, int layers, int a) {
        for (int i = layers; i >= 1; i--) roundRect(g, x - i, y - i, w + 2 * i, h + 2 * i, r + i, alpha(color, a));
    }

    /** Стеклянная панель: свечение + полупрозрачный фон + световой кант. */
    public static void panel(DrawContext g, int x, int y, int w, int h) {
        int r = radius();
        int gl = glowLayers();
        if (gl > 0) glow(g, x, y, w, h, r, accent(), gl, gl == 2 ? 9 : 6);
        roundRect(g, x, y, w, h, r, alpha(BG, Math.round(opacity() * 255)));
        fill(g, x + r, y, x + w - r, y + 1, alpha(0xFFFFFF, 38));
        fill(g, x + r, y + h - 1, x + w - r, y + h, alpha(accent(), 140));
    }

    // ---------- текст ----------
    public static void text(DrawContext g, String s, int x, int y, int c) {
        g.drawText(MinecraftClient.getInstance().textRenderer, s, x, y, f(c), shadow());
    }

    public static int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(s); }

    public static void centered(DrawContext g, String s, int cx, int y, int c) {
        text(g, s, cx - width(s) / 2, y, c);
    }

    /** Масштабированный текст (Matrix3x2fStack: pushMatrix/translate/scale/popMatrix, 1.21.8+). */
    public static void bigText(DrawContext g, String s, float x, float y, float scale, int color) {
        var m = g.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        g.drawText(MinecraftClient.getInstance().textRenderer, s, 0, 0, f(color), false);
        m.popMatrix();
    }

    public static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** Анимированный переключатель (t: 0..1). */
    public static void toggle(DrawContext g, int x, int y, int w, int h, float t) {
        roundRect(g, x, y, w, h, h / 2, mix(0xFF2B2E3B, accent(), t));
        int k = h - 2;
        roundRect(g, x + 1 + Math.round(t * (w - h)), y + 1, k, k, k / 2, TEXT);
    }
}
