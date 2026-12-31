//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.inventory;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;

public class ArcticScreenHandlers {
	public static final ScreenHandlerType<ScrollableInventoryHandler> SCROLLABLE_INVENTORY = Registry.register(
		Registries.SCREEN_HANDLER,
		ArcticLibrary.id("scrollable_inventory"),
		new ScreenHandlerType<>(ScrollableInventoryHandler::new, FeatureFlags.VANILLA_FEATURES)
	);

	public static void Register() {}
}
