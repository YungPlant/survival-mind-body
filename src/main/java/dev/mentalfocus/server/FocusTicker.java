package dev.mentalfocus.server;

import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import dev.mentalfocus.focus.FocusManager;
import dev.mentalfocus.focus.FocusMath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Evaluates every player once per second (20 ticks), staggered by entity id so the work is spread over ticks
 * instead of spiking on one. All per-player transient state lives in a map that is cleaned on disconnect and
 * server stop, so nothing leaks.
 */
public final class FocusTicker {
	private static final int INTERVAL = 20;
	private static final Map<UUID, ActivityState> STATES = new HashMap<>();

	private FocusTicker() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(FocusTicker::onServerTick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STATES.clear());
	}

	static ActivityState state(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new ActivityState());
	}

	static void forget(ServerPlayer player) {
		STATES.remove(player.getUUID());
	}

	private static void onServerTick(MinecraftServer server) {
		int tick = server.getTickCount();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (Math.floorMod(tick + player.getId(), INTERVAL) == 0) {
				update(player, tick);
			}
		}
	}

	private static void update(ServerPlayer player, long tick) {
		ActivityState s = state(player);
		if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
			s.lastX = Double.NaN;
			s.calmSeconds = 0;
			FocusPenalties.update(player, s, FocusManager.get(player));
			return;
		}
		MentalFocusConfig cfg = ConfigManager.get();
		MentalFocusConfig.Drain d = cfg.drain;
		MentalFocusConfig.Recovery r = cfg.recovery;
		ServerLevel level = player.level();

		// Movement since the last evaluation (horizontal blocks per second).
		double speed = 0.0;
		if (!Double.isNaN(s.lastX)) {
			double dx = player.getX() - s.lastX, dz = player.getZ() - s.lastZ;
			speed = Math.sqrt(dx * dx + dz * dz);
			if (speed > 40) speed = 0; // teleport / dimension change
		}
		s.lastX = player.getX();
		s.lastZ = player.getZ();

		// Danger: hostiles that are actively targeting the player nearby.
		AABB box = player.getBoundingBox().inflate(d.dangerRadius);
		List<Mob> hostiles = level.getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && m.isAlive());
		int targeting = 0;
		for (Mob mob : hostiles) {
			if (mob.getTarget() == player) targeting++;
		}

		double drain = 0.0;
		double recovery = 0.0;

		boolean sleeping = player.isSleeping();
		if (sleeping) {
			recovery += r.inBedPerMinute / FocusMath.SECONDS_PER_MINUTE * r.globalMultiplier;
			s.exploringSeconds = 0;
		} else {
			long ticksAwake = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
			drain += FocusMath.sleepDeprivationPerSecond(ticksAwake, d);
		}

		drain += FocusMath.dangerPerSecond(targeting, d);
		drain += effectDrainPerSecond(player, d);

		boolean recentlyHurt = tick - s.lastDamageTick < (long) d.damageStressSeconds * 20L;
		boolean moving = speed >= 0.25 || player.isSprinting() || player.isSwimming() || player.isFallFlying();
		Entity vehicle = player.getVehicle();
		boolean seated = vehicle != null;

		// Exploration fatigue: continuous travel without resting.
		if (!sleeping && speed >= d.explorationMinSpeed) {
			s.exploringSeconds++;
		} else if (!moving) {
			s.exploringSeconds = Math.max(0, s.exploringSeconds - 3);
		}
		drain += FocusMath.explorationPerSecond(s.exploringSeconds, d);

		// Resting: calm, no danger, barely moving (seated passengers count as resting if the vehicle is slow).
		boolean calm = !recentlyHurt && targeting == 0 && (!moving || (seated && speed < 1.0));
		s.calmSeconds = calm ? s.calmSeconds + 1 : 0;
		if (!sleeping && calm && s.calmSeconds >= r.restDelaySeconds) {
			BlockPos pos = player.blockPosition();
			boolean noHostilesAround = hostiles.isEmpty();
			boolean sheltered = !level.canSeeSky(pos.above());
			boolean lit = level.getBrightness(LightLayer.BLOCK, pos) >= r.safeZoneMinLight
					|| level.getMaxLocalRawBrightness(pos) >= Math.max(r.safeZoneMinLight, 12);
			boolean safeZone = noHostilesAround && sheltered && lit;
			if (--s.campfireCheckCountdown <= 0) {
				s.nearCampfire = isNearLitCampfire(level, pos);
				s.campfireCheckCountdown = 5;
			}
			recovery += FocusMath.restPerSecond(safeZone, s.nearCampfire, seated, r);
		} else if (!calm) {
			s.campfireCheckCountdown = 0;
		}

		// Eating restores a little focus (comfort food).
		int food = player.getFoodData().getFoodLevel();
		if (s.lastFoodLevel >= 0 && food > s.lastFoodLevel) {
			recovery += (food - s.lastFoodLevel) * r.foodPerNutrition * r.globalMultiplier;
		}
		s.lastFoodLevel = food;

		s.pending += recovery - drain * d.globalMultiplier;
		if (Math.abs(s.pending) >= 0.02 || (s.pending > 0 && FocusManager.get(player) >= FocusMath.MAX)) {
			FocusManager.add(player, s.pending);
			s.pending = 0.0;
		}
		FocusPenalties.update(player, s, FocusManager.get(player));
	}

	private static double effectDrainPerSecond(ServerPlayer player, MentalFocusConfig.Drain d) {
		if (d.effectsPerMinute.isEmpty()) return 0.0;
		double perMinute = 0.0;
		for (MobEffectInstance instance : player.getActiveEffects()) {
			Holder<MobEffect> effect = instance.getEffect();
			String key = effect.unwrapKey().map(k -> k.identifier().toString()).orElse(null);
			if (key == null) continue;
			Double rate = d.effectsPerMinute.get(key);
			if (rate != null && rate > 0) perMinute += rate * (instance.getAmplifier() + 1);
		}
		return Math.min(perMinute, d.effectsMaxPerMinute) / FocusMath.SECONDS_PER_MINUTE;
	}

	private static boolean isNearLitCampfire(ServerLevel level, BlockPos center) {
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 2, 4))) {
			if (CampfireBlock.isLitCampfire(level.getBlockState(p))) return true;
		}
		return false;
	}
}
