//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.mixin.fake_player;

import com.arcticlibrary.model.GeoModelProvider;
import com.arcticlibrary.model.*;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.math.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Mixin(EntityRenderDispatcher.class)
public class EntityRendererMixin {
    @Inject(method = "render",at= @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;renderHitbox(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/entity/Entity;FFFF)V",shift = At.Shift.AFTER))
    private static <E extends Entity> void render(E entity, double x, double y, double z, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci){
        BakedGeoModel model;
        if (entity instanceof GeoModelProvider provider) {
            model = provider.getModel();
        } else return;
        AtomicReference<Float> scale = new AtomicReference<>(1f);
        if (entity instanceof LivingEntity le) scale.set(le.getScale());
        matrices.push();
        List<GeoBone> bones = GeoModelUtils.flattenModelBones(model);
        bones.forEach(b->{
            if (b.isHidden()) return;
            float angle = GeoModelUtils.isPartOfHead(model, b) ? entity.getHeadYaw() : entity.getBodyYaw();
            GlobalGeoBone.RotatedBox bounds = GeoModelUtils.getBoneBounds(angle, b, GeoModelUtils.getParentPath(model, b), entity)
                            .largestBounds();
            WorldRenderer.drawBox(matrices,vertexConsumers.getBuffer(RenderLayer.getLines()),bounds.unrotatedBox(),1,0,0,1);
        });
        matrices.pop();
    }
}
