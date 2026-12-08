package dev.nova.visuals.mixin;

import dev.nova.visuals.module.ModuleManager;
import dev.nova.visuals.ui.CustomTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    /** Подменяет ванильный TitleScreen на наш. */
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen nova$replaceTitle(Screen screen) {
        if (screen != null && screen.getClass() == TitleScreen.class
                && ModuleManager.mainMenu != null && ModuleManager.mainMenu.enabled) {
            return new CustomTitleScreen();
        }
        return screen;
    }
}
