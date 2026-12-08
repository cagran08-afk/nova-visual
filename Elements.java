package dev.nova.visuals.hud;

import dev.nova.visuals.module.Category;
import dev.nova.visuals.module.Setting;
import dev.nova.visuals.ui.Theme;
import dev.nova.visuals.util.Input;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

/** Все HUD-элементы. Каждый перемещается мышью, пока открыт ClickGUI, и имеет свои настройки. */
public final class Elements {
    private Elements() {}

    // ================= строка «Подпись  Значение» =================
    abstract static class Stat extends HudModule {
        final String label;
        Stat(String n, String d, String label, float fx, float fy, int ox, int oy) {
            super(n, d, Category.DISPLAY, fx, fy, ox, oy);
            this.label = label;
        }
        abstract String value(MinecraftClient mc);

        @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
            String v = value(mc);
            int lw = Theme.width(label), vw = Theme.width(v);
            box(g, 16 + lw + 6 + vw, 18);
            Theme.fill(g, x + 5, y + 5, x + 6, y + 13, Theme.accent());
            Theme.text(g, label, x + 10, y + 5, Theme.DIM);
            Theme.text(g, v, x + 10 + lw + 6, y + 5, Theme.TEXT);
        }
    }

    public static HudModule fps() {
        return new Stat("FPS", "Frames per second", "FPS", 0, 0, 0, 0) {
            String value(MinecraftClient mc) { return String.valueOf(mc.getCurrentFps()); }
        };
    }

    public static HudModule cps() {
        return new Stat("CPS", "Clicks per second (LMB | RMB)", "CPS", 0, 0, 0, 22) {
            String value(MinecraftClient mc) { return HudState.cpsL() + " | " + HudState.cpsR(); }
        };
    }

    public static HudModule speed() {
        return new Stat("Speed", "Horizontal speed in blocks/s", "SPD", 0, 0, 0, 44) {
            String value(MinecraftClient mc) { return String.format(Locale.ROOT, "%.2f b/s", HudState.speed); }
        };
    }

    public static HudModule coords() {
        return new Stat("Coordinates", "Your XYZ position", "XYZ", 0, 0, 0, 66) {
            final Setting dec = num("Decimals", 1, 0, 2, 1);
            String value(MinecraftClient mc) {
                String f = "%." + dec.i() + "f";
                return String.format(Locale.ROOT, f + "  " + f + "  " + f,
                        mc.player.getX(), mc.player.getY(), mc.player.getZ());
            }
        };
    }

    // ================= направление (компас) =================
    public static HudModule direction() {
        return new HudModule("Direction", "Compass strip with heading", Category.DISPLAY, 0.5f, 0, 0, 0) {
            final String[] N = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            final Setting degrees = bool("Show degrees", true);

            @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
                box(g, 136, degrees.b ? 30 : 20);
                int cx = x + 68;
                float yaw = ((mc.player.getYaw() % 360f) + 360f) % 360f;
                for (int i = 0; i < 8; i++) {
                    float d = i * 45f - yaw;
                    while (d > 180) d -= 360;
                    while (d < -180) d += 360;
                    float ad = Math.abs(d);
                    if (ad > 80) continue;
                    int px = cx + Math.round(d / 80f * 58f);
                    int base = (i % 2 == 0) ? Theme.TEXT : Theme.DIM;
                    Theme.centered(g, N[i], px, y + 4, Theme.mix(base, Theme.BG2, ad / 80f));
                }
                Theme.fill(g, cx, y + 14, cx + 1, y + 17, Theme.accent());
                if (degrees.b) Theme.centered(g, Math.round(yaw) + "\u00B0", cx, y + 18, Theme.DIM);
            }
        };
    }

    // ================= броня =================
    public static HudModule armor() {
        return new HudModule("Armor", "Equipped armor and durability", Category.PLAYER, 1, 0.7f, 0, 0) {
            final EquipmentSlot[] S = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            final List<ItemStack> last = new ArrayList<>();
            final Setting pct = bool("Show percent", true);

            @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
                List<ItemStack> cur = new ArrayList<>();
                for (EquipmentSlot s : S) {
                    ItemStack st = mc.player.getEquippedStack(s);
                    if (!st.isEmpty()) cur.add(st);
                }
                if (!cur.isEmpty()) { last.clear(); last.addAll(cur); }
                if (!fadeContent(!cur.isEmpty(), ed)) { w = 0; h = 0; return; }
                float p = pushFade();
                if (last.isEmpty()) {
                    box(g, 62, 18);
                    Theme.text(g, "Armor", x + 10, y + 5, Theme.DIM);
                } else {
                    int rh = 19;
                    box(g, 74, 3 + last.size() * rh);
                    for (int i = 0; i < last.size(); i++) {
                        ItemStack st = last.get(i);
                        int ry = y + 3 + i * rh;
                        if (Theme.fade > 0.5f) g.drawItem(st, x + 4, ry);
                        if (st.isDamageable()) {
                            float f = 1f - st.getDamage() / (float) st.getMaxDamage();
                            int col = Theme.mix(0xFFFF4D5E, 0xFF4DFF9A, f);
                            if (pct.b) Theme.text(g, Math.round(f * 100) + "%", x + 26, ry + 1, Theme.TEXT);
                            Theme.roundRect(g, x + 26, ry + 12, 42, 3, 1, Theme.alpha(0xFFFFFF, 25));
                            Theme.roundRect(g, x + 26, ry + 12, Math.max(1, Math.round(42 * f)), 3, 1, col);
                        } else {
                            Theme.text(g, "-", x + 26, ry + 4, Theme.DIM);
                        }
                    }
                }
                popFade(p);
            }
        };
    }

    // ================= эффекты =================
    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n > 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    public static HudModule effects() {
        return new HudModule("Effects", "Active potion effects", Category.PLAYER, 1, 0.25f, 0, 0) {
            final List<String> names = new ArrayList<>(), times = new ArrayList<>();
            final List<Integer> cols = new ArrayList<>();

            @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
                Collection<StatusEffectInstance> c = mc.player.getStatusEffects();
                if (!c.isEmpty()) {
                    names.clear(); times.clear(); cols.clear();
                    for (StatusEffectInstance e : c) {
                        String n = e.getEffectType().value().getName().getString();
                        if (e.getAmplifier() > 0) n += " " + roman(e.getAmplifier() + 1);
                        names.add(n);
                        int s = e.getDuration() / 20;
                        times.add(e.isInfinite() ? "inf" : String.format("%d:%02d", s / 60, s % 60));
                        cols.add(0xFF000000 | e.getEffectType().value().getColor());
                    }
                }
                if (!fadeContent(!c.isEmpty(), ed)) { w = 0; h = 0; return; }
                float p = pushFade();
                List<String> nn = names, tt = times; List<Integer> cc = cols;
                if (nn.isEmpty()) {
                    nn = List.of("Speed II"); tt = List.of("0:45"); cc = List.of(Theme.accent2());
                }
                int nw = 0, tw = 0;
                for (String s : nn) nw = Math.max(nw, Theme.width(s));
                for (String s : tt) tw = Math.max(tw, Theme.width(s));
                box(g, 18 + nw + 10 + tw, 6 + nn.size() * 12);
                for (int i = 0; i < nn.size(); i++) {
                    int ry = y + 4 + i * 12;
                    Theme.roundRect(g, x + 6, ry + 2, 4, 4, 2, cc.get(i));
                    Theme.text(g, nn.get(i), x + 14, ry, Theme.TEXT);
                    Theme.text(g, tt.get(i), x + w - 6 - Theme.width(tt.get(i)), ry, Theme.DIM);
                }
                popFade(p);
            }
        };
    }

    // ================= предмет в руке =================
    public static HudModule itemInfo() {
        return new HudModule("Item Info", "Held item name, count and durability", Category.PLAYER, 1, 1, 0, -2) {
            ItemStack lastStack = ItemStack.EMPTY;
            String lastName = "", lastSub = "";

            @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
                ItemStack st = mc.player.getMainHandStack();
                if (!st.isEmpty()) {
                    lastStack = st;
                    lastName = st.getName().getString();
                    lastSub = st.isDamageable() ? (st.getMaxDamage() - st.getDamage()) + "/" + st.getMaxDamage() : "x" + st.getCount();
                }
                if (!fadeContent(!st.isEmpty(), ed)) { w = 0; h = 0; return; }
                float p = pushFade();
                if (lastStack.isEmpty()) {
                    box(g, 80, 24);
                    Theme.text(g, "Item Info", x + 10, y + 8, Theme.DIM);
                } else {
                    box(g, 30 + Math.max(Theme.width(lastName), Theme.width(lastSub)) + 8, 24);
                    if (Theme.fade > 0.5f) g.drawItem(lastStack, x + 5, y + 4);
                    Theme.text(g, lastName, x + 26, y + 3, Theme.TEXT);
                    Theme.text(g, lastSub, x + 26, y + 13, Theme.DIM);
                }
                popFade(p);
            }
        };
    }

    // ================= клавиши =================
    public static HudModule keystrokes() {
        return new HudModule("Keystrokes", "WASD, jump and mouse buttons", Category.COMBAT, 0, 1, 0, 0) {
            final float[] a = new float[7];
            final Setting mouse = bool("Show mouse buttons", true);

            void key(DrawContext g, int i, int kx, int ky, int kw, int kh, String t, String t2, boolean on) {
                a[i] = Theme.approach(a[i], on ? 1f : 0f, Theme.dt, 18f);
                if (bg.b) Theme.roundRect(g, kx, ky, kw, kh, 4, Theme.alpha(Theme.BG, Math.round(Theme.opacity() * 255)));
                Theme.roundRect(g, kx, ky, kw, kh, 4, Theme.alpha(Theme.accent(), Math.round(a[i] * 170)));
                int col = Theme.mix(Theme.DIM, Theme.TEXT, a[i]);
                if (t2 == null) {
                    Theme.centered(g, t, kx + kw / 2, ky + (kh - 8) / 2, col);
                } else {
                    Theme.centered(g, t, kx + kw / 2, ky + 3, col);
                    Theme.centered(g, t2, kx + kw / 2, ky + 12, Theme.mix(Theme.DIM, Theme.TEXT, 0.4f + a[i] * 0.6f));
                }
            }

            @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
                w = 64; h = mouse.b ? 82 : 58;
                var o = mc.options;
                key(g, 0, x + 22, y, 20, 20, "W", null, o.forwardKey.isPressed());
                key(g, 1, x, y + 22, 20, 20, "A", null, o.leftKey.isPressed());
                key(g, 2, x + 22, y + 22, 20, 20, "S", null, o.backKey.isPressed());
                key(g, 3, x + 44, y + 22, 20, 20, "D", null, o.rightKey.isPressed());
                key(g, 4, x, y + 44, 64, 14, "____", null, o.jumpKey.isPressed());
                if (mouse.b) {
                    key(g, 5, x, y + 60, 31, 22, "LMB", String.valueOf(HudState.cpsL()), Input.mouse(0));
                    key(g, 6, x + 33, y + 60, 31, 22, "RMB", String.valueOf(HudState.cpsR()), Input.mouse(1));
                }
            }
        };
    }

    // ================= Target HUD =================
    public static HudModule targetHud() {
        return new HudModule("Target HUD", "Health of the entity you look at", Category.COMBAT, 0.5f, 0.6f, 0, 0) {
            LivingEntity last;
            long seen;
            float hp = 1f;
            String name = "Target"; float cur = 14, max = 20; double dist = 3.2;
            final Setting hold = num("Hold time (s)", 2.5, 0.5, 6.0, 0.5);

            @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
                long now = System.currentTimeMillis();
                if (mc.targetedEntity instanceof LivingEntity le && le != mc.player) { last = le; seen = now; }
                if (last != null && (last.isRemoved() || !last.isAlive() || now - seen > hold.n * 1000)) last = null;
                if (last != null) {
                    name = last.getName().getString();
                    cur = last.getHealth(); max = Math.max(1f, last.getMaxHealth());
                    dist = mc.player.distanceTo(last);
                }
                if (!fadeContent(last != null, ed)) { w = 0; h = 0; return; }
                float p = pushFade();

                box(g, 132, 36);
                hp = Theme.approach(hp, Math.max(0f, Math.min(1f, cur / max)), Theme.dt, 9f);
                String nm = name.length() > 16 ? name.substring(0, 15) + "." : name;
                Theme.text(g, nm, x + 8, y + 5, Theme.TEXT);
                String d = String.format(Locale.ROOT, "%.1fm", dist);
                Theme.text(g, d, x + w - 8 - Theme.width(d), y + 5, Theme.DIM);
                Theme.roundRect(g, x + 8, y + 18, w - 16, 6, 3, Theme.alpha(0xFFFFFF, 22));
                int fill = Math.max(2, Math.round((w - 16) * hp));
                Theme.roundRect(g, x + 8, y + 18, fill, 6, 3, Theme.mix(0xFFFF4D5E, Theme.accent(), hp));
                Theme.text(g, String.format(Locale.ROOT, "%.1f / %.0f", cur, max), x + 8, y + 26, Theme.DIM);
                popFade(p);
            }
        };
    }

    // ================= сервер =================
    public static HudModule serverInfo() {
        return new HudModule("Server Info", "Address, ping and player count", Category.DISPLAY, 0, 0, 0, 88) {
            @Override public void draw(DrawContext g, MinecraftClient mc, boolean ed) {
                ServerInfo si = mc.getCurrentServerEntry();
                String addr = si != null ? si.address : (mc.isInSingleplayer() ? "Singleplayer" : "Unknown");
                int ping = 0, players = 1;
                if (mc.getNetworkHandler() != null) {
                    PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                    if (e != null) ping = e.getLatency();
                    players = mc.getNetworkHandler().getPlayerList().size();
                }
                String l2 = ping + " ms  \u00B7  " + players + " online";
                box(g, 18 + Math.max(Theme.width(addr), Theme.width(l2)), 28);
                Theme.fill(g, x + 5, y + 5, x + 6, y + h - 5, Theme.accent());
                Theme.text(g, addr, x + 10, y + 4, Theme.accent2());
                Theme.text(g, l2, x + 10, y + 15, Theme.DIM);
            }
        };
    }
}
