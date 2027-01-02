//Human Made, AI Edited (14 created, 2 deleted, 7 modified)
package com.arcticlibrary.network;

import com.arcticlibrary.anger.AngerUpdatePacket;
import com.arcticlibrary.animation.AnimationPacket;
import com.arcticlibrary.camera.CameraOverridePacket;
import com.arcticlibrary.camera.ForcedPerspectivePacket;
import com.arcticlibrary.physics.JiggleImpulsePacket;
import com.arcticlibrary.vehicle.PassengerControlPacket;
import com.arcticlibrary.vehicle.PassengerSeatPacket;
import com.arcticlibrary.vehicle.PreventDismountPacket;
import com.arcticlibrary.inventory.ScrollInventoryPacket;
import com.arcticlibrary.vehicle.ability.VehicleAbilityCooldownPacket;
import com.arcticlibrary.vehicle.ability.VehicleAbilityPacket;
import com.arcticlibrary.telegraph.Shapes;
import com.arcticlibrary.sound.Loops;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ArcticNetworking {
	public static void register() {
		VehicleAbilityPacket.register();
		VehicleAbilityCooldownPacket.register();
		ScrollInventoryPacket.register();
		Shapes.registerPayload();
		Loops.registerPayload();
		PayloadTypeRegistry.playS2C().register(AnimationPacket.ID, AnimationPacket.CODEC);
		PayloadTypeRegistry.playS2C().register(PreventDismountPacket.ID, PreventDismountPacket.CODEC);
		PayloadTypeRegistry.playS2C().register(JiggleImpulsePacket.ID, JiggleImpulsePacket.CODEC);
		PayloadTypeRegistry.playS2C().register(AngerUpdatePacket.ID, AngerUpdatePacket.CODEC);
		PayloadTypeRegistry.playS2C().register(PassengerSeatPacket.ID, PassengerSeatPacket.CODEC);
		PayloadTypeRegistry.playS2C().register(PassengerControlPacket.ID, PassengerControlPacket.CODEC);
		PayloadTypeRegistry.playS2C().register(CameraOverridePacket.ID, CameraOverridePacket.CODEC);
		PayloadTypeRegistry.playS2C().register(ForcedPerspectivePacket.ID, ForcedPerspectivePacket.CODEC);
//		ServerPlayNetworking.registerGlobalReceiver(
//			C2SVisibleEntitiesPacket.ID,
//			C2SVisibleEntitiesPacket::recieve
//		);
	}
}