//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public interface TemptableEntity {
    default boolean canBeTempted() { return true; }
    default boolean canBeTemptedBy(Entity entity) { return true; }
    default ItemStack getTemptItem() { return ItemStack.EMPTY; }
    default boolean isTemptItem(ItemStack itemStack) { return !itemStack.isEmpty() && !this.getTemptItem().isEmpty() && itemStack.isOf(this.getTemptItem().getItem()); }
}
