package dev.nova.visuals.ui;

import dev.nova.visuals.Config;
import dev.nova.visuals.hud.HudModule;
import dev.nova.visuals.module.Category;
import dev.nova.visuals.module.Module;
import dev.nova.visuals.module.ModuleManager;
import dev.nova.visuals.module.Setting;
import dev.nova.visuals.util.Colors;
import dev.nova.visuals.util.Edge;
import dev.nova.visuals.util.Input;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * ClickGUI. Весь ввод (клики, drag, набор текста) опрашивается через GLFW в render(),
 * поэтому код не зависит от сигнатур Screen-событий, менявшихся в 1.21.9+.
 * Окно адаптируется к размеру экрана; появление/закрытие идут через fade + slide.
 */
public class ClickGuiScreen extends Screen {
    public static long lastClose;

    private static final int[] TYPE = buildTypeKeys();
    private static final int COLOR_H = 60, ITEM_H = 17;

    private final Screen parent;
    private final Edge lE = new Edge(true), rE = new Edge(true), sE = new Edge(true);
    private final boolean[] kPrev = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private boolean bsPrev = true, closing;
    private long bsNext;

    private String query = "";
    private int sel = 0;
    private float selY = -1, open = 0, scroll = 0, scrollT = 0, maxScroll = 0;
    private Setting active;
    private int activePart;
    private HudModule dragging;
    private int dragX, dragY;

    // состояние кадра
    private int fmx, fmy, cy0, cy1;
    private boolean fl, flc, frc;

    public ClickGuiScreen(Screen parent) {
        super(Text.literal("Nova"));
        this.parent = parent;
        for (int k : TYPE) kPrev[k] = Input.key(k);
        bsPrev = Input.key(GLFW.GLFW_KEY_BACKSPACE);
    }

    private static int[] buildTypeKeys() {
        List<Integer> l = new ArrayList<>();
        l.add(GLFW.GLFW_KEY_SPACE);
        l.add(GLFW.GLFW_KEY_MINUS);
        for (int k = GLFW.GLFW_KEY_0; k <= GLFW.GLFW_KEY_9; k++) l.add(k);
        for (int k = GLFW.GLFW_KEY_A; k <= GLFW.GLFW_KEY_Z; k++) l.add(k);
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override public boolean shouldPause() { return false; }

    /** ESC и RShift: плавно закрываем (fade/slide), иначе сразу. */
    @Override public void close() {
        if (closing) return;
        if (Theme.animOn() && (Theme.fadeOn() || Theme.slideOn())) closing = true;
        else finish();
    }

    private void finish() {
        Config.save();
        lastClose = System.currentTimeMillis();
        client.setScreen(parent);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scrollT = Math.max(0, Math.min(maxScroll, scrollT - (float) v * 30f));
        return true;
    }

    // ---------------- ввод текста для поиска ----------------
    private void pollTyping() {
        for (int k : TYPE) {
            boolean p = Input.key(k);
            if (p && !kPrev[k] && query.length() < 24) {
                query += (k >= GLFW.GLFW_KEY_A && k <= GLFW.GLFW_KEY_Z) ? (char) (k + 32) : (char) k;
                scrollT = 0;
            }
            kPrev[k] = p;
        }
        boolean bs = Input.key(GLFW.GLFW_KEY_BACKSPACE);
        long now = System.currentTimeMillis();
        if (bs && (!bsPrev || now > bsNext)) {
            if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
            bsNext = now + (bsPrev ? 45 : 380);
            scrollT = 0;
        }
        bsPrev = bs;
    }

    // ---------------- список модулей ----------------
    private List<Module> visible() {
        List<Module> v = new ArrayList<>();
        String q = query.trim().toLowerCase(Locale.ROOT);
        Category c = Category.values()[sel];
        for (Module m : ModuleManager.all) {
            if (q.isEmpty()) { if (m.cat == c) v.add(m); continue; }
            boolean hit = m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q);
            for (Setting s : m.settings) if (s.name.toLowerCase(Locale.ROOT).contains(q)) hit = true;
            if (hit) v.add(m);
        }
        return v;
    }

    private static int rowH(Setting s) {
        return switch (s.type) {
            case NUMBER -> 30;
            case MODE -> 24 + Math.round(s.expand * (s.modes.length * ITEM_H + 4));
            case COLOR -> 24 + Math.round(s.expand * COLOR_H);
            default -> 22;
        };
    }

    private static int settingsH(Module m) {
        int h = 0;
        for (Setting s : m.settings) h += rowH(s);
        return h > 0 ? h + 6 : 0;
    }

