import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Generates the original textures shipped with Mental Focus.
 * Run with: java tools/GenerateTextures.java src/main/resources/assets/mentalfocus
 */
public class GenerateTextures {
	public static void main(String[] args) throws Exception {
		File root = new File(args.length > 0 ? args[0] : "src/main/resources/assets/mentalfocus");
		File gui = new File(root, "textures/gui");
		gui.mkdirs();
		ImageIO.write(vignette(256), "png", new File(gui, "vignette.png"));
		ImageIO.write(haze(256), "png", new File(gui, "haze.png"));
		ImageIO.write(icon(128), "png", new File(root, "icon.png"));
		System.out.println("Textures written to " + root.getAbsolutePath());
	}

	private static double smooth(double e0, double e1, double x) {
		double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
		return t * t * (3 - 2 * t);
	}

	/** Radial dark vignette: transparent center, soft black edges. Alpha is the intensity carrier. */
	private static BufferedImage vignette(int size) {
		BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				double nx = (x + 0.5) / size * 2 - 1;
				double ny = (y + 0.5) / size * 2 - 1;
				double d = Math.sqrt(nx * nx + ny * ny) / Math.sqrt(2);
				double a = smooth(0.28, 1.0, d);
				a = Math.pow(a, 1.35);
				int alpha = (int) Math.round(Math.min(1, a) * 255);
				img.setRGB(x, y, (alpha << 24));
			}
		}
		return img;
	}

	/** Soft noisy haze ring used to fake a "blurred edge" look: smooth cloud noise, brightest towards the edges. */
	private static BufferedImage haze(int size) {
		BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		java.util.Random r = new java.util.Random(1337);
		int g = 16;
		double[][] grid = new double[g + 1][g + 1];
		for (int i = 0; i <= g; i++) for (int j = 0; j <= g; j++) grid[i][j] = r.nextDouble();
		for (int i = 0; i <= g; i++) { grid[i][g] = grid[i][0]; grid[g][i] = grid[0][i]; }
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				double gx = (double) x / size * g, gy = (double) y / size * g;
				int ix = (int) gx, iy = (int) gy;
				double fx = smooth(0, 1, gx - ix), fy = smooth(0, 1, gy - iy);
				double n = lerp(lerp(grid[iy][ix], grid[iy][ix + 1], fx), lerp(grid[iy + 1][ix], grid[iy + 1][ix + 1], fx), fy);
				double nx = (x + 0.5) / size * 2 - 1, ny = (y + 0.5) / size * 2 - 1;
				double d = Math.sqrt(nx * nx + ny * ny) / Math.sqrt(2);
				double a = smooth(0.15, 0.85, d) * (0.55 + 0.45 * n);
				int alpha = (int) Math.round(Math.min(1, a) * 200);
				int c = 200 + (int) (n * 40);
				img.setRGB(x, y, (alpha << 24) | (c << 16) | (c << 8) | c);
			}
		}
		return img;
	}

	private static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	/** Mod icon: a focus reticle fading from green to red over a dark rounded square. */
	private static BufferedImage icon(int size) {
		BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		double c = size / 2.0;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				double dx = x + 0.5 - c, dy = y + 0.5 - c;
				double qx = Math.max(Math.abs(dx) - (c - 20), 0), qy = Math.max(Math.abs(dy) - (c - 20), 0);
				if (Math.sqrt(qx * qx + qy * qy) > 18) continue;
				double r = Math.sqrt(dx * dx + dy * dy) / c;
				int rr = 24, gg = 26, bb = 32;
				double ring = Math.abs(Math.sin(r * Math.PI * 4.0));
				if (r < 0.82 && ring > 0.82) {
					double t = Math.min(1, r / 0.82);
					rr = (int) lerp(90, 230, t); gg = (int) lerp(220, 70, t); bb = (int) lerp(110, 60, t);
				}
				if (r < 0.1) { rr = 240; gg = 240; bb = 240; }
				double vig = 1 - 0.45 * smooth(0.5, 1.4, r);
				img.setRGB(x, y, 0xFF000000 | ((int) (rr * vig) << 16) | ((int) (gg * vig) << 8) | (int) (bb * vig));
			}
		}
		return img;
	}
}
