//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.vehicle;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.*;

public class PlayerDismountState {
    private static final Set<UUID> bannedDismount = new HashSet<>();
    public static void preventDismount(PlayerEntity player) {
        bannedDismount.add(player.getUuid());
        if (player instanceof ServerPlayerEntity serverPlayer)
            new PreventDismountPacket(serverPlayer.getUuid(), true).send(serverPlayer);
    }
    public static void allowDismount(PlayerEntity player) {
        bannedDismount.remove(player.getUuid());
        if (player instanceof ServerPlayerEntity serverPlayer)
            new PreventDismountPacket(serverPlayer.getUuid(), false).send(serverPlayer);
    }

    public static boolean isDismountAllowed(UUID uuid) {
        return !bannedDismount.contains(uuid);
    }
}
