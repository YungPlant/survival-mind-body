package dev.advsprint.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Registers the payload types on both sides. */
public final class ModNetworking {
	private ModNetworking() {
	}

	public static void registerPayloads() {
		PayloadTypeRegistry.serverboundPlay().register(SprintIntentPayload.TYPE, SprintIntentPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StaminaSyncPayload.TYPE, StaminaSyncPayload.CODEC);
	}
}
