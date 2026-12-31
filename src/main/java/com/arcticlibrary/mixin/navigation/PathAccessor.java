//Human Made, AI Edited (0 created, 0 deleted, 2 modified)
package com.arcticlibrary.mixin.navigation;

import net.minecraft.entity.ai.pathing.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(Path.class)
public interface PathAccessor {
    @Accessor("nodes")
    List<PathNode> arctic$getNodes();
}
