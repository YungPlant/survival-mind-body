package dev.mentalfocus.client.mixin;

import dev.mentalfocus.client.effects.FocusEffects;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FOV "breathing" / tunnel vision at low focus. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void mentalfocus$breathe(float partialTicks, CallbackInfoReturnable<Float> cir) {
		float multiplier = FocusEffects.fovMultiplier(partialTicks);
		if (multiplier != 1f) cir.setReturnValue(cir.getReturnValueF() * multiplier);
	}
}
