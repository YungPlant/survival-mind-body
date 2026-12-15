package dev.advsprint.gametest;

import dev.advsprint.client.ClientStaminaState;
import dev.advsprint.client.SprintKeyHandler;
import dev.advsprint.client.hud.StaminaBarHud;
import dev.advsprint.server.StaminaServer;
import dev.advsprint.stamina.StaminaAttachments;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * End-to-end tests in a real Minecraft client: singleplayer world, then a dedicated server in multiplayer.
 * Keys are pressed through Fabric's TestInput, so they go through the same KeyMapping code as a real keyboard.
 */
public final class StaminaClientGameTest implements FabricClientGameTest {
	private static final Logger LOG = LoggerFactory.getLogger("ASS GameTest");
	private static final Identifier MENTAL_FOCUS_BAR = Identifier.fromNamespaceAndPath("mentalfocus", "focus_bar");

	@Override
	public void runTest(ClientGameTestContext ctx) {
		singleplayer(ctx);
		multiplayer(ctx);
		LOG.info("[RESULT] ALL CLIENT GAME TESTS PASSED");
	}

	// ------------------------------------------------------------------ singleplayer

	private void singleplayer(ClientGameTestContext ctx) {
		TestInput input = ctx.getInput();
		TestWorldSave save;

		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			save = sp.getWorldSave();
			TestServerContext server = sp.getServer();
			prepare(ctx, server, sp.getConnection());

			// HUD placement in Fabric's status bar stack.
			ctx.runOnClient(mc -> checkHudStack());

			// 1) Walk: W held once.
			input.holdKey(o -> o.keyUp);
			ctx.waitTicks(15);
			check(!ctx.computeOnClient(mc -> mc.player.isSprinting()), "walking must not be running");
			double walk = measureSpeed(ctx, server, 40);
			check(stamina(server) == 100.0F, "walking must not consume stamina");
			input.releaseKey(o -> o.keyUp);
			ctx.waitTicks(10);

			// 2) Run: double tap W (vanilla behaviour, untouched).
			input.holdKeyFor(o -> o.keyUp, 2); // first tap: W down for 2 ticks, then released
			ctx.waitTicks(2);
			input.holdKey(o -> o.keyUp);
			ctx.waitTicks(15);
			check(ctx.computeOnClient(mc -> mc.player.isSprinting()), "double tap W must start running");
			double run = measureSpeed(ctx, server, 40);
			check(stamina(server) == 100.0F, "running must not consume stamina");
			check(!ClientStaminaState.sprinting(), "running is not the stamina sprint");
			ctx.takeScreenshot("ass_1_running_full");

			// 3) Sprint: hold the stamina sprint key (left control by default) while running.
			input.holdKey(SprintKeyHandler.key());
			ctx.waitTicks(10);
			check(ClientStaminaState.sprinting(), "holding the sprint key must start the stamina sprint");
			double sprint = measureSpeed(ctx, server, 40);
			float afterSprint = stamina(server);
			check(afterSprint < 80.0F && afterSprint > 60.0F, "sprint should drain ~10/s, got " + afterSprint);
			ctx.takeScreenshot("ass_2_sprint_active");

			LOG.info("[RESULT] speeds (blocks/tick): walk={} run={} sprint={} | run/walk={} sprint/run={}",
					fmt(walk), fmt(run), fmt(sprint), fmt(run / walk), fmt(sprint / run));
			check(Math.abs(run / walk - 1.30) < 0.08, "run should be ~1.3x walk");
			check(Math.abs(sprint / run - 1.35) < 0.08, "sprint should be ~1.35x run");

			// 4) Keep sprinting until stamina is empty: sprint stops, player keeps running, mild penalty.
			int ticks = ctx.waitFor(mc -> ClientStaminaState.fraction() < 0.25F, 400);
			ctx.takeScreenshot("ass_3_low_orange");
			server.waitFor(s -> stamina(s) <= 0.0F, 400);
			sp.getConnection().waitForClientboundPackets();
			ctx.waitTicks(2);
			check(!ClientStaminaState.sprinting(), "sprint must stop at 0 stamina");
			check(ClientStaminaState.locked(), "sprint must be locked when exhausted");
			check(ctx.computeOnClient(mc -> mc.player.isSprinting()), "player must fall back to running");
			double exhausted = measureSpeed(ctx, server, 20);
			LOG.info("[RESULT] exhausted run speed={} ({}% of run) after {} ticks", fmt(exhausted), fmt(exhausted / run * 100), ticks);
			check(exhausted < run * 0.95, "exhaustion penalty should slow the player slightly");
			ctx.takeScreenshot("ass_4_exhausted");

			// Still holding the key with no stamina: no sprint.
			check(!ClientStaminaState.sprinting(), "cannot sprint without stamina");

			// 5) Recovery: release everything, stand still.
			input.releaseKey(SprintKeyHandler.key());
			input.releaseKey(o -> o.keyUp);
			ctx.waitTicks(25); // > 1 s delay
			float r0 = stamina(server);
			ctx.waitTicks(40);
			float r1 = stamina(server);
			LOG.info("[RESULT] standing regen over 2 s: {} -> {}", r0, r1);
			check(Math.abs((r1 - r0) - 48.0F) < 2.0F, "standing regen should be 24/s by default");
			ctx.takeScreenshot("ass_5_recovering");

			// 6) Exploit check: sprint key held while standing still does nothing.
			ctx.waitFor(mc -> ClientStaminaState.fraction() >= 1.0F, 400);
			input.holdKey(SprintKeyHandler.key());
			ctx.waitTicks(40);
			check(stamina(server) == 100.0F, "sprint key while standing must not drain");
			check(!ClientStaminaState.sprinting(), "no sprint while standing");
			input.releaseKey(SprintKeyHandler.key());

			// 7) Server modifier: removed when back to walking.
			ctx.waitTicks(5);
			check(server.computeOnServer(s -> player(s).getAttribute(Attributes.MOVEMENT_SPEED).getModifier(StaminaServer.SPEED_MODIFIER_ID) == null),
					"no speed modifier must remain while walking with default multipliers");

			// 8) Persistence: spend some stamina, leave and re-open the world.
			input.holdKeyFor(o -> o.keyUp, 2); // first tap: W down for 2 ticks, then released
			ctx.waitTicks(2);
			input.holdKey(o -> o.keyUp);
			input.holdKey(SprintKeyHandler.key());
			ctx.waitTicks(60);
			input.releaseKey(SprintKeyHandler.key());
			input.releaseKey(o -> o.keyUp);
			ctx.waitTicks(1);
			float beforeSave = stamina(server);
			LOG.info("[RESULT] stamina before leaving the world: {}", beforeSave);
		}

