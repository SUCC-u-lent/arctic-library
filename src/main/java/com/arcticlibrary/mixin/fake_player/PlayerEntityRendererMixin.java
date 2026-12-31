//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.mixin.fake_player;

import com.arcticlibrary.fake_player.*;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {

    public PlayerEntityRendererMixin(EntityRendererFactory.Context ctx, PlayerEntityModel<AbstractClientPlayerEntity> model, float shadowRadius) {
        super(ctx, model, shadowRadius);
    }

    @Inject(method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At("HEAD"),cancellable = true)
    private void overrideRender(AbstractClientPlayerEntity abstractClientPlayerEntity, float f, float g, MatrixStack matrixStack, VertexConsumerProvider vertexConsumerProvider, int i, CallbackInfo ci) {
        if (FakePlayerPose.isPosing(abstractClientPlayerEntity)) return; // This is the fake player being drawn.
        if (!((EntityRenderDispatcherAccessor) this.dispatcher).arctic$isRenderingShadows()) return; // Drawn in a menu.
        if (!(abstractClientPlayerEntity.getVehicle() instanceof FakeablePlayerConnector fpc) || !fpc.hideRider(abstractClientPlayerEntity)) return;
        if (!fpc.getRidersToFake().contains(abstractClientPlayerEntity)) return; // Nothing would replace them.
        // Only the body gets replaced, the name still has to be drawn.
        if (this.hasLabel(abstractClientPlayerEntity)) this.renderLabelIfPresent(abstractClientPlayerEntity, abstractClientPlayerEntity.getDisplayName(), matrixStack, vertexConsumerProvider, i, g);
        ci.cancel();
    }

    /** The fake player is already placed and rotated by its seat. */
    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFFF)V",at=@At("HEAD"),cancellable = true)
    private void overrideSetupTransforms(AbstractClientPlayerEntity abstractClientPlayerEntity, MatrixStack matrixStack, float animationProgress, float bodyYaw, float tickDelta, float scale, CallbackInfo ci) {
        if (!FakePlayerPose.isPosing(abstractClientPlayerEntity)) return;
        if (this.isShaking(abstractClientPlayerEntity)) matrixStack.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees((float) (Math.cos(abstractClientPlayerEntity.age * 3.25) * Math.PI * 0.4)));
        if (shouldFlipUpsideDown(abstractClientPlayerEntity)) {
            matrixStack.translate(0, (abstractClientPlayerEntity.getHeight() + 0.1f) / scale, 0);
            matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180));
        }
        ci.cancel();
    }

    /** Already drawn at the real player's position. */
    @Inject(method = "renderLabelIfPresent(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",at=@At("HEAD"),cancellable = true)
    private void overrideRenderLabel(AbstractClientPlayerEntity abstractClientPlayerEntity, Text text, MatrixStack matrixStack, VertexConsumerProvider vertexConsumerProvider, int i, float f, CallbackInfo ci) {
        if (FakePlayerPose.isPosing(abstractClientPlayerEntity)) ci.cancel();
    }
}
