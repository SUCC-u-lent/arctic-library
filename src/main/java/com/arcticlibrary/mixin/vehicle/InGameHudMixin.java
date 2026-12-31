//Human Made, AI Edited (0 created, 0 deleted, 5 modified)
package com.arcticlibrary.mixin.vehicle;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.arcticlibrary.vehicle.ability.VehicleAbilityClient;
import com.arcticlibrary.entity.ShootingEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void arctic$replaceHotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (VehicleAbilityClient.getCurrentVehicle(client) == null) return;
        ci.cancel();
        VehicleAbilityClient.render(context, client);
    }

    /** Keeps the crosshair in third person while riding something that can shoot. */
    @WrapOperation(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/Perspective;isFirstPerson()Z"))
    private boolean arctic$showCrosshair(Perspective perspective, Operation<Boolean> original) {
        return original.call(perspective)
                || (perspective == Perspective.THIRD_PERSON_BACK && VehicleAbilityClient.getCurrentVehicle(MinecraftClient.getInstance()) instanceof ShootingEntity);
    }
}
