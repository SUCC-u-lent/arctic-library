//Human Made, AI Edited (11 created, 0 deleted, 1 modified)
package com.arcticlibrary;

import com.arcticlibrary.ai.ArcticMemories;
import com.arcticlibrary.entity.ArcticEntities;
import com.arcticlibrary.inventory.ArcticScreenHandlers;
import com.arcticlibrary.network.ArcticNetworking;
import com.arcticlibrary.world.StayLoadedTickets;
import com.arcticlibrary.world.WorldUtils;
import net.fabricmc.api.ModInitializer;

import net.minecraft.util.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ArcticLibrary implements ModInitializer {
	public static final String MOD_ID = "arctic-library";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ArcticMemories.Register();
		ArcticEntities.Register();
		ArcticScreenHandlers.Register();
		ArcticNetworking.register();
		StayLoadedTickets.Register();
		WorldUtils.Register();
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
