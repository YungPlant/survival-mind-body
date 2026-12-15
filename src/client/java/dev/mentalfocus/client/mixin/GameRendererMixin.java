package dev.mentalfocus.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.mentalfocus.client.effects.FocusEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Subtle disorienting camera sway, applied right after vanilla's hurt tilt so it composes with it. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "bobHurt", at = @At("TAIL"))
	private void mentalfocus$sway(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo ci) {
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float[] sway = FocusEffects.sway(partial);
		if (sway == null) return;
		poseStack.rotateDegrees(Axis.ZP, sway[0]);
		poseStack.rotateDegrees(Axis.XP, sway[1]);
		poseStack.rotateDegrees(Axis.YP, sway[2]);
	}
}