    private static String fmt(Setting s) {
        return s.step >= 1 ? String.valueOf(s.i()) : String.format(Locale.ROOT, "%.1f", s.n);
    }

    // ---------------- рендер ----------------
    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        Theme.tick();
        float dt = Theme.dt;
        open = Theme.approach(open, closing ? 0f : 1f, dt, 10f);
        if (closing && open < 0.03f) { finish(); return; }

        fl = Input.mouse(0);
        flc = lE.fire(fl);
        frc = rE.fire(Input.mouse(1));
        fmx = mx; fmy = my;
        if (!fl) active = null;
        if (sE.fire(Input.key(GLFW.GLFW_KEY_RIGHT_SHIFT))) close();
        if (!closing) pollTyping();

        int W = Math.min(540, width - 16), H = Math.min(340, height - 40);
        float eo = Theme.ease(open);
        int wx = (width - W) / 2;
        int wy = (height - H) / 2 + (Theme.slideOn() ? Math.round((1 - eo) * 18) : 0);
        boolean overWin = Theme.in(mx, my, wx, wy, W, H);

        if (Theme.dimOn()) g.fill(0, 0, width, height, Theme.alpha(0x000000, Math.round(95 * open)));
        handleHudDrag(g, mx, my, overWin && !closing);

        Theme.fade = Theme.fadeOn() ? eo : 1f;
        try {
            drawWindow(g, wx, wy, W, H, dt);
        } finally {
            Theme.fade = 1f;
        }
    }

    private void drawWindow(DrawContext g, int wx, int wy, int W, int H, float dt) {
        int mx = fmx, my = fmy;
        int gl = Theme.glowLayers();
        if (gl > 0) Theme.glow(g, wx, wy, W, H, 10, Theme.accent(), gl + 2, 6);
        Theme.roundRect(g, wx, wy, W, H, 10, Theme.alpha(Theme.BG, 0xE6));
        Theme.fill(g, wx + 10, wy, wx + W - 10, wy + 1, Theme.alpha(0xFFFFFF, 40));

        // шапка + поиск
        Theme.bigText(g, "NOVA", wx + 16, wy + 11, 1.6f, Theme.accent());
        Theme.text(g, "visuals", wx + 70, wy + 17, Theme.DIM);
        int sw = Math.min(180, W - 170), sx = wx + W - sw - 16, sy = wy + 9, sh = 20;
        Theme.roundRect(g, sx, sy, sw, sh, 6, Theme.alpha(Theme.BG2, 0xF0));
        boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
        if (query.isEmpty()) Theme.text(g, "Search modules...", sx + 8, sy + 6, Theme.alpha(Theme.DIM, 150));
        else Theme.text(g, query + (caret ? "_" : ""), sx + 8, sy + 6, Theme.TEXT);
        Theme.fill(g, wx + 10, wy + 40, wx + W - 10, wy + 41, Theme.alpha(0xFFFFFF, 18));

        // сайдбар
        Category[] cats = Category.values();
        int rowS = H < 270 ? 24 : 28;
        float targetY = wy + 50 + sel * rowS;
        selY = selY < 0 ? targetY : Theme.approach(selY, targetY, dt, 16f);
        if (query.isEmpty()) {
            Theme.roundRect(g, wx + 10, Math.round(selY), 108, rowS - 4, 7, Theme.alpha(Theme.accent(), 60));
            Theme.fill(g, wx + 10, Math.round(selY) + 5, wx + 12, Math.round(selY) + rowS - 9, Theme.accent());
        }
        for (int i = 0; i < cats.length; i++) {
            int y = wy + 50 + i * rowS;
            boolean hov = !closing && Theme.in(mx, my, wx + 10, y, 108, rowS - 4);
            boolean on = i == sel && query.isEmpty();
            int cnt = 0;
            for (Module m : ModuleManager.all) if (m.cat == cats[i]) cnt++;
            int ty = y + (rowS - 4 - 8) / 2;
            Theme.text(g, cats[i].label, wx + 22, ty, on ? Theme.TEXT : (hov ? Theme.mix(Theme.DIM, Theme.TEXT, 0.6f) : Theme.DIM));
            String c = String.valueOf(cnt);
            Theme.text(g, c, wx + 110 - Theme.width(c), ty, Theme.alpha(Theme.DIM, 120));
            if (hov && flc) { sel = i; query = ""; scrollT = 0; scroll = 0; }
        }
        Theme.text(g, "RShift to close", wx + 14, wy + H - 16, Theme.alpha(Theme.DIM, 130));

        // контент
        int cx = wx + 130, cw = W - 140;
        cy0 = wy + 48;
        int ch = H - 58;
        cy1 = cy0 + ch;
        int cwid = cw - 8;

        scroll = Theme.approach(scroll, scrollT, dt, 14f);
        List<Module> list = visible();
        g.enableScissor(cx, cy0, cx + cw, cy1);
        float yy = cy0 - scroll;
        for (Module m : list) {
            m.expand = Theme.approach(m.expand, m.open ? 1f : 0f, dt, 12f);
            m.anim = Theme.approach(m.anim, m.enabled ? 1f : 0f, dt, 14f);
            int cardH = 30 + Math.round(m.expand * settingsH(m));
            int y0 = Math.round(yy);
            if (y0 + cardH >= cy0 && y0 <= cy1) drawCard(g, m, cx, y0, cwid, cardH, dt);
            yy += cardH + 6;
        }
        float total = yy - (cy0 - scroll);
        maxScroll = Math.max(0, total - ch);
        scrollT = Math.min(scrollT, maxScroll);
        if (list.isEmpty()) Theme.centered(g, "No results", cx + cw / 2, cy0 + 40, Theme.DIM);
        g.disableScissor();

        if (maxScroll > 0) {
            int th = Math.max(20, Math.round(ch * ch / total));
            int ty = cy0 + Math.round((ch - th) * (scroll / maxScroll));
            Theme.roundRect(g, cx + cw - 3, ty, 3, th, 1, Theme.alpha(Theme.accent(), 150));
        }
        Theme.centered(g, "Drag HUD elements anywhere  |  Right click a module to expand", width / 2, wy + H + 8, Theme.alpha(Theme.DIM, 170));
    }

    // ---------------- карточка модуля ----------------
    private void drawCard(DrawContext g, Module m, int cx, int y0, int cwid, int cardH, float dt) {
        boolean inView = !closing && fmy >= cy0 && fmy < cy1;
        boolean hov = inView && Theme.in(fmx, fmy, cx, y0, cwid, 30);
        boolean hasSet = !m.settings.isEmpty();

        Theme.roundRect(g, cx, y0, cwid, cardH, 8, Theme.alpha(Theme.BG2, 0xEA));
        if (hov) Theme.roundRect(g, cx, y0, cwid, cardH, 8, Theme.alpha(0xFFFFFF, 9));
        if (m.anim > 0.02f) Theme.roundRect(g, cx, y0 + 7, 3, 16, 1, Theme.alpha(Theme.accent(), Math.round(m.anim * 255)));

        Theme.text(g, m.name, cx + 12, y0 + 6, Theme.mix(Theme.DIM, Theme.TEXT, m.toggleable ? m.anim : 1f));
        Theme.text(g, m.desc, cx + 12, y0 + 17, Theme.alpha(Theme.DIM, 150));

        int swX = cx + cwid - 40;
        if (m.toggleable) Theme.toggle(g, swX, y0 + 9, 28, 12, m.anim);
        int exX = m.toggleable ? swX - 24 : cx + cwid - 30;
        boolean overEx = false;
        if (hasSet) {
            overEx = inView && Theme.in(fmx, fmy, exX, y0 + 7, 18, 16);
            Theme.roundRect(g, exX, y0 + 7, 18, 16, 5, Theme.alpha(Theme.accent(), overEx ? 90 : 40));
            Theme.centered(g, m.open ? "-" : "+", exX + 9, y0 + 11, Theme.TEXT);
        }

        if (hov) {
            if (flc) {
                if (overEx || !m.toggleable) m.open = !m.open;
                else m.enabled = !m.enabled;
            }
            if (frc && hasSet) m.open = !m.open;
        }

        if (m.expand > 0.01f && hasSet) {
            g.enableScissor(cx, Math.max(y0, cy0), cx + cwid, Math.min(y0 + cardH, cy1));
            boolean live = inView && m.open && m.expand > 0.9f;
            int ry = y0 + 32;
            for (Setting s : m.settings) {
                drawSetting(g, s, cx, ry, cwid, live, dt);
                ry += rowH(s);
            }
            g.disableScissor();
        }
    }

    private void drawSetting(DrawContext g, Setting s, int cx, int ry, int cwid, boolean live, float dt) {
        boolean hov = live && Theme.in(fmx, fmy, cx + 6, ry, cwid - 12, 22);
        int tx = cx + 14, tw = cwid - 28;
        if (s.type != Setting.Type.BUTTON) Theme.text(g, s.name, tx, ry + 6, hov ? Theme.TEXT : Theme.DIM);

        switch (s.type) {
            case BOOL -> {
                s.tog = Theme.approach(s.tog, s.b ? 1f : 0f, dt, 16f);
                Theme.toggle(g, cx + cwid - 38, ry + 5, 24, 11, s.tog);
                if (hov && flc) s.b = !s.b;
            }
            case BUTTON -> {
                s.tog = Theme.approach(s.tog, 0f, dt, 6f);
                boolean over = live && Theme.in(fmx, fmy, tx, ry + 2, tw, 18);
                Theme.roundRect(g, tx, ry + 2, tw, 18, 6, Theme.alpha(Theme.accent(), Math.round(40 + (over ? 40 : 0) + s.tog * 120)));
                Theme.centered(g, s.name, tx + tw / 2, ry + 7, Theme.TEXT);
                if (over && flc) { s.tog = 1f; if (s.action != null) s.action.run(); }
            }
            case NUMBER -> {
                String v = fmt(s);
                Theme.text(g, v, cx + cwid - 14 - Theme.width(v), ry + 6, Theme.TEXT);
                int ty = ry + 20;
                boolean overTrack = live && Theme.in(fmx, fmy, tx - 4, ty - 6, tw + 8, 16);
                if (overTrack && flc) { active = s; activePart = 0; }
                if (active == s && fl) {
                    double t = Math.max(0, Math.min(1, (fmx - tx) / (double) tw));
                    double val = s.min + t * (s.max - s.min);
                    s.n = Math.max(s.min, Math.min(s.max, Math.round(val / s.step) * s.step));
                }
                float p = (float) ((s.n - s.min) / (s.max - s.min));
                Theme.roundRect(g, tx, ty, tw, 4, 2, Theme.alpha(0xFFFFFF, 24));
                Theme.roundRect(g, tx, ty, Math.max(3, Math.round(tw * p)), 4, 2, Theme.accent());
                Theme.circle(g, tx + Math.round(tw * p), ty + 2, 4, Theme.TEXT);
            }
            case MODE -> drawDropdown(g, s, ry, cx, cwid, live, dt);
            case COLOR -> drawColor(g, s, ry, cx, cwid, live, dt);
        }
    }

    private void drawDropdown(DrawContext g, Setting s, int ry, int cx, int cwid, boolean live, float dt) {
        s.expand = Theme.approach(s.expand, s.open ? 1f : 0f, dt, 14f);
        int bw = 104, bx = cx + cwid - 14 - bw, by = ry + 3;
        boolean over = live && Theme.in(fmx, fmy, bx, by, bw, 17);
        Theme.roundRect(g, bx, by, bw, 17, 5, Theme.alpha(Theme.BG, 0xF0));
        if (over) Theme.roundRect(g, bx, by, bw, 17, 5, Theme.alpha(Theme.accent(), 40));
        Theme.text(g, s.modeName(), bx + 7, by + 5, Theme.TEXT);
        Theme.text(g, s.open ? "^" : "v", bx + bw - 12, by + 5, Theme.accent());
        if (over && flc) s.open = !s.open;

        if (s.expand > 0.02f) {
            int listH = Math.round(s.expand * (s.modes.length * ITEM_H + 4));
            int ly = ry + 24;
            g.enableScissor(bx, Math.max(ly, cy0), bx + bw, Math.min(ly + listH, cy1));
            Theme.roundRect(g, bx, ly, bw, s.modes.length * ITEM_H + 4, 5, Theme.alpha(Theme.BG, 0xF0));
            for (int j = 0; j < s.modes.length; j++) {
                int iy = ly + 2 + j * ITEM_H;
                boolean io = live && s.open && Theme.in(fmx, fmy, bx + 2, iy, bw - 4, ITEM_H);
                if (io) Theme.roundRect(g, bx + 2, iy, bw - 4, ITEM_H, 4, Theme.alpha(Theme.accent(), 70));
                Theme.text(g, s.modes[j], bx + 8, iy + 5, j == s.mode ? Theme.accent() : (io ? Theme.TEXT : Theme.DIM));
                if (io && flc) { s.mode = j; s.open = false; }
            }
            g.disableScissor();
        }
    }

    private void drawColor(DrawContext g, Setting s, int ry, int cx, int cwid, boolean live, float dt) {
        s.expand = Theme.approach(s.expand, s.open ? 1f : 0f, dt, 14f);
        int sx = cx + cwid - 14 - 28, sy = ry + 4;
        boolean over = live && Theme.in(fmx, fmy, sx, sy, 28, 14);
        Theme.roundRect(g, sx - 1, sy - 1, 30, 16, 5, Theme.alpha(0xFFFFFF, over ? 120 : 60));
        Theme.roundRect(g, sx, sy, 28, 14, 4, s.color());
        if (over && flc) s.open = !s.open;
        if (s.expand < 0.02f) return;

        int tx = cx + 14, tw = cwid - 28;
        int hy = ry + 26, sy2 = ry + 40, by = ry + 52;
        boolean pick = live && s.open;
        if (pick && flc) {
            if (Theme.in(fmx, fmy, tx - 3, hy - 3, tw + 6, 14)) { active = s; activePart = 0; }
            else if (Theme.in(fmx, fmy, tx - 3, sy2 - 3, tw + 6, 11)) { active = s; activePart = 1; }
            else if (Theme.in(fmx, fmy, tx - 3, by - 3, tw + 6, 11)) { active = s; activePart = 2; }
        }
        if (active == s && fl) {
            float t = (float) Math.max(0, Math.min(1, (fmx - tx) / (double) tw));
            if (activePart == 0) s.hue = t; else if (activePart == 1) s.sat = t; else s.bri = t;
            s.applyHsb();
        }

        // полоса оттенков (сегменты по 3px)
        for (int i = 0; i < tw; i += 3) {
            Theme.fill(g, tx + i, hy, Math.min(tx + i + 3, tx + tw), hy + 8, 0xFF000000 | Colors.fromHsb(i / (float) tw, 1f, 1f));
        }
        Theme.circle(g, tx + Math.round(tw * s.hue), hy + 4, 5, Theme.TEXT);
        Theme.circle(g, tx + Math.round(tw * s.hue), hy + 4, 3, 0xFF000000 | Colors.fromHsb(s.hue, 1f, 1f));

        int full = 0xFF000000 | Colors.fromHsb(s.hue, 1f, 1f);
        // насыщенность: от белого к чистому оттенку; яркость: от чёрного к текущему цвету
        for (int i = 0; i < tw; i += 3) {
            float t = i / (float) tw;
            Theme.fill(g, tx + i, sy2, Math.min(tx + i + 3, tx + tw), sy2 + 6, 0xFF000000 | Colors.fromHsb(s.hue, t, s.bri));
            Theme.fill(g, tx + i, by, Math.min(tx + i + 3, tx + tw), by + 6, 0xFF000000 | Colors.fromHsb(s.hue, s.sat, t));
        }
        Theme.circle(g, tx + Math.round(tw * s.sat), sy2 + 3, 4, Theme.TEXT);
        Theme.circle(g, tx + Math.round(tw * s.bri), by + 3, 4, Theme.TEXT);
    }

    // ---------------- перетаскивание HUD ----------------
    private void handleHudDrag(DrawContext g, int mx, int my, boolean overWin) {
        if (dragging != null) {
            if (!fl) dragging = null;
            else {
                int nx = mx - dragX, ny = my - dragY;
                var hs = ModuleManager.hudSettings;
                if (hs != null && hs.snap.b) {
                    int gs = hs.grid.i();
                    nx = Math.round(nx / (float) gs) * gs;
                    ny = Math.round(ny / (float) gs) * gs;
                }
                dragging.x = nx; dragging.y = ny;
                dragging.clamp(width, height);
            }
        } else if (flc && !overWin && !closing) {
            for (int i = ModuleManager.all.size() - 1; i >= 0; i--) {
                Module m = ModuleManager.all.get(i);
                if (m instanceof HudModule h && h.enabled && h.w > 0 && Theme.in(mx, my, h.x, h.y, h.w, h.h)) {
                    dragging = h; dragX = mx - h.x; dragY = my - h.y; break;
                }
            }
        }
        for (Module m : ModuleManager.all) {
            if (!(m instanceof HudModule h) || !h.enabled || h.w <= 0) continue;
            boolean over = h == dragging || (!overWin && dragging == null && Theme.in(mx, my, h.x, h.y, h.w, h.h));
            int c = Theme.alpha(over ? Theme.accent2() : Theme.accent(), Math.round((over ? 230 : 110) * open));
            g.fill(h.x - 1, h.y - 1, h.x + h.w + 1, h.y, c);
            g.fill(h.x - 1, h.y + h.h, h.x + h.w + 1, h.y + h.h + 1, c);
            g.fill(h.x - 1, h.y, h.x, h.y + h.h, c);
            g.fill(h.x + h.w, h.y, h.x + h.w + 1, h.y + h.h, c);
        }
    }
}
