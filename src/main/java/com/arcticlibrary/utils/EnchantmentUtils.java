//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.utils;

import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.*;

public class EnchantmentUtils {
    public static void enchant(WorldAccess world, ItemStack itemStack, RegistryKey<Enchantment> enchantmentRegistryKey, int level) {
        RegistryEntry<Enchantment> knockback = world
                .getRegistryManager()
                .get(RegistryKeys.ENCHANTMENT)
                .getEntry(enchantmentRegistryKey)
                .orElseThrow();

        EnchantmentHelper.apply(itemStack, builder -> builder.add(knockback, level));
    }
    public static ItemEnchantmentsComponent getEnchant(WorldAccess world, RegistryKey<Enchantment> enchantmentRegistryKey, int level) {
        RegistryEntry<Enchantment> knockback = world
                .getRegistryManager()
                .get(RegistryKeys.ENCHANTMENT)
                .getEntry(enchantmentRegistryKey)
                .orElseThrow();
        ItemEnchantmentsComponent.Builder b = new ItemEnchantmentsComponent.Builder(ItemEnchantmentsComponent.DEFAULT);
        b.add(knockback, level);
        return b.build();
    }
    public static void addEnchantsToBuilder(WorldAccess world, ItemEnchantmentsComponent.Builder builder, RegistryKey<Enchantment> enchantmentRegistryKey, int level) {
        RegistryEntry<Enchantment> knockback = world
                .getRegistryManager()
                .get(RegistryKeys.ENCHANTMENT)
                .getEntry(enchantmentRegistryKey)
                .orElseThrow();
        builder.add(knockback, level);
    }
}
