/*
 * Bedrock void frame extension for WorldEditSUI (GPL-3, like the rest of the plugin).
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
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Draws a cuboid selection as a structure void frame for Bedrock players,
 * who cannot see the particles nicely. Structure void is rendered by Bedrock
 * clients as a translucent red block and is invisible to Java clients
 * (unless held in hand), so other players are not bothered by it.
 */
public final class VoidFrameDrawer {

    private final WorldEditSUIPlugin plugin;
    private final Map<UUID, Frame> frames = new HashMap<>();

    public VoidFrameDrawer(final WorldEditSUIPlugin plugin) {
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
        final int x2 = (int) Math.floor(Math.max(minimum.getX(), maximum.getX()));
        final int z1 = (int) Math.floor(Math.min(minimum.getZ(), maximum.getZ()));
        final int z2 = (int) Math.floor(Math.max(minimum.getZ(), maximum.getZ()));
        final int y = player.getLocation().getBlockY();

        final Frame current = frames.get(player.getUniqueId());
        if (current != null && current.matches(player.getWorld(), x1, z1, x2, z2, y)) {
            return;
        }

        clear(player);
        final World world = player.getWorld();
        final List<Location> placed = new ArrayList<>();
        for (int x = x1; x <= x2; x++) {
            addVoid(world, placed, x, y, z1);
            addVoid(world, placed, x, y, z2);
        }
        for (int z = z1 + 1; z < z2; z++) {
            addVoid(world, placed, x1, y, z);
            addVoid(world, placed, x2, y, z);
        }
        frames.put(player.getUniqueId(), new Frame(world, placed, x1, z1, x2, z2, y));
    }

    public void clear(final Player player) {
        if (!Bukkit.isPrimaryThread()) {
            plugin.runSync(player, () -> clear(player));
            return;
        }

        final Frame frame = frames.remove(player.getUniqueId());
        if (frame == null) return;
        clearPlaced(frame.blocks);
    }

    public void clearAll() {
        for (final UUID uuid : new ArrayList<>(frames.keySet())) {
            final Frame frame = frames.remove(uuid);
            if (frame != null) clearPlaced(frame.blocks);
        }
    }

    private void clearPlaced(final List<Location> placed) {
        for (final Location location : placed) {
            final World world = location.getWorld();
            if (world == null || !world.isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) continue;
            if (location.getBlock().getType() == Material.STRUCTURE_VOID) {
                location.getBlock().setType(Material.AIR, false);
            }
        }
    }

    private void addVoid(final World world, final List<Location> placed, final int x, final int y, final int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return;
        for (int dy = 0; dy < 3; dy++) {
            final Block block = world.getBlockAt(x, y + dy, z);
            if (block.getType().isAir()) {
                block.setType(Material.STRUCTURE_VOID, false);
                placed.add(block.getLocation());
            }
        }
    }

    private static final class Frame {

        final World world;
        final List<Location> blocks;
        final int minX;
        final int minZ;
        final int maxX;
        final int maxZ;
        final int y;

        Frame(final World world, final List<Location> blocks, final int minX, final int minZ, final int maxX, final int maxZ, final int y) {
            this.world = world;
            this.blocks = blocks;
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxZ = maxZ;
            this.y = y;
        }

        boolean matches(final World world, final int minX, final int minZ, final int maxX, final int maxZ, final int y) {
            return world.equals(this.world)
                && this.minX == minX && this.minZ == minZ
                && this.maxX == maxX && this.maxZ == maxZ
                && this.y == y;
        }
    }
}
