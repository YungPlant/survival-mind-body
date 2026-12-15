package dev.mentalfocus.test;

import dev.mentalfocus.MentalFocus;
import dev.mentalfocus.focus.FocusAttachments;
import dev.mentalfocus.focus.FocusManager;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * End-to-end test in a real Minecraft 26.4 client + integrated server:
 * sync, every visual level (screenshots), damage drain, effect drain, penalties and save/load persistence.
 */
@SuppressWarnings("UnstableApiUsage")
public class MentalFocusClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			save = sp.getWorldSave();
			TestServerContext server = sp.getServer();
			sp.getConnection().waitForChunksRender();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("gamerule advance_time false");
			server.runCommand("effect give @a resistance infinite 255 true");
			context.waitTicks(40);

			check(Math.abs(serverFocus(server) - 100f) < 0.5f, "new player should start at 100% focus, was " + serverFocus(server));
			context.takeScreenshot("mentalfocus-100");

			float[] levels = {60f, 35f, 18f, 5f};
			String[] names = {"60-moderate", "35-low", "18-critical", "5-exhausted"};
			for (int i = 0; i < levels.length; i++) {
				server.runCommand("mentalfocus set @a " + levels[i]);
				// Effects ease in over a few seconds by design.
				context.waitTicks(140);
				float client = clientFocus(context);
				check(Math.abs(client - levels[i]) < 1.0f, "client should receive synced focus " + levels[i] + ", got " + client);
				context.takeScreenshot("mentalfocus-" + names[i]);
			}

			// Penalties active at 5%.
			boolean penalized = server.computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				return p.getAttribute(Attributes.BLOCK_BREAK_SPEED).hasModifier(MentalFocus.id("exhaustion_mining"))
						&& p.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(MentalFocus.id("exhaustion_movement"));
			});
			check(penalized, "exhaustion penalties should be applied below 10%");

			server.runCommand("mentalfocus set @a 90");
			context.waitTicks(40);
			boolean cleared = server.computeOnServer(s -> !s.getPlayerList().getPlayers().getFirst()
					.getAttribute(Attributes.BLOCK_BREAK_SPEED).hasModifier(MentalFocus.id("exhaustion_mining")));
			check(cleared, "penalties should be removed when focus recovers");

			// Damage drains focus.
			server.runCommand("effect clear @a resistance");
			server.runCommand("mentalfocus set @a 80");
			context.waitTicks(10);
			server.runCommand("damage @p 4 minecraft:generic");
			context.waitTicks(10);
			float afterDamage = serverFocus(server);
			check(afterDamage < 79.9f, "damage should reduce focus, focus is " + afterDamage);
			server.runCommand("effect give @a instant_health 1 5 true");

			// Negative effects drain focus over time.
			server.runCommand("mentalfocus set @a 70");
			server.runCommand("effect give @a nausea 60 1 true");
			context.waitTicks(10);
			float before = serverFocus(server);
			context.waitTicks(200);
			float after = serverFocus(server);
			check(after < before - 0.2f, "nausea should drain focus: " + before + " -> " + after);
			server.runCommand("effect clear @a");

			// Value that must survive leaving and re-entering the world.
			server.runCommand("mentalfocus set @a 42.5");
			context.waitTicks(20);
		}

		try (TestSingleplayerContext sp = save.open()) {
			sp.getConnection().waitForChunksRender();
			context.waitTicks(20);
			float reloaded = serverFocus(sp.getServer());
			// Allow for a second or two of natural drain/recovery while the world loads.
			check(Math.abs(reloaded - 42.5f) < 1.5f, "focus should persist across save/load, got " + reloaded);
			float client = clientFocus(context);
			check(Math.abs(client - reloaded) < 1.5f, "client should be re-synced after re-join, got " + client);
			context.takeScreenshot("mentalfocus-reloaded-42");
		}
		MentalFocus.LOGGER.info("[Mental Focus] CLIENT GAMETEST PASSED");
	}

	private static float serverFocus(TestServerContext server) {
		return server.computeOnServer(s -> FocusManager.get(s.getPlayerList().getPlayers().getFirst()));
	}

	private static float clientFocus(ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			Float v = mc.player.getAttached(FocusAttachments.FOCUS);
			return v == null ? 100f : v;
		});
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError("[Mental Focus] " + message);
		MentalFocus.LOGGER.info("[Mental Focus] OK: {}", message);
	}
}
