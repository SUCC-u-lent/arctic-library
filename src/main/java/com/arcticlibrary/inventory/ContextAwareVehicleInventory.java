//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.inventory;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.entity.vehicle.VehicleInventory;
import net.minecraft.screen.ScreenHandler;
import org.jetbrains.annotations.*;

import java.util.Collection;

/** This system ensures that this entity remains aware of its inventories. */
public interface ContextAwareVehicleInventory extends VehicleInventory {
    @Override
    @Nullable default ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        if (!player.getWorld().isClient) this.addInventoryViewer(player);
        return null;
    }
    void addInventoryViewer(@NotNull PlayerEntity player);
    void removeInventoryViewer(@NotNull PlayerEntity player);
    boolean isInventoryViewer(@NotNull PlayerEntity player);
    Collection<PlayerEntity> getInventoryViewers();
}
