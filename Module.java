package dev.nova.visuals.module;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String name, desc;
    public final Category cat;
    public boolean enabled = true, toggleable = true;
    public final List<Setting> settings = new ArrayList<>();

    // состояние GUI
    public boolean open;
    public float expand, anim = 1f;

    public Module(String name, String desc, Category cat) {
        this.name = name; this.desc = desc; this.cat = cat;
    }

    public Module off() { enabled = false; anim = 0f; return this; }

    protected Setting bool(String n, boolean d) {
        Setting s = new Setting(n, Setting.Type.BOOL); s.b = d; s.tog = d ? 1f : 0f; settings.add(s); return s;
    }
    protected Setting num(String n, double d, double min, double max, double step) {
        Setting s = new Setting(n, Setting.Type.NUMBER);
        s.n = d; s.min = min; s.max = max; s.step = step; settings.add(s); return s;
    }
    protected Setting mode(String n, int d, String... modes) {
        Setting s = new Setting(n, Setting.Type.MODE); s.mode = d; s.modes = modes; settings.add(s); return s;
    }
    protected Setting color(String n, int rgb) {
        Setting s = new Setting(n, Setting.Type.COLOR); s.setRgb(rgb); settings.add(s); return s;
    }
    protected Setting button(String n, Runnable r) {
        Setting s = new Setting(n, Setting.Type.BUTTON); s.action = r; settings.add(s); return s;
    }
}
