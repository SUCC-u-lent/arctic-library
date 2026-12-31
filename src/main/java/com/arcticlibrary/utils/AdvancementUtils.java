//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.utils;

import net.minecraft.advancement.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.List;

public class AdvancementUtils {
	public static void grantAchievement(ServerPlayerEntity serverPlayerEntity, Identifier identifier)
	{
		MinecraftServer server = serverPlayerEntity.getServer();
		if (server == null) return;
		AdvancementEntry advancement = server.getAdvancementLoader()
			.get(identifier);
		if (advancement == null) return;
		AdvancementProgress progress = serverPlayerEntity.getAdvancementTracker().getProgress(advancement);
		List<String> unobtainedCriteria = (List<String>) progress.getUnobtainedCriteria();
		unobtainedCriteria.forEach(criteria->serverPlayerEntity.getAdvancementTracker().grantCriterion(advancement,criteria));
	}
	public static boolean hasAchievement(ServerPlayerEntity serverPlayerEntity, Identifier identifier)
	{
		MinecraftServer server = serverPlayerEntity.getServer();
		if (server == null) return false;
		AdvancementEntry advancement = server.getAdvancementLoader()
				.get(identifier);
		if (advancement == null) return false;
		AdvancementProgress progress = serverPlayerEntity.getAdvancementTracker().getProgress(advancement);
		List<String> unobtainedCriteria = (List<String>) progress.getUnobtainedCriteria();
		return unobtainedCriteria.isEmpty();
	}
	public static boolean hasAchievement(MinecraftServer server, Identifier identifier)
	{
		if (server == null) return false;
		AdvancementEntry advancement = server.getAdvancementLoader()
				.get(identifier);
		if (advancement == null) return false;
        List<ServerPlayerEntity> playerList = server.getPlayerManager().getPlayerList();
		return playerList.stream()
				.anyMatch(player->{
					AdvancementProgress progress = player.getAdvancementTracker().getProgress(advancement);
					List<String> unobtainedCriteria = (List<String>) progress.getUnobtainedCriteria();
					return unobtainedCriteria.isEmpty();
				});
	}
}