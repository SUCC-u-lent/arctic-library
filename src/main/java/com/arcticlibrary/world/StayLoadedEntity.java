//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.world;

import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.util.Unit;
import net.minecraft.util.math.ChunkPos;

public interface StayLoadedEntity {
	ChunkTicketType<ChunkPos> getChunkTicketType();
	default boolean shouldKeepTicking() { return true; }
	default int chunkLoadRadius() { return 2; }
}