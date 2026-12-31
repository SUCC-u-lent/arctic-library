//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.model;

import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

import java.util.function.Function;

public class GlowingRenderLayer<T extends Entity & GeoAnimatable> extends GeoRenderLayer<T> {
    final Function<T, Identifier> identifierFunction;
    public GlowingRenderLayer(GeoRenderer<T> entityRendererIn) {
        this(entityRendererIn, (animatable)-> {
            Identifier entityId = Registries.ENTITY_TYPE.getId(animatable.getType());
            return Identifier.of(entityId.getNamespace(), "textures/entity/"+entityId.getPath()+"_emissive.png");
        });
    }
    public GlowingRenderLayer(GeoRenderer<T> entityRendererIn, Function<T,Identifier> identifierFunction) {
        super(entityRendererIn);
        this.identifierFunction = identifierFunction;
    }

    protected float getBrightness(T animatable) {
        return 1;
    }

    private Identifier getTexture(T animatable) {
        return this.identifierFunction.apply(animatable);
    }

    @Override
    public void render(MatrixStack poseStack, T animatable, BakedGeoModel bakedModel, @Nullable RenderLayer renderType, VertexConsumerProvider bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
        RenderLayer eyes = RenderLayer.getEyes(getTexture(animatable));
        float brightness = Math.clamp(getBrightness(animatable), 0, 1);
        Color color = getRenderer().getRenderColor(animatable,partialTick,packedLight);
        int argb = Color.ofARGB(
                color.getAlpha(),
                (int) (color.getRed() * brightness),
                (int) (color.getGreen() * brightness),
                (int) (color.getBlue() * brightness)
        ).argbInt();
        this.renderer.reRender(
                bakedModel,
                poseStack,
                bufferSource,
                animatable,
                eyes,
                bufferSource.getBuffer(eyes),
                partialTick,
                LightmapTextureManager.MAX_SKY_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV,
                argb
        );
    }
}
