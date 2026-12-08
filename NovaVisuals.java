package dev.nova.visuals;

import dev.nova.visuals.hud.Hud;
import dev.nova.visuals.hud.HudState;
import dev.nova.visuals.module.ModuleManager;
import dev.nova.visuals.ui.ClickGuiScreen;
import dev.nova.visuals.ui.CustomTitleScreen;
import dev.nova.visuals.util.Edge;
import dev.nova.visuals.util.Input;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NovaVisuals implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("nova-visuals");
    private final Edge openKey = new Edge(true);

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        Config.load();

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.of("nova-visuals", "hud"), (ctx, tick) -> Hud.render(ctx));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            HudState.tick(mc);
            boolean e = openKey.fire(Input.key(GLFW.GLFW_KEY_RIGHT_SHIFT));
            if (e && System.currentTimeMillis() - ClickGuiScreen.lastClose > 300
                    && (mc.currentScreen == null || mc.currentScreen instanceof CustomTitleScreen)) {
                mc.setScreen(new ClickGuiScreen(mc.currentScreen));
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.save());
    }
}
