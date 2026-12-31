//Human Made, AI Edited (4 created, 17 deleted, 3 modified)
package com.arcticlibrary.ai;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import com.google.gson.JsonArray;
import com.mojang.datafixers.util.Unit;
import com.mojang.serialization.Codec;
import com.mojang.text2speech.OperatingSystem;
import net.minecraft.entity.ai.brain.*;
import net.minecraft.util.math.BlockPos;

import java.util.*;
import java.util.function.Supplier;

@SuppressWarnings({"OptionalUsedAsFieldOrParameterType", "UnstableApiUsage"})
public class ArcticMemories {
    public static final Supplier<MemoryModuleType<ArrayList<WalkTarget>>> MOVE_PATH = register("move_path");
    public static final Supplier<MemoryModuleType<Unit>> STATE_COOLDOWN = register("state_cooldown");
    public static final Supplier<MemoryModuleType<Unit>> FIREBALL_COOLDOWN = register("fireball_cooldown");
    public static final Supplier<MemoryModuleType<Unit>> GRAB_COOLDOWN = register("grab_cooldown");
    public static final Supplier<MemoryModuleType<Unit>> HOLD_DURATION = register("hold_duration");

    public static void Register() {}
    private static <T> Supplier<MemoryModuleType<T>> register(String id) {
        return register(id, Optional.empty());
    }
    private static <T> Supplier<MemoryModuleType<T>> register(String id, Optional<Codec<T>> codec) {
        MemoryModuleType<T> type = Registry.register(Registries.MEMORY_MODULE_TYPE, ArcticLibrary.id(id), new MemoryModuleType<>(codec));
        return ()->type;
    }
}
