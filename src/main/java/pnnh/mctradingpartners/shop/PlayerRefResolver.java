package pnnh.mctradingpartners.shop;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Resolve a player name or UUID string to an owner UUID.
 */
public final class PlayerRefResolver {
    private PlayerRefResolver() {
    }

    public static Optional<UUID> resolve(MinecraftServer server, String playerRef) {
        if (playerRef == null || playerRef.isBlank()) {
            return Optional.empty();
        }
        String ref = playerRef.trim();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            if (online.getGameProfile().getName().equalsIgnoreCase(ref)) {
                return Optional.of(online.getUUID());
            }
        }
        try {
            return Optional.of(UUID.fromString(ref));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
