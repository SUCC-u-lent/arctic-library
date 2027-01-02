//Human Made, AI Edited (1 created, 0 deleted, 7 modified)
package com.arcticlibrary.physics;
import com.arcticlibrary.wall_walking.WallTilt;
import com.arcticlibrary.mixin.entity.EntityInvoker;
import com.arcticlibrary.utils.RotationUtils;
import net.minecraft.entity.*;
import net.minecraft.nbt.*;
import net.minecraft.util.math.*;
import org.jetbrains.annotations.Nullable;
import org.joml.*;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;

import java.lang.Math;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PartPhysics<E extends Entity & GeoAnimatable> {

	public record BoneConstraint(
			float minPitchDeg,
			float maxPitchDeg,
			float minYawDeg,
			float maxYawDeg,
			float minRollDeg,
			float maxRollDeg
	){}
	public record PhysicsSource(
			GeoBone part,
			boolean recursive,
			Float maxRange,                 // max swing angle in degrees
			BoneConstraint constraint,
        	float maxTurnDegPerSec,
			float turnSign,
			float moveSign,
			float inertia,
			float smoothing,
			@Nullable Vector3f lever,       // which way the part sticks out and how far (model space, in blocks), null = worked out from the bones
			float levelling                 // 0..1, how much it stays level instead of leaning along with the body
	) {
		/** Preserve the original radial-only limit for existing callers. */
		public PhysicsSource(GeoBone part, boolean recursive, Float maxRange,
				float maxTurnDegPerSec, float turnSign, float moveSign, float inertia, float smoothing) {
			this(part, recursive, maxRange, new BoneConstraint(-180f, 180f, -180f, 180f, -180f, 180f),
					maxTurnDegPerSec, turnSign, moveSign, inertia, smoothing, null, 0f);
		}

		/** Symmetric per-axis limits, retained for existing callers. */
		public PhysicsSource(GeoBone part, boolean recursive, Float maxRange,
				float maxPitchDeg, float maxYawDeg, float maxRollDeg,
				float maxTurnDegPerSec, float turnSign, float moveSign, float inertia, float smoothing) {
			this(part, recursive, maxRange,
					new BoneConstraint(-maxPitchDeg, maxPitchDeg, -maxYawDeg, maxYawDeg,
							-maxRollDeg, maxRollDeg),
					maxTurnDegPerSec, turnSign, moveSign, inertia, smoothing, null, 0f);
		}
	}

	public record PhysicsSetting(
			PhysicsSource[] sources,
			Type type,
			double resistance, // 0..1, how hard the bone tries to stay in place
			double dampening  // 0..1, how fast the swinging dies down
	) {
		public static PhysicsSetting forBust(GeoBone geoBone, boolean recursive) {
			// Pitch + is up. It spins around the middle of the cube, so any more than this and you can tell it's a box.
			return forBust(geoBone, recursive, new BoneConstraint(-13f, 8f, 0f, 0f, 0f, 0f));
		}

		/** Create bust physics with a custom asymmetric constraint in local degrees. */
		public static PhysicsSetting forBust(GeoBone geoBone, boolean recursive, BoneConstraint constraint) {
			return createBustSetting(geoBone, recursive, constraint);
		}

		/** Create bust physics with symmetric local pitch, yaw, and roll limits. */
		public static PhysicsSetting forBust(GeoBone geoBone, boolean recursive,
		                                     float maxPitchDeg, float maxYawDeg, float maxRollDeg) {
			return forBust(geoBone, recursive, new BoneConstraint(-maxPitchDeg, maxPitchDeg,
					-maxYawDeg, maxYawDeg, -maxRollDeg, maxRollDeg));
		}

		private static PhysicsSetting createBustSetting(GeoBone geoBone, boolean recursive,
		                                                BoneConstraint constraint) {
			return new PhysicsSetting(
					new PhysicsSource[]{
							new PhysicsSource(
									geoBone,
									recursive,
									45f,
									constraint,
									200f, // maxTurnDegPerSec
									1f,   // turnSign
									1f,   // moveSign
									0.5f, // inertia
									32,   // smoothing
									// Has to be set, the child bone is slightly behind it so it would end up pointing into the body.
									new Vector3f(0f, 0f, -0.5f),
									0.2f  // levelling
							)
					},
					Type.SWING_BACK,
					0.9,
					0.5
			);
		}

		public static PhysicsSetting forEar(GeoBone geoBone) {
			return new PhysicsSetting(
					new PhysicsSource[]{
							new PhysicsSource(
									geoBone,
									false,
									45f,
									new BoneConstraint(-5f, 25f, 0f, 0f, 0f, 0f),
									200f,
									1f,
									-1f,
									0.5f,
									32,
									null,
									0f
							)
					},
					Type.SWING_BACK,
					0.5,
					0.5
			);
		}

		public static PhysicsSetting forTail(GeoBone geoBone) {
			return new PhysicsSetting(
					new PhysicsSource[]{
							new PhysicsSource(
									geoBone,
									true,
									25f, // per bone, so this adds up along the tail
									200f,
									1f,
									1f,
									0.15f,
									120
							)
					},
					Type.LOOSE,
					0.5,
					0.5
			);
		}
	}

	public enum Type {
		/**
		 * Springs back and overshoots (bouncy).
		 */
		JIGGLE,
		/**
		 * Springs back smoothly, no overshoot.
		 */
		SWING_BACK,
		/**
		 * Swings freely and hangs down.
		 */
		CLOTH,
		/**
		 * Like cloth. (World collision is NOT implemented yet.)
		 */
		LOOSE
	}
	/** Everything we remember about one bone. */
	private static class BoneState {
		boolean tracking = false;
		boolean initialised = false;

		final Vector3d tip = new Vector3d();
		final Vector3d tipVel = new Vector3d();
		final Vector3d lastPivot = new Vector3d();
		long stamp = -1; // which frame this bone was last simulated in

		/** Direction + length (in blocks) from the bone's pivot to its tip, in the bone's own space. */
		final Vector3f restDir;
		/** Same but in model space, while the model stands up straight. */
		final Vector3f uprightDir;

		/** The physics rotation we add on top of the animation. */
		final Quaternionf offset = new Quaternionf();

		// So we can tell if the animation overwrote our rotation this frame or not.
		final Vector3f animRot = new Vector3f();
		final Vector3f writtenRot = new Vector3f();
		boolean hasWritten = false;

		private BoneState(boolean tracking,
		                 boolean initialised,
		                 Vector3d tip,
		                 Vector3d tipVel,
		                 Vector3d lastPivot,
		                 long stamp,
		                 Vector3d restDir,
		                 Quaternionf offset,
		                 Vector3d animRot,
		                 Vector3d writtenRot,
		                 boolean hasWritten) {
			this.tracking = tracking;
			this.initialised = initialised;
			this.tip.set(tip);
			this.tipVel.set(tipVel);
			this.lastPivot.set(lastPivot);
			this.stamp = stamp;
			this.restDir = new Vector3f((float) restDir.x, (float) restDir.y, (float) restDir.z);
			this.uprightDir = new Vector3f(this.restDir);
			this.offset.set(offset);
			this.animRot.set(animRot);
			this.writtenRot.set(writtenRot);
			this.hasWritten = hasWritten;
		}
		public static Vector3d readPosition(NbtCompound compound) {
			return new Vector3d(
					compound.getDouble("x"),
					compound.getDouble("y"),
					compound.getDouble("z")
			);
		}
		public static Quaternionf readQuaternion(NbtCompound compound) {
			return new Quaternionf(
					compound.getDouble("x"),
					compound.getDouble("y"),
					compound.getDouble("z"),
					compound.getDouble("w")
			);
		}

		public static <T extends Vector3dc> NbtCompound writePosition(T position) {
			NbtCompound compound = new NbtCompound();
			compound.putDouble("x", position.x());
			compound.putDouble("y", position.y());
			compound.putDouble("z", position.z());
			return compound;
		}
		public static <T extends Vector3f> NbtCompound writePosition(T position) {
			NbtCompound compound = new NbtCompound();
			compound.putDouble("x", position.x());
			compound.putDouble("y", position.y());
			compound.putDouble("z", position.z());
			return compound;
		}
		public static <T extends Quaternionfc> NbtCompound writeQuaternion(T position) {
			NbtCompound compound = new NbtCompound();
			compound.putDouble("x", position.x());
			compound.putDouble("y", position.y());
			compound.putDouble("z", position.z());
			compound.putDouble("w", position.w());
			return compound;
		}

		BoneState(GeoBone bone, @Nullable Vector3f lever) {
			// GeoBone rotations are reset from the initial snapshot before animation
			// runs. Keep that authored pose as the baseline so physics can never
			// accidentally start from an identity rotation when first attached.
			if (bone.getInitialSnapshot() != null) {
				GeoBone initialBone = bone.getInitialSnapshot().getBone();
				this.animRot.set(initialBone.getRotX(), initialBone.getRotY(), initialBone.getRotZ());
			}
			List<GeoBone> kids = bone.getChildBones();
			if (lever != null) {
				this.restDir = new Vector3f(lever);
			} else if (!kids.isEmpty()) {
				GeoBone kid = kids.get(0);
				// pivots are in pixels, the world matrices are in blocks -> /16
				this.restDir = new Vector3f(
						kid.getPivotX() - bone.getPivotX(),
						kid.getPivotY() - bone.getPivotY(),
						kid.getPivotZ() - bone.getPivotZ()
				).div(16f);
			} else if (bone.getParent() != null) {
				// Last bone in a chain (e.g. tail tip): keep pointing the same way as the bone before it
				GeoBone parent = bone.getParent();
				this.restDir = new Vector3f(
						bone.getPivotX() - parent.getPivotX(),
						bone.getPivotY() - parent.getPivotY(),
						bone.getPivotZ() - parent.getPivotZ()
				).div(16f);
			} else {
				this.restDir = new Vector3f(0f, -0.5f, 0f); // lone bone with no parent or child
			}
			if (this.restDir.lengthSquared() < 1e-6f) this.restDir.set(0f, -0.5f, 0f);
			// Very short bones jitter badly, so make the lever at least 0.3 blocks long
			if (kids.isEmpty() && this.restDir.length() < 0.3f) this.restDir.normalize(0.3f);

			this.uprightDir = new Vector3f(this.restDir);
			for (GeoBone b = bone; b != null; b = b.getParent()) {
				BoneSnapshot initial = b.getInitialSnapshot();
				if (initial != null) new Quaternionf().rotationZYX(initial.getRotZ(), initial.getRotY(), initial.getRotX()).transform(this.uprightDir);
			}
		}
	}

	private final PhysicsSetting[] physicsSettings;
	private final Map<String, BoneState> states = new HashMap<>();
	private final Map<String, List<Vec3d>> extraForces = new HashMap<>();
	private final Map<Integer, Long> lastTimes = new HashMap<>();
	private Vec3d lastEntityPos = null;
	private float lastYaw = 0;
	private long frameStamp = 0;

	public void applyJiggleForce(String name, Vec3d force) {
		this.extraForces.compute(name, (key, forces)->{
			if (forces == null) forces = new ArrayList<>();
			forces.add(force);
			return forces;
		});
	}

	public PartPhysics(PhysicsSetting[] settings) {
		this.physicsSettings = settings;
	}

	public void applyPhysics(E entity, float partialTick) {
		// smooth (per-frame) entity position, NOT the 20-per-second tick position
		Vec3d entityPos = entity.getLerpedPos(partialTick);
		// which way the model is turned in the world (same formula vanilla/GeckoLib use)
		float yawDeg = entity instanceof LivingEntity le
				? MathHelper.lerpAngleDegrees(partialTick, le.prevBodyYaw, le.bodyYaw)
				: MathHelper.lerpAngleDegrees(partialTick, entity.prevYaw, entity.getYaw());
		Quaternionf yawRot = new Quaternionf().rotationY((float) Math.toRadians(180.0 - yawDeg));
		WallTilt tilt = WallTilt.of(entity);
		if (tilt != null) yawRot.premul(tilt.getRotation(partialTick));
		frameStamp++;

		long now = System.nanoTime();
		Long prev = lastTimes.get(entity.getId());

		double dt = prev == null ? 0 : Math.min((now - prev) / 1.0e9, 0.05);

		if (prev != null && dt < 0.002) {
			dt = 0;
		} else {
			lastTimes.put(entity.getId(), now);
		}

		Vec3d moved = Vec3d.ZERO;
		float turned = 0f;

		if (lastEntityPos == null) {
			lastEntityPos = entityPos;
			lastYaw = yawDeg;
		} else if (dt > 0) {
			moved = entityPos.subtract(lastEntityPos);
			turned = MathHelper.wrapDegrees(yawDeg - lastYaw);

			lastEntityPos = entityPos;
			lastYaw = yawDeg;
		}

		// The bones are simulated in model space, which is smaller than the world for scaled up entities.
		// Not by the whole scale, else you can't see it move on the big ones.
		if (entity instanceof LivingEntity le) moved = moved.multiply(1.0 / Math.sqrt(Math.max(le.getScale(), 0.01)));
		// Teleported, or wasn't rendered for a while.
		if (moved.lengthSquared() > 4) moved = Vec3d.ZERO;

		// Everything is simulated relative to the model. The entity walking/turning only
		// shifts the tips the opposite way each frame, so they lag behind (inertia).


		for (PhysicsSetting setting : physicsSettings) {
			for (PhysicsSource source : setting.sources()) {
				List<GeoBone> bones = new ArrayList<>();
				collect(source.part(), source.recursive(), bones);
				for (GeoBone bone : bones) {
					simulate(entity, bone, setting, source, dt, entityPos, yawRot,
							moved, turned, entity.getId());
					// Bones are shared by every entity using the model. Without this GeckoLib thinks the rotation is
					// from an animation and doesn't reset it, so entities would keep adding onto eachothers physics.
					bone.resetStateChanges();
				}
			}
		}
	}

	/** The bone's rotation without its own physics. Includes the parents physics, as they've already been moved. */
	private static Quaternionf chainRotation(GeoBone bone, Vector3f ownAnim) {
		Quaternionf q = new Quaternionf()
				.rotationZYX(ownAnim.z, ownAnim.y, ownAnim.x);

		for (GeoBone p = bone.getParent(); p != null; p = p.getParent()) {
			q = new Quaternionf()
					.rotationZYX(p.getRotZ(), p.getRotY(), p.getRotX())
					.mul(q);
		}

		return q;
	}

	/** Where the bone's pivot is in model space, in blocks. */
	private static Vector3f modelSpacePivot(GeoBone bone) {
		Vector3f pos = new Vector3f(bone.getPivotX() - bone.getPosX(), bone.getPivotY() + bone.getPosY(), bone.getPivotZ() + bone.getPosZ());
		for (GeoBone p = bone.getParent(); p != null; p = p.getParent()) {
			pos.sub(p.getPivotX(), p.getPivotY(), p.getPivotZ())
					.mul(p.getScaleX(), p.getScaleY(), p.getScaleZ());
			new Quaternionf().rotationZYX(p.getRotZ(), p.getRotY(), p.getRotX()).transform(pos);
			pos.add(p.getPivotX() - p.getPosX(), p.getPivotY() + p.getPosY(), p.getPivotZ() + p.getPosZ());
		}
		return pos.div(16f);
	}

	private static void applyOffset(GeoBone bone, BoneState st) {
		Quaternionf finalRot = new Quaternionf()
				.rotationZYX(st.animRot.z, st.animRot.y, st.animRot.x)
				.mul(st.offset);
		Vector3f e = RotationUtils.getEulerAnglesZYX(finalRot);
		bone.setRotX(e.x);
		bone.setRotY(e.y);
		bone.setRotZ(e.z);
		st.writtenRot.set(e);
		st.hasWritten = true;
	}

	private void collect(GeoBone bone, boolean recursive, List<GeoBone> out) {
		out.add(bone);
		if (recursive) {
			for (GeoBone child : bone.getChildBones()) collect(child, true, out);
		}
	}

	private void simulate(
			E entity,
			GeoBone bone,
			PhysicsSetting setting,
			PhysicsSource source,
			double dt,
			Vec3d entityPos,
			Quaternionf yawRot,
			Vec3d moved,
			float turned,
			int entityId
	)
	{
		BoneState st = states.computeIfAbsent(entityId + ":" + bone.getName(), k -> new BoneState(bone, source.lever()));

		// --- 1. Animation rotation (before our physics) ---
		Vector3f current = new Vector3f(bone.getRotX(), bone.getRotY(), bone.getRotZ());
		if (st.hasWritten
				&& Math.abs(current.x - st.writtenRot.x) < 0.0001f
				&& Math.abs(current.y - st.writtenRot.y) < 0.0001f
				&& Math.abs(current.z - st.writtenRot.z) < 0.0001f) {
			current.set(st.animRot);
		} else {
			st.animRot.set(current);
		}
		
		Vector3d pivot;
		GeoBone par = bone.getParent();
		BoneState ps = par == null ? null : states.get(entityId + ":" + par.getName());
		if (ps != null && ps.stamp == frameStamp && par.getChildBones().get(0) == bone) {
			// Chain: this bone starts exactly where the previous bone's simulated tip is
			pivot = new Vector3d(ps.tip);
		} else {
			// Not using the bone's matrix, it's from last frame and could be from another entity.
			Vector3f modelPos = modelSpacePivot(bone);
			// (model space: no world position needed)
			pivot = new Vector3d(modelPos.x, modelPos.y, modelPos.z);
		}
		double pivotMove = st.initialised ? pivot.distance(st.lastPivot) : 0;
		Quaternionf noPhys = chainRotation(bone, st.animRot);

		// Where the tip would be if the bone were stiff
		Vector3f restDirWorld = noPhys.transform(new Vector3f(st.restDir));
		double len = restDirWorld.length();
		Vector3f springDir = new Vector3f(restDirWorld);
		if (source.levelling() > 0) {
			springDir.lerp(st.uprightDir, source.levelling());
			if (springDir.lengthSquared() < 1e-6f) springDir.set(restDirWorld);
			springDir.normalize((float) len);
		}
		Vector3d restTip = new Vector3d(pivot).add(springDir.x, springDir.y, springDir.z);

		if (!st.initialised) {
			st.tip.set(restTip);
			st.tipVel.set(0, 0, 0);
			st.initialised = true;
			return;
		}
		if (dt <= 0) { // no simulation this call, but still re-apply the last physics rotation
			applyOffset(bone, st);
			return;
		}
// Entity movement and rotation inertia
		if (dt > 0) {
			Vector3f dm = new Quaternionf(yawRot).conjugate()
					.transform(new Vector3f(
							(float) moved.x,
							(float) moved.y,
							(float) moved.z
					));

			st.tip.sub(
					dm.x * source.moveSign() * source.inertia(),
					dm.y * source.moveSign() * source.inertia(),
					dm.z * source.moveSign() * source.inertia()
			);

			Quaterniond dTurn = new Quaterniond().rotationY(
					Math.toRadians(turned * source.turnSign() * source.inertia())
			);

			dTurn.transform(st.tip);
			dTurn.transform(st.tipVel);
		}
		// --- 3. Spring the tip toward the stiff position ---
		double k;        // spring strength
		double damp;     // how quickly speed is lost (per second)
		double gravity = ((EntityInvoker)(Object)entity).arctic$getGravity();
		switch (setting.type()) {
			case JIGGLE -> { // underdamped = overshoots
				k = setting.resistance() * 150.0;
				damp = setting.dampening() * 8.0;
			}
			case SWING_BACK -> { // critically damped = no overshoot
				k = setting.resistance() * 150.0;
				damp = 2.0 * Math.sqrt(k);
			}
			case LOOSE -> { // tail: soft spring back to the animation + gravity sag
				k = setting.resistance() * 200.0;
				damp = setting.dampening() * 32.0;
			}
			default -> { // CLOTH: no spring, gravity pulls it down
				k = 0;
				damp = setting.dampening() * 8.0;
			}
		}

		Vector3d oldTip = new Vector3d(st.tip);
		Vector3d accel = new Vector3d(restTip).sub(st.tip).mul(k);
		accel.y -= gravity;
		List<Vec3d> requestedForces = extraForces.remove(bone.getName());
		if (requestedForces != null) {
			for (Vec3d force : requestedForces) {
				accel.add(force.x, force.y, force.z);
			}
		}
		st.tipVel.fma(dt, accel);
		st.tipVel.mul(Math.exp(-damp * dt));
		st.tip.fma(dt, st.tipVel);

		// Keep the tip at a fixed distance from the pivot (bone length never changes)
		Vector3d toTip = new Vector3d(st.tip).sub(pivot);
		if (toTip.lengthSquared() < 1e-9) toTip.set(restDirWorld.x, restDirWorld.y, restDirWorld.z);
		toTip.normalize(len);
		// Keep the TIP inside the allowed swing cone, so the tip and the bone never disagree
		Vector3f restN = new Vector3f(restDirWorld).normalize();
		Vector3f dirN = new Vector3f((float) toTip.x, (float) toTip.y, (float) toTip.z).normalize();
		float maxA = (float) Math.toRadians(source.maxRange() == null ? 180f : source.maxRange());
		float ang = restN.angle(dirN);
		if (ang > maxA && ang > 1e-4f) {
			Quaternionf q = new Quaternionf().rotationTo(restN, dirN);
			q = new Quaternionf().slerp(q, maxA / ang);
			q.transform(restN, dirN);
			toTip.set(dirN.x, dirN.y, dirN.z).normalize(len);
		}
		st.tip.set(pivot).add(toTip);

		// Speed = how far the tip REALLY moved after the length fix (stops speed piling up each frame)
		st.tipVel.set(st.tip).sub(oldTip).div(dt);
		if (st.tipVel.length() > 30.0) st.tipVel.normalize(30.0);
		st.stamp = frameStamp;

		// --- 4. Turn "tip position" into a rotation for the bone ---
		Vector3f from = new Vector3f(restDirWorld).normalize();
		Vector3f to = new Vector3f((float) toTip.x, (float) toTip.y, (float) toTip.z).normalize();
		// Nearly opposite directions make the rotation axis flip every frame (= spinning). Skip those frames.
		boolean keep = from.dot(to) < -0.98f; // if true, keep last frame's rotation
		Quaternionf worldDelta = new Quaternionf().rotationTo(from, to);

		// world rotation -> the bone's own space:  noPhys^-1 * delta * noPhys
		Quaternionf prevOffset = new Quaternionf(st.offset);
		if (!keep) st.offset.set(noPhys).conjugate().mul(worldDelta).mul(noPhys).normalize();

		// If anything went to NaN, reset instead of spinning forever
		if (!Float.isFinite(st.offset.w) || !Float.isFinite(st.offset.x)) {
			st.offset.identity();
			st.tip.set(restTip);
			st.tipVel.set(0, 0, 0);
			return;
		}

		// Limit how far it can swing
		float maxAngle = (float) Math.toRadians(source.maxRange() == null ? 180f : source.maxRange());
		if (st.offset.w < 0) st.offset.set(-st.offset.x, -st.offset.y, -st.offset.z, -st.offset.w);
		float angle = 2f * (float) Math.acos(Math.min(1f, st.offset.w));
		if (angle > maxAngle) {
			st.offset.set(new Quaternionf().slerp(st.offset, maxAngle / angle));
		}
		clampToJointLimits(st.offset, source);

		// Speed limit: the bone may only turn so far per frame (stops the wild spinning)
		float maxStep = (float) (Math.toRadians(source.maxTurnDegPerSec()) * dt);
		float dotq = prevOffset.dot(st.offset);
		if (dotq < 0) {
			st.offset.set(-st.offset.x, -st.offset.y, -st.offset.z, -st.offset.w);
			dotq = -dotq;
		}
		float stepAngle = 2f * (float) Math.acos(Math.min(1f, dotq));
		if (stepAngle > maxStep && stepAngle > 1e-5f) {
			st.offset.set(new Quaternionf(prevOffset).slerp(st.offset, maxStep / stepAngle));
		}
		clampToJointLimits(st.offset, source);

		// Smoothing: ease from last frame's rotation toward the new one (frame-rate independent)
		float alpha = (float) (1.0 - Math.exp(-source.smoothing() * dt));
		st.offset.set(new Quaternionf(prevOffset).slerp(st.offset, alpha));
		clampToJointLimits(st.offset, source);

		// --- 5. Write it on top of the animation (rotation only) ---
		Quaternionf finalRot = new Quaternionf()
				.rotationZYX(st.animRot.z, st.animRot.y, st.animRot.x)
				.mul(st.offset);
		Vector3f euler = RotationUtils.getEulerAnglesZYX(finalRot);
		bone.setRotX(euler.x);
		bone.setRotY(euler.y);
		bone.setRotZ(euler.z);

		st.writtenRot.set(euler);
		st.hasWritten = true;
	}

	private static void clampToJointLimits(Quaternionf rotation, PhysicsSource source) {
		Vector3f euler = RotationUtils.getEulerAnglesZYX(rotation);
		BoneConstraint limit = source.constraint();
		euler.x = MathHelper.clamp(euler.x, (float) Math.toRadians(limit.minPitchDeg()),
				(float) Math.toRadians(limit.maxPitchDeg()));
		euler.y = MathHelper.clamp(euler.y, (float) Math.toRadians(limit.minYawDeg()),
				(float) Math.toRadians(limit.maxYawDeg()));
		euler.z = MathHelper.clamp(euler.z, (float) Math.toRadians(limit.minRollDeg()),
				(float) Math.toRadians(limit.maxRollDeg()));
		rotation.rotationZYX(euler.z, euler.y, euler.x).normalize();
	}
}
