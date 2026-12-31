//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.mixin.vehicle;

import com.arcticlibrary.vehicle.ability.VehicleAbilityClient;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void arctic$vehicleAbilityKeys(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (VehicleAbilityClient.handleKey(key, action)) ci.cancel();
    }
}
