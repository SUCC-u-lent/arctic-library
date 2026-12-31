//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.camera;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.player.PlayerEntity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.*;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Hides the entity head when the client is in first person */
public class HideFirstPersonHead<E extends Entity & GeoAnimatable> extends GeoRenderLayer<E> {
    BiPredicate<E,PlayerEntity> condition = (e,p) -> e instanceof Tameable t && t.getOwnerUuid() != null;
    public HideFirstPersonHead(GeoRenderer<E> entityRendererIn) {
        super(entityRendererIn);
    }
    public HideFirstPersonHead(GeoRenderer<E> entityRendererIn, BiPredicate<E,PlayerEntity> entityPredicate) {
        super(entityRendererIn);
        this.condition = entityPredicate;
    }

    @Override
    public void render(MatrixStack poseStack, E animatable, BakedGeoModel bakedModel, @Nullable RenderLayer renderType, VertexConsumerProvider bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client == null ? null : client.player;
        Perspective perspective = client == null ? Perspective.THIRD_PERSON_BACK : client.options.getPerspective();
        bakedModel.getBone("head").ifPresent(headBone -> {
            boolean hideHead = perspective.isFirstPerson();
            if (player == null || !animatable.hasPassenger(player) || !condition.test(animatable, player)) hideHead = false;
            headBone.setHidden(hideHead);
            headBone.setChildrenHidden(hideHead);
        });

        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
    }
}
