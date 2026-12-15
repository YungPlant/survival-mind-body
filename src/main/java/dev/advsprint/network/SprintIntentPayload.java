package dev.advsprint.network;

import dev.advsprint.AdvancedSprintStamina;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the stamina sprint key was pressed or released. Only the intent is sent; the server decides
 * whether the sprint is allowed and computes stamina on its own.
 */
public record SprintIntentPayload(boolean held) implements CustomPacketPayload {
	public static final Type<SprintIntentPayload> TYPE = new Type<>(AdvancedSprintStamina.id("sprint_intent"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SprintIntentPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, SprintIntentPayload::held,
			SprintIntentPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
