package dev.advsprint.config;

/**
 * Configuration of Advanced Sprint &amp; Stamina, stored as JSON in {@code config/advanced-sprint-stamina.json}.
 *
 * <p>The {@link Movement}, {@link Stamina} and {@link Penalties} sections are authoritative on the logical server
 * (in multiplayer the server's file wins). {@link Controls} and {@link Hud} are only read on the client.
 */
public final class StaminaConfig {
	public Controls controls = new Controls();
	public Movement movement = new Movement();
	public Stamina stamina = new Stamina();
	public Penalties penalties = new Penalties();
	public Hud hud = new Hud();

	public static final class Controls {
		/**
		 * Default key of the "Sprint (stamina)" key mapping, as a Minecraft key name such as
		 * {@code key.keyboard.left.control} or {@code key.mouse.4}. Players can always rebind it in
		 * Options → Controls → Key Binds; that choice is saved in options.txt and takes precedence.
		 */
		public String sprintKey = "key.keyboard.left.control";
		/**
		 * When the sprint key is held while moving forward, also start the normal run if the player is not running
		 * yet. Useful when the sprint key is rebound to a key different from the vanilla sprint key.
		 */
		public boolean sprintKeyStartsRunning = true;
	}

	public static final class Movement {
		/** Walking speed multiplier (1.0 = vanilla walk). */
		public double walkSpeedMultiplier = 1.0;
		/** Running speed multiplier applied on top of vanilla running (1.0 = vanilla run, already +30% over walk). */
		public double runSpeedMultiplier = 1.0;
		/** Extra multiplier on top of running while the stamina sprint is active. */
		public double sprintSpeedMultiplier = 1.35;
		/** Allow the stamina sprint while flying in creative mode, swimming or riding. Off by default. */
		public boolean allowSprintInWaterOrFlying = false;
	}

	public static final class Stamina {
		/** Maximum stamina (the bar always shows a percentage of this value). */
		public double maxStamina = 100.0;
		/** Stamina consumed per second of sprint. */
		public double drainPerSecond = 10.0;
		/** Stamina recovered per second while walking or running. */
		public double regenPerSecond = 12.0;
		/** Recovery multiplier while standing still. */
		public double regenStandingMultiplier = 2.0;
		/** Seconds to wait after the sprint stops before stamina starts recovering. */
		public double regenDelaySeconds = 1.0;
		/** Minimum stamina, in percent of the maximum, needed to start a sprint. */
		public double minPercentToStartSprint = 15.0;
		/** Whether creative-mode players consume stamina. */
		public boolean creativeConsumesStamina = false;
	}

	public static final class Penalties {
		/** Apply a mild slowdown after running out of stamina. */
		public boolean enabled = true;
		/** Speed reduction while exhausted, as a fraction (0.10 = 10% slower). */
		public double exhaustedSpeedReduction = 0.10;
		/** How long the slowdown lasts after stamina reaches zero, in seconds. */
		public double exhaustedDurationSeconds = 3.0;
	}

	public static final class Hud {
		public boolean visible = true;
		/**
		 * {@code STATUS_BAR} (default): the bar is a Fabric status bar on the left stack above the hotbar, directly
		 * above the hearts. Any other status bar mod placed above the hearts (such as the Mental Focus concentration
		 * bar) is stacked on top of it, so the stamina bar sits directly below it.
		 * <p>Free anchors: {@code TOP_LEFT}, {@code TOP_CENTER}, {@code TOP_RIGHT}, {@code BOTTOM_LEFT},
		 * {@code BOTTOM_CENTER}, {@code BOTTOM_RIGHT}, {@code ABOVE_HOTBAR}. They use {@link #offsetX}/{@link #offsetY}.
		 */
		public String position = "STATUS_BAR";
		/** Horizontal offset in GUI pixels (positive = right). */
		public int offsetX = 0;
		/** Vertical offset in GUI pixels (positive = down). */
		public int offsetY = 0;
		/** Vertical gap, in GUI pixels, between the stamina bar and the bar above it (the concentration bar). */
		public int separation = 1;
		/** Bar width in GUI pixels. 81 matches the row of hearts. */
		public int width = 81;
		/** Bar height in GUI pixels, border included. */
		public int height = 5;
		/** Hide the bar when stamina is full and no sprint is active. */
		public boolean hideWhenFull = false;
		/** Draw the percentage next to the bar. */
		public boolean showPercentage = false;
		/** Animation speed of the bar (higher = snappier). */
		public double animationSpeed = 10.0;
		public Colors colors = new Colors();
	}

	public static final class Colors {
		public String high = "#4ADE6B";
		public String medium = "#F2D543";
		public String low = "#F59B3A";
		public String critical = "#E5484D";
		public String background = "#B0101418";
		public String border = "#FF2A2F36";
		public String sprintAccent = "#FFF4FBFF";
	}

	/** Clamps every value to a sane range and restores missing sections. */
	public void validate() {
		if (controls == null) controls = new Controls();
		if (movement == null) movement = new Movement();
		if (stamina == null) stamina = new Stamina();
		if (penalties == null) penalties = new Penalties();
		if (hud == null) hud = new Hud();
		if (hud.colors == null) hud.colors = new Colors();
		if (controls.sprintKey == null || controls.sprintKey.isBlank()) controls.sprintKey = "key.keyboard.left.control";

		movement.walkSpeedMultiplier = clamp(movement.walkSpeedMultiplier, 0.1, 5.0);
		movement.runSpeedMultiplier = clamp(movement.runSpeedMultiplier, 0.1, 5.0);
		movement.sprintSpeedMultiplier = clamp(movement.sprintSpeedMultiplier, 1.0, 5.0);

		stamina.maxStamina = clamp(stamina.maxStamina, 1.0, 10000.0);
		stamina.drainPerSecond = clamp(stamina.drainPerSecond, 0.0, 10000.0);
		stamina.regenPerSecond = clamp(stamina.regenPerSecond, 0.0, 10000.0);
		stamina.regenStandingMultiplier = clamp(stamina.regenStandingMultiplier, 1.0, 20.0);
		stamina.regenDelaySeconds = clamp(stamina.regenDelaySeconds, 0.0, 60.0);
		stamina.minPercentToStartSprint = clamp(stamina.minPercentToStartSprint, 0.0, 100.0);

		penalties.exhaustedSpeedReduction = clamp(penalties.exhaustedSpeedReduction, 0.0, 0.5);
		penalties.exhaustedDurationSeconds = clamp(penalties.exhaustedDurationSeconds, 0.0, 30.0);

		if (hud.position == null || hud.position.isBlank()) hud.position = "STATUS_BAR";
		hud.offsetX = (int) clamp(hud.offsetX, -4000, 4000);
		hud.offsetY = (int) clamp(hud.offsetY, -4000, 4000);
		hud.separation = (int) clamp(hud.separation, 0, 40);
		hud.width = (int) clamp(hud.width, 20, 400);
		hud.height = (int) clamp(hud.height, 3, 20);
		hud.animationSpeed = clamp(hud.animationSpeed, 1.0, 60.0);
	}

	private static double clamp(double value, double min, double max) {
		if (Double.isNaN(value)) return min;
		return Math.max(min, Math.min(max, value));
	}
}
