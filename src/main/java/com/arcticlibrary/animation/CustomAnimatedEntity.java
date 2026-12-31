//Human Made, AI Edited (0 created, 1 deleted, 5 modified)
package com.arcticlibrary.animation;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;

public interface CustomAnimatedEntity {
    default void onAnimationReceived(AnimationKey key, boolean fromServer){}
    default void sendAnimation(int key) { __sendAnimation(AnimationKey.from(key)); }
    default void sendAnimation(String term) { __sendAnimation(AnimationKey.from(term)); }
    private void __sendAnimation(AnimationKey key) {
        if (!(this instanceof LivingEntity livingEntity)) {
            ArcticLibrary.LOGGER.warn("Attempt to send animation packet from a non living entity");
            onAnimationReceived(key,false);
            return;
        }
        if (!(livingEntity.getWorld() instanceof ServerWorld serverWorld)) {
            ArcticLibrary.LOGGER.warn("Attempt to send animation packet from client side.");
            onAnimationReceived(key,false);
            return;
        }
        AnimationPacket animationPacket = new AnimationPacket(livingEntity.getUuid(),key);
        animationPacket.sendToWorld(serverWorld);
        onAnimationReceived(key,true);
    }
}
