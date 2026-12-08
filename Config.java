package dev.nova.visuals;

import com.google.gson.*;
import dev.nova.visuals.hud.HudModule;
import dev.nova.visuals.module.Module;
import dev.nova.visuals.module.ModuleManager;
import dev.nova.visuals.module.Setting;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    private Config() {}
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nova-visuals.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (Module m : ModuleManager.all) {
                if (!root.has(m.name)) continue;
                JsonObject o = root.getAsJsonObject(m.name);
                if (o.has("enabled") && m.toggleable) { m.enabled = o.get("enabled").getAsBoolean(); m.anim = m.enabled ? 1f : 0f; }
                if (m instanceof HudModule h && o.has("x") && o.has("y")) {
                    h.x = o.get("x").getAsInt(); h.y = o.get("y").getAsInt(); h.placed = true;
                }
                if (o.has("settings")) {
                    JsonObject so = o.getAsJsonObject("settings");
                    for (Setting s : m.settings) if (so.has(s.name)) s.fromJson(so.get(s.name));
                }
                for (Setting s : m.settings) s.tog = s.b ? 1f : 0f;
            }
        } catch (Exception e) {
            NovaVisuals.LOG.warn("Failed to load config", e);
        }
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            for (Module m : ModuleManager.all) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.enabled);
                if (m instanceof HudModule h && h.placed) { o.addProperty("x", h.x); o.addProperty("y", h.y); }
                JsonObject so = new JsonObject();
                for (Setting s : m.settings) { JsonElement j = s.toJson(); if (j != null) so.add(s.name, j); }
                o.add("settings", so);
                root.add(m.name, o);
            }
            Files.writeString(FILE, GSON.toJson(root));
        } catch (Exception e) {
            NovaVisuals.LOG.warn("Failed to save config", e);
        }
    }
}
