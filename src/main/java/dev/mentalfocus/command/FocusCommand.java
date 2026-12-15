package dev.mentalfocus.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.FloatArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.mentalfocus.config.ConfigManager;
import dev.mentalfocus.focus.FocusLevel;
import dev.mentalfocus.focus.FocusManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Locale;

/**
 * {@code /mentalfocus} — query your focus; operators can set/add focus and reload the config.
 */
public final class FocusCommand {
	private FocusCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("mentalfocus")
				.executes(ctx -> query(ctx.getSource(), ctx.getSource().getPlayerOrException()))
				.then(Commands.literal("get")
						.executes(ctx -> query(ctx.getSource(), ctx.getSource().getPlayerOrException()))
						.then(Commands.argument("target", EntityArgument.player())
								.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
								.executes(ctx -> query(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
				.then(Commands.literal("set")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.argument("targets", EntityArgument.players())
								.then(Commands.argument("value", FloatArgument.floatArg(0f, 100f))
										.executes(ctx -> modify(ctx, false)))))
				.then(Commands.literal("add")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.argument("targets", EntityArgument.players())
								.then(Commands.argument("value", FloatArgument.floatArg(-100f, 100f))
										.executes(ctx -> modify(ctx, true)))))
				.then(Commands.literal("reload")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(ctx -> {
							ConfigManager.reload();
							ctx.getSource().sendSuccess(() -> Component.translatable("commands.mentalfocus.reload"), true);
							return 1;
						})));
	}

	private static int query(CommandSourceStack source, ServerPlayer player) {
		float focus = FocusManager.get(player);
		FocusLevel level = FocusLevel.of(focus, ConfigManager.get().thresholds);
		source.sendSuccess(() -> Component.translatable("commands.mentalfocus.get",
				player.getDisplayName(),
				String.format(Locale.ROOT, "%.1f", focus),
				Component.translatable("mentalfocus.level." + level.name().toLowerCase(Locale.ROOT))), false);
		return Math.round(focus);
	}

	private static int modify(CommandContext<CommandSourceStack> ctx, boolean add) throws CommandSyntaxException {
		Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
		float value = FloatArgument.getFloat(ctx, "value");
		for (ServerPlayer player : targets) {
			if (add) FocusManager.add(player, value);
			else FocusManager.set(player, value);
		}
		int count = targets.size();
		ctx.getSource().sendSuccess(() -> Component.translatable(add ? "commands.mentalfocus.add" : "commands.mentalfocus.set",
				String.format(Locale.ROOT, "%.1f", value), count), true);
		return count;
	}
}
