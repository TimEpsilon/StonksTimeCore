package com.github.timepsilon.mixin;

import com.github.timepsilon.config.STCConfigClient;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the bankrupt black and white effect toggle to Options > Accessibility Settings.
 * The video settings screen is not used because Sodium replaces it.
 */
@Mixin(AccessibilityOptionsScreen.class)
public abstract class AccessibilityOptionsScreenMixin extends OptionsSubScreen {

    private AccessibilityOptionsScreenMixin(Screen lastScreen, Options options, Component title) {
        super(lastScreen, options, title);
    }

    @Inject(method = "addOptions", at = @At("TAIL"))
    private void stonkstimecore$addBankruptShaderOption(CallbackInfo ci) {
        if (this.list == null) return;

        this.list.addBig(OptionInstance.createBoolean(
                "options.stonkstimecore.bankrupt_shader",
                OptionInstance.cachedConstantTooltip(Component.translatable("options.stonkstimecore.bankrupt_shader.tooltip")),
                STCConfigClient.CONFIG.APPLY_SHADER.getAsBoolean(),
                value -> {
                    STCConfigClient.CONFIG.APPLY_SHADER.set(value);
                    STCConfigClient.CONFIG.APPLY_SHADER.save();
                }));
    }
}
