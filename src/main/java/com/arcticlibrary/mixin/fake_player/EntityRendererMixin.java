//Human Made, AI Edited (3 created, 1 deleted, 7 modified)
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
        if (!(entity instanceof GeoModelProvider provider)) return;
        model = provider.getModel();
        AtomicReference<Float> scale = new AtomicReference<>(1f);
        if (entity instanceof LivingEntity le) scale.set(le.getScale());
        List<DebugBox> boxes = new ArrayList<>();
        matrices.push();
        List<GeoBone> bones = GeoModelUtils.flattenModelBones(model);
        bones.forEach(b->{
            if (GeoModelUtils.isHidden(b)) return;
            float angle = GeoModelUtils.isPartOfHead(model, b) ? entity.getHeadYaw() : entity.getBodyYaw();
            GlobalGeoBone.RotatedBox bounds = GeoModelUtils.getBoneBounds(angle, b, GeoModelUtils.getParentPath(model, b), entity)
                            .largestBounds();
            boxes.add(new DebugBox(b, bounds.unrotatedBox(), 1, 0, 0, 1));
        });
        provider.editDebugBoxes(boxes);
        boxes.forEach(b->WorldRenderer.drawBox(matrices,vertexConsumers.getBuffer(RenderLayer.getLines()),b.box(),b.red(),b.green(),b.blue(),b.alpha()));
        matrices.pop();
    }
}
