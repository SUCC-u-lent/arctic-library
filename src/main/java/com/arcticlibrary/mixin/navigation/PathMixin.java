//Human Made, AI Edited (0 created, 0 deleted, 6 modified)
package com.arcticlibrary.mixin.navigation;

import com.arcticlibrary.navigation.hpa.*;
import com.arcticlibrary.navigation.scaled.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Path.class)
public abstract class PathMixin {

    @Inject(
        method = "getNodePosition(Lnet/minecraft/entity/Entity;I)Lnet/minecraft/util/math/Vec3d;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void arctic$centerNode(
        Entity entity,
        int index,
        CallbackInfoReturnable<Vec3d> cir
    ) {
        // Only for the custom navigations. Vanilla ones check from the node's corner, centering those pushes wide mobs into walls.
        if (!(entity instanceof MobEntity mob) || !arctic$usesCenteredNodes(mob.getNavigation())) return;
        Path path = (Path) (Object) this;
        PathNode node = path.getNode(index);

        Vec3d original = cir.getReturnValue();

        cir.setReturnValue(new Vec3d(
            node.x + 0.5,
            original.y,
            node.z + 0.5
        ));
    }

    @Unique
    private static boolean arctic$usesCenteredNodes(EntityNavigation navigation) {
        return navigation instanceof ScaledNavigation
                || navigation instanceof ScaledBirdNavigation
                || navigation instanceof HpaNavigation
                || navigation instanceof HpaBirdNavigation;
    }
}
