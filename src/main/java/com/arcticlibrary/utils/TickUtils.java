//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.utils;

import net.minecraft.world.World;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class TickUtils {
	private static final ExecutorService CONCURRENT_SERVICE = Executors.newFixedThreadPool(5);
	public static float chancePerSecond(float chance)
	{
		return chance / 20;
		// e.g 50 / 20 = 2.5% chance per tick
		// or 0.1 / 20 = 0.5% chance per tick
	}

	/** Minecraft isn't concurrent safe, which is why the world is provided to allow invoking stuff on the main thread. */
	public static CompletableFuture<Void> runConcurrent(World world, Consumer<World> worldConsumer) {
	    return CompletableFuture.runAsync(()->{
			worldConsumer.accept(world);
		}, CONCURRENT_SERVICE);
	}
}