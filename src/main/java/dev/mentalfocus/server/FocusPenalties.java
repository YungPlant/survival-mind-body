package dev.mentalfocus.server;

import dev.mentalfocus.MentalFocus;
import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.config.MentalFocusConfig;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Moderate gameplay penalties for mental exhaustion, implemented with transient attribute modifiers
 * (they are never saved, so a removed mod or a config change can never leave a player permanently slowed).
 */
public final class FocusPenalties {
	private static final Identifier MINING = MentalFocus.id("exhaustion_mining");
	private static final Identifier MOVEMENT = MentalFocus.id("exhaustion_movement");
	private static final Identifier ATTACK = MentalFocus.id("exhaustion_attack");

	private FocusPenalties() {
	}

	static void update(ServerPlayer player, ActivityState state, float focus) {
		MentalFocusConfig.Penalties p = ConfigManager.get().penalties;
		boolean shouldPenalize = p.enabled && focus < p.threshold && player.isAlive() && !player.isCreative() && !player.isSpectator();
		if (shouldPenalize == state.penalized && !shouldPenalize) return;
		if (shouldPenalize) {
			// Re-applied every evaluation: cheap, and picks up config reloads.
			apply(player, Attributes.BLOCK_BREAK_SPEED, MINING, -p.miningSpeed);
			apply(player, Attributes.MOVEMENT_SPEED, MOVEMENT, -p.movementSpeed);
			apply(player, Attributes.ATTACK_SPEED, ATTACK, -p.attackSpeed);
		} else {
			clear(player);
		}
		state.penalized = shouldPenalize;
	}

	public static void clear(ServerPlayer player) {
		remove(player, Attributes.BLOCK_BREAK_SPEED, MINING);
		remove(player, Attributes.MOVEMENT_SPEED, MOVEMENT);
		remove(player, Attributes.ATTACK_SPEED, ATTACK);
	}

	private static void apply(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) return;
		instance.removeModifier(id);
		if (amount != 0.0) {
			instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void remove(ServerPlayer player, Holder<Attribute> attribute, Identifier id) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance != null) instance.removeModifier(id);
	}
}
