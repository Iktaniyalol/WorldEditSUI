/*
 * Bedrock text marker extension for WorldEditSUI (GPL-3, like the rest of the plugin).
 */
package eu.kennytv.worldeditsui.drawer;

import eu.kennytv.worldeditsui.WorldEditSUIPlugin;
import eu.kennytv.worldeditsui.compat.Vector3D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

public final class TextFrameDrawer {

    private static final int MAX_MARKERS = 600;

    private final WorldEditSUIPlugin plugin;
    private final Map<UUID, Frame> frames = new HashMap<>();

    public TextFrameDrawer(final WorldEditSUIPlugin plugin) {
        this.plugin = plugin;
    }

    public void update(final Player player, final Vector3D minimum, final Vector3D maximum) {
        if (!Bukkit.isPrimaryThread()) {
            plugin.runSync(player, () -> update(player, minimum, maximum));
            return;
        }
        if (!player.isOnline()) {
            return;
        }

        final int x1 = (int) Math.floor(Math.min(minimum.getX(), maximum.getX()));
        final int x2 = (int) Math.floor(Math.max(minimum.getX(), maximum.getX())) + 1;
        final int z1 = (int) Math.floor(Math.min(minimum.getZ(), maximum.getZ()));
        final int z2 = (int) Math.floor(Math.max(minimum.getZ(), maximum.getZ())) + 1;
        final int y1 = (int) Math.floor(Math.min(minimum.getY(), maximum.getY()));
        final int y2 = (int) Math.floor(Math.max(minimum.getY(), maximum.getY())) + 1;

        final Frame current = frames.get(player.getUniqueId());
        if (current != null && current.matches(player.getWorld(), x1, z1, x2, z2, y1, y2)) {
            return;
        }

        clear(player);
        final World world = player.getWorld();
        final double side = Math.max(x2 - x1, z2 - z1);
        final int stepH = Math.max(2, (int) Math.ceil(side / 100.0));
        final int stepV = Math.max(2, (int) Math.ceil((y2 - y1) / 24.0));
        final List<double[]> points = new ArrayList<>();
        for (int x = x1; x <= x2; x += stepH) {
            points.add(new double[]{x, y1, z1});
            points.add(new double[]{x, y1, z2});
            points.add(new double[]{x, y2, z1});
            points.add(new double[]{x, y2, z2});
        }
        for (int z = z1; z <= z2; z += stepH) {
            points.add(new double[]{x1, y1, z});
            points.add(new double[]{x1, y2, z});
            points.add(new double[]{x2, y1, z});
            points.add(new double[]{x2, y2, z});
        }
        for (int y = y1; y <= y2; y += stepV) {
            points.add(new double[]{x1, y, z1});
            points.add(new double[]{x1, y, z2});
            points.add(new double[]{x2, y, z1});
            points.add(new double[]{x2, y, z2});
        }
        if (points.size() > MAX_MARKERS) {
            return;
        }

        final List<TextDisplay> spawned = new ArrayList<>();
        for (final double[] pt : points) {
            final TextDisplay display = world.spawn(new Location(world, pt[0] + 0.5, pt[1], pt[2] + 0.5), TextDisplay.class);
            display.setText("§d▌");
            display.setBillboard(Display.Billboard.CENTER);
            display.setDefaultBackground(false);
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setSeeThrough(false);
            display.setShadowed(false);
            display.setPersistent(false);
            spawned.add(display);
        }
        for (final Player other : world.getPlayers()) {
            if (!other.equals(player)) {
                for (final TextDisplay display : spawned) {
                    other.hideEntity(plugin, display);
                }
            }
        }
        frames.put(player.getUniqueId(), new Frame(world, spawned, x1, z1, x2, z2, y1, y2));
    }

    public void clear(final Player player) {
        if (!Bukkit.isPrimaryThread()) {
            plugin.runSync(player, () -> clear(player));
            return;
        }

        final Frame frame = frames.remove(player.getUniqueId());
        if (frame == null) return;
        for (final TextDisplay display : frame.markers) {
            if (display.isValid()) {
                display.remove();
            }
        }
    }

    public void clearAll() {
        for (final UUID uuid : new ArrayList<>(frames.keySet())) {
            final Frame frame = frames.remove(uuid);
            if (frame != null) {
                for (final TextDisplay display : frame.markers) {
                    if (display.isValid()) {
                        display.remove();
                    }
                }
            }
        }
    }

    private static final class Frame {

        final World world;
        final List<TextDisplay> markers;
        final int minX;
        final int minZ;
        final int maxX;
        final int maxZ;
        final int minY;
        final int maxY;

        Frame(final World world, final List<TextDisplay> markers, final int minX, final int minZ, final int maxX, final int maxZ,
              final int minY, final int maxY) {
            this.world = world;
            this.markers = markers;
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
            this.minY = minY;
            this.maxY = maxY;
        }

        boolean matches(final World world, final int minX, final int minZ, final int maxX, final int maxZ, final int minY, final int maxY) {
            return world.equals(this.world)
                && this.minX == minX && this.minZ == minZ
                && this.maxX == maxX && this.maxZ == maxZ
                && this.minY == minY && this.maxY == maxY;
        }
    }
}
