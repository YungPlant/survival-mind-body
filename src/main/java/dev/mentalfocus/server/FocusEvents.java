package dev.mentalfocus.server;

import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import dev.mentalfocus.focus.FocusAttachments;
import dev.mentalfocus.focus.FocusManager;
import dev.mentalfocus.focus.FocusMath;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;

/** Event-driven parts of the system: damage, sleep, join/leave and respawn. */
public final class FocusEvents {
	private FocusEvents() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (!(entity instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) return;
			if (damageTaken <= 0f) return;
			MentalFocusConfig.Drain d = ConfigManager.get().drain;
			ActivityState state = FocusTicker.state(player);
			long now = player.level().getServer().getTickCount();
			boolean stressed = now - state.lastDamageTick < (long) d.damageStressSeconds * 20L;
			state.lastDamageTick = now;
			state.calmSeconds = 0;
			FocusManager.add(player, -FocusMath.damageLoss(damageTaken, stressed, d));
		});

		EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
			if (!(entity instanceof ServerPlayer player)) return;
			MentalFocusConfig.Recovery r = ConfigManager.get().recovery;
			// The sleep timer still holds its pre-wake value here: >= 100 means the player fell fully asleep.
			// Requiring daylight means the night was actually skipped (not just a quick nap in bed).
			if (player.getSleepTimer() < 100 || !player.level().isBrightOutside()) return;
			long gameTime = player.level().getGameTime();
			long last = player.getAttachedOrCreate(FocusAttachments.LAST_FULL_SLEEP);
			if (gameTime - last < r.fullSleepCooldownTicks) return;
			player.setAttached(FocusAttachments.LAST_FULL_SLEEP, gameTime);
			FocusManager.add(player, r.fullSleep * r.globalMultiplier);
		});

		ServerPlayerEvents.JOIN.register(player -> {
			FocusManager.ensure(player);
			FocusTicker.forget(player);
		});
		ServerPlayerEvents.LEAVE.register(player -> {
			FocusTicker.forget(player);
			FocusPenalties.clear(player);
		});

		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
			float previous = FocusManager.get(oldPlayer);
			if (alive) {
				// Returning from the End: keep the exact value.
				FocusManager.set(newPlayer, previous);
			} else {
				// Death clears the mind a bit, but never below the configured floor.
				FocusManager.set(newPlayer, Math.max(previous, ConfigManager.get().recovery.respawnFocus));
			}
			FocusTicker.forget(oldPlayer);
		});
	}
}
