package dev.mentalfocus.client;

import dev.mentalfocus.MentalFocus;
import dev.mentalfocus.client.effects.FocusOverlay;
import dev.mentalfocus.client.hud.FocusBarHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public final class MentalFocusClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Screen effects go first so the (optional) real blur is applied to the world only and every HUD element stays crisp.
		HudElementRegistry.addFirst(MentalFocus.id("focus_overlay"), new FocusOverlay());

		// The bar is a proper status bar on the left stack (between hearts and armor), so vanilla and other
		// mods' bars are shifted instead of overlapped.
		FocusBarHud bar = new FocusBarHud();
		HudElementRegistry.attachElementBefore(VanillaHudElements.ARMOR_BAR, FocusBarHud.ID, bar);
		HudStatusBarHeightRegistry.addLeft(FocusBarHud.ID, player -> bar.statusBarHeight());

		ClientTickEvents.END_CLIENT_TICK.register(ClientFocusState::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientFocusState.reset());
	}
}
