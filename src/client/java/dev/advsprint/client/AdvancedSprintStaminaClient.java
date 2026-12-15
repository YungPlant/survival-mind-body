package dev.advsprint.client;

import dev.advsprint.client.hud.StaminaBarHud;
import dev.advsprint.network.StaminaSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

/** Client entrypoint: key mapping, server sync receiver and HUD. */
public final class AdvancedSprintStaminaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		SprintKeyHandler.register();

		ClientPlayNetworking.registerGlobalReceiver(StaminaSyncPayload.TYPE, (payload, context) -> ClientStaminaState.accept(payload));
		ClientTickEvents.END_CLIENT_TICK.register(SprintKeyHandler::tick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			ClientStaminaState.reset();
			SprintKeyHandler.reset();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientStaminaState.reset();
			SprintKeyHandler.reset();
		});

		// Left status-bar stack, right above the hearts. Fabric stacks every other bar placed above the hearts
		// (e.g. the Mental Focus concentration bar, attached before the armor bar) on top of this one, so the stamina
		// bar always ends up directly below the concentration bar without either mod knowing about the other.
		StaminaBarHud hud = new StaminaBarHud();
		HudElementRegistry.attachElementAfter(VanillaHudElements.HEALTH_BAR, StaminaBarHud.ID, hud);
		HudStatusBarHeightRegistry.addLeft(StaminaBarHud.ID, player -> hud.statusBarHeight());
	}
}