		try (TestSingleplayerContext sp = save.open()) {
			sp.getConnection().waitForChunksDownload();
			ctx.waitFor(mc -> ClientStaminaState.synced(), 200);
			float loaded = stamina(sp.getServer());
			LOG.info("[RESULT] stamina after re-opening the world: {}", loaded);
			check(loaded < 100.0F, "stamina must be saved with the player");

			// Creative: exempt, HUD hidden.
			sp.getServer().runCommand("gamemode creative @a");
			ctx.waitTicks(5);
			sp.getConnection().waitForClientboundPackets();
			check(ClientStaminaState.exempt(), "creative players are exempt");
			ctx.takeScreenshot("ass_6_creative_hidden");
		}
	}

	// ------------------------------------------------------------------ multiplayer

	private void multiplayer(ClientGameTestContext ctx) {
		TestInput input = ctx.getInput();

		try (TestDedicatedServerContext server = ctx.worldBuilder().createServer()) {
			try (var connection = server.connect()) {
				prepare(ctx, server, connection);
				check(ClientStaminaState.synced(), "dedicated server must sync stamina to the client");

				input.holdKeyFor(o -> o.keyUp, 2); // first tap: W down for 2 ticks, then released
				ctx.waitTicks(2);
				input.holdKey(o -> o.keyUp);
				input.holdKey(SprintKeyHandler.key());
				ctx.waitTicks(40);
				connection.waitForServerboundPackets();
				float serverValue = stamina(server);
				check(serverValue < 100.0F, "server must consume stamina in multiplayer");
				connection.waitForClientboundPackets();
				ctx.waitTicks(1);
				float clientValue = ClientStaminaState.fraction() * 100.0F;
				LOG.info("[RESULT] multiplayer stamina server={} client={}", serverValue, clientValue);
				check(Math.abs(serverValue - clientValue) < 3.0F, "client must mirror the server value");
				ctx.takeScreenshot("ass_7_multiplayer_sprint");

				// Server-side validation: a forged "key held" while standing still gives nothing.
				input.releaseKey(o -> o.keyUp);
				input.releaseKey(SprintKeyHandler.key());
				ctx.waitTicks(60);
				float rested = stamina(server);
				server.runOnServer(s -> {
					ServerPlayer p = player(s);
					p.setSprinting(true); // pretend the client claims to run
				});
				input.holdKey(SprintKeyHandler.key());
				ctx.waitTicks(40);
				check(stamina(server) >= rested, "server must not drain/boost a player that is not moving");
				check(server.computeOnServer(s -> {
					var mod = player(s).getAttribute(Attributes.MOVEMENT_SPEED).getModifier(StaminaServer.SPEED_MODIFIER_ID);
					return mod == null || mod.amount() < 0.3;
				}), "no sprint boost while not moving");
				input.releaseKey(SprintKeyHandler.key());
			}

			// Disconnect / reconnect keeps the value and leaves no stale modifier.
			float afterDisconnect = server.computeOnServer(s -> s.getPlayerList().getPlayers().size());
			check(afterDisconnect == 0, "player must have left");

			try (var connection = server.connect()) {
				connection.waitForChunksDownload();
				ctx.waitFor(mc -> ClientStaminaState.synced(), 200);
				check(server.computeOnServer(s -> player(s).getAttribute(Attributes.MOVEMENT_SPEED).getModifier(StaminaServer.SPEED_MODIFIER_ID) == null),
						"no stale modifier after reconnect");
				LOG.info("[RESULT] multiplayer reconnect ok, stamina={}", stamina(server));
			}
		}
	}

	// ------------------------------------------------------------------ helpers

	private static void prepare(ClientGameTestContext ctx, TestServerContext server, TestServerConnection connection) {
		connection.waitForChunksRender();
		server.runCommand("gamemode survival @a");
		server.runCommand("difficulty peaceful");
		server.runCommand("time set noon");
		server.runCommand("weather clear");
		server.runCommand("tp @a 0 -60 0 -90 0");
		ctx.getInput().lookAt(-90.0F, 0.0F);
		ctx.waitTicks(10);
		connection.waitForClientboundPackets();
		ctx.waitFor(mc -> ClientStaminaState.synced() && !ClientStaminaState.exempt(), 200);
	}

	private static void checkHudStack() {
		int health = HudStatusBarHeightRegistry.getHeight(VanillaHudElements.HEALTH_BAR);
		int stamina = HudStatusBarHeightRegistry.getHeight(StaminaBarHud.ID);
		int armor = HudStatusBarHeightRegistry.getHeight(VanillaHudElements.ARMOR_BAR);
		int own = HudStatusBarHeightRegistry.getElementHeight(StaminaBarHud.ID);
		LOG.info("[RESULT] status bar y-offsets from bottom: health={} stamina={} (own height {}) armor={}", health, stamina, own, armor);
		check(own > 0, "stamina bar must reserve height");
		check(stamina == health + own, "stamina bar must sit directly above the hearts");

		if (FabricLoader.getInstance().isModLoaded("mentalfocus")) {
			int focus = HudStatusBarHeightRegistry.getHeight(MENTAL_FOCUS_BAR);
			int focusOwn = HudStatusBarHeightRegistry.getElementHeight(MENTAL_FOCUS_BAR);
			LOG.info("[RESULT] Mental Focus loaded: focus bar y-offset={} (own height {})", focus, focusOwn);
			check(focus == stamina + focusOwn, "concentration bar must be directly above the stamina bar");
		} else {
			LOG.info("[RESULT] Mental Focus not loaded: stamina bar uses its default position above the hearts");
		}
	}

	private static double measureSpeed(ClientGameTestContext ctx, TestServerContext server, int ticks) {
		Vec3 start = server.computeOnServer(s -> player(s).position());
		ctx.waitTicks(ticks);
		Vec3 end = server.computeOnServer(s -> player(s).position());
		double dx = end.x - start.x;
		double dz = end.z - start.z;
		return Math.sqrt(dx * dx + dz * dz) / ticks;
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static float stamina(TestServerContext server) {
		return server.computeOnServer(StaminaClientGameTest::stamina);
	}

	private static float stamina(MinecraftServer server) {
		return player(server).getAttachedOrCreate(StaminaAttachments.STAMINA);
	}

	private static String fmt(double value) {
		return String.format(java.util.Locale.ROOT, "%.4f", value);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}

		LOG.info("[PASS] {}", message);
	}

}
