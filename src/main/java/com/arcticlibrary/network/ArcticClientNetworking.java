//Human Made, AI Edited (16 created, 12 deleted, 12 modified)
package com.arcticlibrary.network;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import com.arcticlibrary.anger.AngerUpdatePacket;
import com.arcticlibrary.animation.AnimationPacket;
import com.arcticlibrary.camera.CameraOverridePacket;
import com.arcticlibrary.camera.ForcedPerspectivePacket;
import com.arcticlibrary.physics.JiggleImpulsePacket;
import com.arcticlibrary.vehicle.PassengerControlPacket;
import com.arcticlibrary.vehicle.PassengerSeatPacket;
import com.arcticlibrary.vehicle.PreventDismountPacket;
import com.arcticlibrary.vehicle.ability.VehicleAbilityCooldownPacket;
import com.arcticlibrary.telegraph.ShapesClient;
import com.arcticlibrary.sound.LoopsClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class ArcticClientNetworking {
	public static void register() {
		registerClientEntityTasks();
		registerClientTickets();
	}

	private static void registerClientTickets() {
		ClientPlayNetworking.registerGlobalReceiver(PreventDismountPacket.ID, PreventDismountPacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(AnimationPacket.ID, AnimationPacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(JiggleImpulsePacket.ID, JiggleImpulsePacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(AngerUpdatePacket.ID, AngerUpdatePacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(PassengerSeatPacket.ID, PassengerSeatPacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(PassengerControlPacket.ID, PassengerControlPacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(CameraOverridePacket.ID, CameraOverridePacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(ForcedPerspectivePacket.ID, ForcedPerspectivePacket::onGlobalPacketReceived);
		ClientPlayNetworking.registerGlobalReceiver(VehicleAbilityCooldownPacket.ID, VehicleAbilityCooldownPacket::onGlobalPacketReceived);
		if (FabricLoader.getInstance().isModLoaded("veil")) ShapesClient.init(); // They're drawn with Veil.
		LoopsClient.init();
	}

	private static void registerClientEntityTasks() {
		ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			List<ClientEntityManipulationTask> tasks = new ArrayList<>();

			while (!clientTasks.isEmpty())
				tasks.add(clientTasks.poll());

			for (ClientEntityManipulationTask task : tasks) {
				if (task.predicate.test(entity))
					task.consumer.accept(entity);
				else
					clientTasks.add(task);
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clientTasks.clear());
	}

	private static final ConcurrentLinkedQueue<ClientEntityManipulationTask>
		clientTasks = new ConcurrentLinkedQueue<>();

	public static void addClientEntityManipulationTask(
		@Nullable ClientWorld world,
		Predicate<Entity> predicate,
		Consumer<Entity> consumer
	) {
		if (world != null) {
			for (Entity entity : world.getEntities()) {
				if (!predicate.test(entity)) continue;
				consumer.accept(entity);
				return;
			}
		}
		clientTasks.add(new ClientEntityManipulationTask(predicate, consumer)); // Not loaded yet, so it waits for that.
	}

	private record ClientEntityManipulationTask(
		Predicate<Entity> predicate,
		Consumer<Entity> consumer
	) {}
}