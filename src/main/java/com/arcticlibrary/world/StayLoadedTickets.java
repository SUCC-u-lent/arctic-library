//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.world;

import com.arcticlibrary.utils.EntityUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import java.util.*;

public class StayLoadedTickets {
	private static final Map<RegistryKey<World>, Map<UUID, ChunkPos>> TICKETS = new HashMap<>();
	private static final Map<RegistryKey<World>, List<LivingEntity>> ENTITY_CACHE = new HashMap<>();

	public static void Register() {
		ServerTickEvents.START_WORLD_TICK.register(world -> {
			RegistryKey<World> key = world.getRegistryKey();

			// Rescan every 25 ticks. Uses THIS world's time, so each dimension has its own timer.
			if (world.getTime() % 25 == 0) {
				ENTITY_CACHE.put(key, EntityUtils.getEntities(
						LivingEntity.class, world, e -> e instanceof StayLoadedEntity));
			}

			Map<UUID, ChunkPos> posMap = TICKETS.computeIfAbsent(key, k -> new HashMap<>());
			ServerChunkManager chunkManager = world.getChunkManager();

			for (LivingEntity entity : ENTITY_CACHE.getOrDefault(key, List.of())) {
				if (entity.isRemoved()) continue; // the unload event below cleans up its ticket

				StayLoadedEntity stay = (StayLoadedEntity) entity;
				ChunkPos lastPos = posMap.get(entity.getUuid());
				ChunkPos pos = entity.getChunkPos();

				// Told to stop? Drop the ticket.
				if (!stay.shouldKeepTicking()) {
					if (lastPos != null) {
						chunkManager.removeTicket(stay.getChunkTicketType(), lastPos, stay.chunkLoadRadius(), lastPos);
						posMap.remove(entity.getUuid());
					}
					continue;
				}

				// Moved to a new chunk? Drop the old ticket.
				if (lastPos != null && !lastPos.equals(pos)) {
					chunkManager.removeTicket(stay.getChunkTicketType(), lastPos, stay.chunkLoadRadius(), lastPos);
				}

				// Add/refresh EVERY tick. If the ticket type expires (like ENDER_PEARL does),
				// adding it only once means it silently runs out.
				chunkManager.addTicket(stay.getChunkTicketType(), pos, stay.chunkLoadRadius(), pos);
				posMap.put(entity.getUuid(), pos);
			}
		});

		// Entity died or was removed: always release its ticket so it can't leak.
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
			if (!(entity instanceof StayLoadedEntity stay)) return;
			Map<UUID, ChunkPos> posMap = TICKETS.get(world.getRegistryKey());
			if (posMap == null) return;
			ChunkPos last = posMap.remove(entity.getUuid());
			if (last != null) {
				world.getChunkManager().removeTicket(stay.getChunkTicketType(), last, stay.chunkLoadRadius(), last);
			}
		});
	}
}