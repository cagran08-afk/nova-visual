package dev.nova.visuals.hud;

import dev.nova.visuals.util.Edge;
import dev.nova.visuals.util.Input;
import java.util.ArrayDeque;
import net.minecraft.client.MinecraftClient;

public final class HudState {
    private HudState() {}

    public static double speed;
    private static double lx, lz;
    private static boolean has;

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) { has = false; return; }
        double x = mc.player.getX(), z = mc.player.getZ();
        if (has) speed += (Math.hypot(x - lx, z - lz) * 20.0 - speed) * 0.35;
        has = true; lx = x; lz = z;
    }

    private static final ArrayDeque<Long> L = new ArrayDeque<>(), R = new ArrayDeque<>();
    private static final Edge le = new Edge(false), re = new Edge(false);

    /** Вызывается каждый кадр: ловит клики по фронту, поэтому быстрые клики не теряются. */
    public static void pollClicks(MinecraftClient mc) {
        boolean l = le.fire(Input.mouse(0)), r = re.fire(Input.mouse(1));
        if (mc.currentScreen != null) return;
        long now = System.currentTimeMillis();
        if (l && L.size() < 64) L.addLast(now);
        if (r && R.size() < 64) R.addLast(now);
    }

    public static int cpsL() { return count(L); }
    public static int cpsR() { return count(R); }

    private static int count(ArrayDeque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
        return q.size();
    }
}
