package dev.mentalfocus.client.mixin;

import dev.mentalfocus.client.effects.FocusEffects;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.state.OptionsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds the blur radius used by vanilla's blur post effect while in-game (no screen open), so the HUD blur
 * pass requested by the overlay uses a small, focus-dependent radius instead of the menu setting.
 * Never touches the player's saved option.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void mentalfocus$blurRadius(OptionsRenderState state, CallbackInfo ci) {
		int radius = FocusEffects.blurRadius();
		if (radius > 0) state.menuBackgroundBlurriness = radius;
	}
}
