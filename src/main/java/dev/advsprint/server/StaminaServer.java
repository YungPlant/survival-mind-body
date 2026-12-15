package dev.advsprint.server;

import dev.advsprint.AdvancedSprintStamina;
import dev.advsprint.config.ConfigManager;
import dev.advsprint.config.StaminaConfig;
import dev.advsprint.network.SprintIntentPayload;
import dev.advsprint.network.StaminaSyncPayload;
import dev.advsprint.stamina.MovementState;
import dev.advsprint.stamina.StaminaAttachments;
import dev.advsprint.stamina.StaminaSimulation;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Authoritative stamina logic. Runs on the logical server (dedicated server or the integrated server of a
 * singleplayer world). The client only reports whether the sprint key is held; the server checks that the player is
 * really running and moving, consumes and recovers stamina, applies the speed through a single transient attribute
 * modifier and sends the result back. A modified client therefore cannot sprint for free or faster.
 */
public final class StaminaServer {
	/** Identifier of the only attribute modifier this mod adds (movement speed). */
	public static final Identifier SPEED_MODIFIER_ID = AdvancedSprintStamina.id("movement_speed");

	/** Horizontal distance per tick (squared) above which a player counts as moving. */
	private static final double MOVING_THRESHOLD_SQR = 0.02 * 0.02;
	/** Minimum change in stamina before a regular sync packet is sent. */
	private static final float SYNC_EPSILON = 0.25F;
	/** Minimum ticks between two regular sync packets (state changes are sent immediately). */
	private static final int SYNC_INTERVAL_TICKS = 4;

	private static final Map<UUID, PlayerData> PLAYERS = new HashMap<>();

	private StaminaServer() {
	}

	/** Per-player transient server state. */
	static final class PlayerData {
		final StaminaSimulation simulation;
		boolean keyHeld;
		Vec3 lastPosition;
		double appliedModifier;
		float lastSentStamina = Float.NaN;
		float lastSentMax = Float.NaN;
		byte lastSentFlags = -1;
		int ticksSinceSync;

		PlayerData(float stamina) {
			this.simulation = new StaminaSimulation(stamina);
		}
	}

	public static void init() {
		ServerPlayNetworking.registerGlobalReceiver(SprintIntentPayload.TYPE, (payload, context) -> {
			PlayerData data = data(context.player());
			data.keyHeld = payload.held();
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			PLAYERS.remove(player.getUUID());
			data(player);
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayer player = handler.getPlayer();
			PlayerData data = PLAYERS.remove(player.getUUID());

			if (data != null) {
				player.setAttached(StaminaAttachments.STAMINA, data.simulation.stamina());
			}

			removeModifier(player);
		});

		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			// New entity: no modifier yet, stamina comes from the attachment (reset to full after a death).
			PlayerData data = PLAYERS.remove(newPlayer.getUUID());
			PlayerData fresh = data(newPlayer);
			fresh.keyHeld = data != null && data.keyHeld;
		});

		ServerTickEvents.END_SERVER_TICK.register(StaminaServer::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PLAYERS.clear());
	}

	private static PlayerData data(ServerPlayer player) {
		return PLAYERS.computeIfAbsent(player.getUUID(), uuid -> {
			float max = (float) ConfigManager.get().stamina.maxStamina;
			float stored = player.getAttachedOrCreate(StaminaAttachments.STAMINA);
			PlayerData data = new PlayerData(Math.min(stored, max));
			data.lastPosition = player.position();
			return data;
		});
	}

	private static void tick(MinecraftServer server) {
		StaminaConfig config = ConfigManager.get();
		StaminaSimulation.Params params = StaminaSimulation.Params.from(config);

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			tickPlayer(player, data(player), config, params);
		}
	}

	private static void tickPlayer(ServerPlayer player, PlayerData data, StaminaConfig config, StaminaSimulation.Params params) {
		Vec3 position = player.position();
		Vec3 last = data.lastPosition != null ? data.lastPosition : position;
		double dx = position.x - last.x;
		double dz = position.z - last.z;
		boolean moving = dx * dx + dz * dz > MOVING_THRESHOLD_SQR;
		data.lastPosition = position;

		boolean exempt = player.isSpectator() || (player.isCreative() && !config.stamina.creativeConsumesStamina);
		boolean environmentAllowed = config.movement.allowSprintInWaterOrFlying
				|| (!player.isInWater() && !player.isFallFlying() && !player.isPassenger() && !player.getAbilities().flying);
		boolean wantsSprint = data.keyHeld
				&& !player.isSpectator()
				&& player.isSprinting()
				&& moving
				&& player.getLastClientInput().forward()
				&& environmentAllowed;

		StaminaSimulation sim = data.simulation;
		float before = sim.stamina();
		sim.tick(params, wantsSprint, moving, !exempt);

		if (sim.stamina() != before) {
			player.setAttached(StaminaAttachments.STAMINA, sim.stamina());
		}

		MovementState state = sim.sprinting() ? MovementState.SPRINT : player.isSprinting() ? MovementState.RUN : MovementState.WALK;
		double penalty = sim.penalized() ? config.penalties.exhaustedSpeedReduction : 0.0;
		applyModifier(player, data, state.speedMultiplier(config.movement, penalty) - 1.0);

		sync(player, data, params.max(), exempt);
	}

	private static void applyModifier(ServerPlayer player, PlayerData data, double amount) {
		if (Math.abs(amount) < 1.0E-6) {
			amount = 0.0;
		}

		if (amount == data.appliedModifier) {
			return;
		}

		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);

		if (speed == null) {
			return;
		}

		if (amount == 0.0) {
			speed.removeModifier(SPEED_MODIFIER_ID);
		} else {
			speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_MODIFIER_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}

		data.appliedModifier = amount;
	}

	private static void removeModifier(ServerPlayer player) {
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);

		if (speed != null) {
			speed.removeModifier(SPEED_MODIFIER_ID);
		}
	}

	private static void sync(ServerPlayer player, PlayerData data, float max, boolean exempt) {
		data.ticksSinceSync++;

		if (!ServerPlayNetworking.canSend(player, StaminaSyncPayload.TYPE)) {
			return;
		}

		StaminaSimulation sim = data.simulation;
		byte flags = 0;
		if (sim.sprinting()) flags |= StaminaSyncPayload.FLAG_SPRINTING;
		if (sim.locked()) flags |= StaminaSyncPayload.FLAG_LOCKED;
		if (sim.penalized()) flags |= StaminaSyncPayload.FLAG_PENALIZED;
		if (exempt) flags |= StaminaSyncPayload.FLAG_EXEMPT;

		float stamina = sim.stamina();
		boolean stateChanged = flags != data.lastSentFlags || max != data.lastSentMax;
		boolean reachedBound = stamina != data.lastSentStamina && (stamina == 0 || stamina == max);
		boolean valueChanged = Float.isNaN(data.lastSentStamina) || Math.abs(stamina - data.lastSentStamina) >= SYNC_EPSILON;

		if (stateChanged || reachedBound || (valueChanged && data.ticksSinceSync >= SYNC_INTERVAL_TICKS)) {
			ServerPlayNetworking.send(player, new StaminaSyncPayload(stamina, max, flags));
			data.lastSentStamina = stamina;
			data.lastSentMax = max;
			data.lastSentFlags = flags;
			data.ticksSinceSync = 0;
		}
	}
}
