package pnnh.mctradingpartners.shop;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

public final class SurvivalGate {
    private SurvivalGate() {
    }

    public static boolean allowed(ServerPlayer player) {
        return player != null && player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }
}
