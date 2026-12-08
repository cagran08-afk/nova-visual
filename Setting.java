package dev.nova.visuals.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.nova.visuals.util.Colors;

public class Setting {
    public enum Type { BOOL, NUMBER, MODE, COLOR, BUTTON }

    public final String name;
    public final Type type;
    public boolean b;
    public double n, min, max, step = 1;
    public int mode;
    public String[] modes = new String[0];
    public int rgb;                 // COLOR: 0xRRGGBB
    public float hue, sat, bri;     // COLOR: HSB для пикера
    public Runnable action;         // BUTTON

    // состояние GUI (анимации)
    public boolean open;
    public float expand, tog;

    public Setting(String name, Type type) { this.name = name; this.type = type; }

    public int i() { return (int) Math.round(n); }
    public String modeName() { return modes[mode]; }
    public int color() { return 0xFF000000 | rgb; }

    public void setRgb(int c) {
        rgb = c & 0xFFFFFF;
        float[] f = Colors.toHsb(rgb);
        hue = f[0]; sat = f[1]; bri = f[2];
    }
    public void applyHsb() { rgb = Colors.fromHsb(hue, sat, bri); }

    public JsonElement toJson() {
        return switch (type) {
            case BOOL -> new JsonPrimitive(b);
            case NUMBER -> new JsonPrimitive(n);
            case MODE -> new JsonPrimitive(mode);
            case COLOR -> new JsonPrimitive(rgb);
            case BUTTON -> null;
        };
    }

    public void fromJson(JsonElement e) {
        try {
            switch (type) {
                case BOOL -> b = e.getAsBoolean();
                case NUMBER -> n = Math.max(min, Math.min(max, e.getAsDouble()));
                case MODE -> mode = Math.max(0, Math.min(modes.length - 1, e.getAsInt()));
                case COLOR -> setRgb(e.getAsInt());
                case BUTTON -> { }
            }
        } catch (Exception ignored) {}
    }
}
