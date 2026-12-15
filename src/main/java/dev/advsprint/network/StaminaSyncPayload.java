package dev.advsprint.network;

import dev.advsprint.AdvancedSprintStamina;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: authoritative stamina state of the receiving player. */
public record StaminaSyncPayload(float stamina, float maxStamina, byte flags) implements CustomPacketPayload {
	public static final byte FLAG_SPRINTING = 1;
	public static final byte FLAG_LOCKED = 2;
	public static final byte FLAG_PENALIZED = 4;
	public static final byte FLAG_EXEMPT = 8;

	public static final Type<StaminaSyncPayload> TYPE = new Type<>(AdvancedSprintStamina.id("stamina_sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, StaminaSyncPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, StaminaSyncPayload::stamina,
			ByteBufCodecs.FLOAT, StaminaSyncPayload::maxStamina,
			ByteBufCodecs.BYTE, StaminaSyncPayload::flags,
			StaminaSyncPayload::new);

	public boolean has(byte flag) {
		return (flags & flag) != 0;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
