//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.mixin.inventory;

import com.arcticlibrary.inventory.ContextAwareVehicleInventory;
import com.arcticlibrary.utils.EntityUtils;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin {

    @Inject(method = "closeHandledScreen", at=@At("TAIL"))
    private void onCloseHandledScreen(CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        Entity nearestEntity = EntityUtils.getNearestEntity(Entity.class, player.getPos(), player.getWorld(), e->e instanceof ContextAwareVehicleInventory v && v.isInventoryViewer(player));
        if (nearestEntity == null) return;
        var awareVehicleInventory = (Entity & ContextAwareVehicleInventory) nearestEntity;
        awareVehicleInventory.removeInventoryViewer(player);
    }
}
