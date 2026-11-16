/*
 * Bedrock void frame extension for WorldEditSUI (GPL-3, like the rest of the plugin).
 */
package eu.kennytv.worldeditsui.util;

import java.lang.reflect.Method;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Detects Bedrock players (Geyser or Floodgate) without a hard dependency.
 */
public final class BedrockSupport {

    private static Boolean geyserAvailable;
    private static Class<?> geyserApiClass;
    private static Method geyserIsBedrock;
    private static Boolean floodgateAvailable;
    private static Class<?> floodgateApiClass;
    private static Method floodgateIsBedrock;

    private BedrockSupport() {
    }

    public static boolean isBedrock(final Player player) {
        return isBedrock(player.getUniqueId());
    }

    public static boolean isBedrock(final UUID uuid) {
        if (initGeyser()) {
            try {
                final Object api = geyserApiClass.getMethod("api").invoke(null);
                return (Boolean) geyserIsBedrock.invoke(api, uuid);
            } catch (final Exception ignored) {
            }
        }
        if (initFloodgate()) {
            try {
                final Object api = floodgateApiClass.getMethod("getInstance").invoke(null);
                return (Boolean) floodgateIsBedrock.invoke(api, uuid);
            } catch (final Exception ignored) {
            }
        }
        return uuid.version() == 0;
    }

    public static String detectorName() {
        if (initGeyser()) return "Geyser";
        if (initFloodgate()) return "Floodgate";
        return null;
    }

    private static boolean initGeyser() {
        if (geyserAvailable != null) return geyserAvailable;
        try {
            geyserApiClass = Class.forName("org.geysermc.geyser.api.GeyserApi");
            geyserIsBedrock = geyserApiClass.getMethod("isBedrockPlayer", UUID.class);
            geyserAvailable = true;
        } catch (final Throwable t) {
            geyserAvailable = false;
        }
        return geyserAvailable;
    }

    private static boolean initFloodgate() {
        if (floodgateAvailable != null) return floodgateAvailable;
        try {
            floodgateApiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            floodgateIsBedrock = floodgateApiClass.getMethod("isBedrockPlayer", UUID.class);
            floodgateAvailable = true;
        } catch (final Throwable t) {
            floodgateAvailable = false;
        }
        return floodgateAvailable;
    }
}
