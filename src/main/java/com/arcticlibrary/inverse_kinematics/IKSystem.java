//Human Made, AI Edited (180 created, 28 deleted, 14 modified)
package com.arcticlibrary.inverse_kinematics;

import com.arcticlibrary.utils.EntityUtils;
import com.arcticlibrary.wall_walking.WallTilt;
import com.arcticlibrary.utils.RotationUtils;
import com.arcticlibrary.world.CachedWorld;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.GeoModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class IKSystem {

    private static final Logger LOGGER = LoggerFactory.getLogger("IKSystem");
    private static final Map<String, Preset> PRESETS = new ConcurrentHashMap<>();
    public static final BlockPushOutPreset BLOCK_PUSH_OUT = new BlockPushOutPreset();

    static {
        registerPreset("block_push_out", BLOCK_PUSH_OUT);
        registerPreset("surface_walk", new SurfaceWalkPreset());
    }
    @FunctionalInterface
    public interface Preset {
        @Nullable Vec3d target(Context ctx);
    }


    public record Context(
            CachedWorld world,
            Entity entity,
            Vec3d root,
            Vec3d tip,
            Vec3d anchor,
            float tickDelta,
            List<Vec3d> joints
    ) {
        public Context {
            joints = List.copyOf(joints);
        }

        public Context(
                CachedWorld world,
                Entity entity,
                Vec3d root,
                Vec3d tip,
                Vec3d anchor,
                float tickDelta
        ) {
            this(world, entity, root, tip, anchor, tickDelta, List.of(root, tip));
        }
    }


    public static void registerPreset(String id, Preset preset) {
        PRESETS.put(id, preset);
    }

    @Nullable
    public static Preset getPreset(String id) {
        return PRESETS.get(id);
    }

    public static final class BlockPushOutPreset implements Preset {
        private float tipRadius = 0.02f;
        private float maxClimb = 1.0f;
        private float step = 0.0625f;

        public BlockPushOutPreset tipRadius(float v) {
            this.tipRadius = Math.max(0.005f, v);
            return this;
        }

        public BlockPushOutPreset maxClimb(float v) {
            this.maxClimb = Math.max(0.0f, v);
            return this;
        }

        public BlockPushOutPreset step(float v) {
            this.step = Math.max(0.005f, v);
            return this;
        }

        private record Sample(Vec3d position, double progress) {}

        @Override
        public @Nullable Vec3d target(Context c) {
            if (maxClimb <= 0) return null;

            CachedWorld world = c.world();
            List<Vec3d> joints = c.joints();

            if (joints.isEmpty()) return null;

            double radius = Math.max(tipRadius, 0.01);

            // Precalculate leg samples.
            List<Sample> samples = new ArrayList<>();

            if (joints.size() == 1) {
                samples.add(new Sample(joints.getFirst(), 1.0));
            } else {
                for (int i = 0; i < joints.size() - 1; i++) {
                    Vec3d a = joints.get(i);
                    Vec3d b = joints.get(i + 1);

                    double length = b.subtract(a).length();
                    int count = Math.max(1, (int) Math.ceil(length / radius));

                    for (int j = 0; j <= count; j++) {
                        double t = (double) j / count;
                        double progress = (i + t) / (joints.size() - 1.0);

                        if (progress < 0.10) continue;

                        Vec3d position = a.add(
                                b.subtract(a).multiply(t)
                        );

                        samples.add(new Sample(position, progress));
                    }
                }
            }

            if (samples.isEmpty()) return null;

            // Calculate the search bounds.
            double minX = Double.MAX_VALUE;
            double minY = Double.MAX_VALUE;
            double minZ = Double.MAX_VALUE;

            double maxX = -Double.MAX_VALUE;
            double maxY = -Double.MAX_VALUE;
            double maxZ = -Double.MAX_VALUE;

            for (Sample sample : samples) {
                Vec3d p = sample.position();

                minX = Math.min(minX, p.x);
                minY = Math.min(minY, p.y);
                minZ = Math.min(minZ, p.z);

                maxX = Math.max(maxX, p.x);
                maxY = Math.max(maxY, p.y);
                maxZ = Math.max(maxZ, p.z);
            }

            double reach = maxClimb + radius;

            Box searchBox = new Box(
                    minX - reach,
                    minY - reach,
                    minZ - reach,
                    maxX + reach,
                    maxY + reach,
                    maxZ + reach
            );

            // Query Minecraft ONCE.
            List<Box> collisions = new ArrayList<>();

            for (var shape : world.getBlockCollisions(null, searchBox)) {
                for (Box box : shape.getBoundingBoxes()) {
                    // Expand collision boxes by the leg radius.
                    collisions.add(new Box(
                            box.minX - radius,
                            box.minY - radius,
                            box.minZ - radius,
                            box.maxX + radius,
                            box.maxY + radius,
                            box.maxZ + radius
                    ));
                }
            }

            if (collisions.isEmpty()) return null;

            // Already collision-free?
            if (isChainFree(samples, collisions, Vec3d.ZERO)) {
                return null;
            }
            int steps = Math.max(1, (int) Math.ceil(maxClimb / step));

            // 1. Prioritise vertical escape.
            Vec3d up = findOffset(
                    samples, collisions,
                    new Vec3d(0, 1, 0), steps
            );

            Vec3d down = findOffset(
                    samples, collisions,
                    new Vec3d(0, -1, 0), steps
            );

            if (up != null && down != null) {
                return c.tip().add(
                        up.lengthSquared() <= down.lengthSquared() ? up : down
                );
            }

            if (up != null) return c.tip().add(up);
            if (down != null) return c.tip().add(down);

            // 2. Vertical movement failed: search horizontally and diagonally.
            Vec3d bestOffset = null;
            double bestDistance = Double.MAX_VALUE;

            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && z == 0) continue;

                        Vec3d direction = new Vec3d(x, y, z).normalize();

                        Vec3d candidate = findOffset(
                                samples, collisions, direction, steps
                        );

                        if (candidate != null &&
                                candidate.lengthSquared() < bestDistance) {
                            bestDistance = candidate.lengthSquared();
                            bestOffset = candidate;
                        }
                    }
                }
            }

            return bestOffset == null ? null : c.tip().add(bestOffset);
        }

        private @Nullable Vec3d findOffset(
                List<Sample> samples,
                List<Box> collisions,
                Vec3d direction,
                int steps
        ) {
            double blocked = 0.0;

            for (int s = 1; s <= steps; s++) {
                double distance = Math.min(s * step, maxClimb);

                Vec3d offset = direction.multiply(distance);

                if (isChainFree(samples, collisions, offset)) {
                    double low = blocked;
                    double high = distance;

                    for (int i = 0; i < 8; i++) {
                        double mid = (low + high) * 0.5;

                        if (isChainFree(
                                samples,
                                collisions,
                                direction.multiply(mid)
                        )) {
                            high = mid;
                        } else {
                            low = mid;
                        }
                    }

                    return direction.multiply(high);
                }

                blocked = distance;
            }

            return null;
        }
        private boolean isChainFree(
                List<Sample> samples,
                List<Box> collisions,
                Vec3d offset
        ) {
            for (Sample sample : samples) {
                Vec3d p = sample.position().add(
                        offset.multiply(sample.progress())
                );

                for (Box box : collisions) {
                    if (p.x >= box.minX && p.x <= box.maxX
                            && p.y >= box.minY && p.y <= box.maxY
                            && p.z >= box.minZ && p.z <= box.maxZ) {
                        return false;
                    }
                }
            }

            return true;
        }
    }

    /**
     * For spider legs. The foot follows the surface instead of the flat ground from the animation: up walls, over edges and down the sides of blocks.
     * Expects animations made for flat ground. Use it together with {@link Chain#keepShape()}.
     */
    public static final class SurfaceWalkPreset implements Preset {
        private static final double GAP = 0.02, SNAP = 0.15, STEP = 0.125;
        /** How far the feet can be from the middle. The bigger the entity the further, but never below the minimum. */
        private static final double MIN_REACH = 7, REACH_PER_SCALE = 4.8, MAX_REACH = 24;
        /** If the leg would go through a block it's swung to the side, tried in this order. */
        private static final float[] SWINGS = {0, 20, -20, 40, -40};
        private static final Chain SHAPE = new Chain(null, new String[0]).keepShape();

        private record Spot(Vec3d position, Vec3d normal) {}
        private record Surroundings(long time, BlockPos center, List<Box> boxes) {}
        private final Map<Entity, Surroundings> surroundings = new WeakHashMap<>();

        @Override
        public @Nullable Vec3d target(Context c) {
            Entity entity = c.entity();
            boolean isClimbing = entity instanceof LivingEntity living && living.isClimbing();
            WallTilt tilt = WallTilt.of(entity);
            if (c.joints().size() < 2 || !entity.isOnGround() && !entity.hasVehicle() && !isClimbing && tilt == null) return null;

            float[] lengths = new float[c.joints().size() - 1];
            float total = 0;
            for (int i = 0; i < lengths.length; i++) {
                lengths[i] = (float) c.joints().get(i).distanceTo(c.joints().get(i + 1));
                total += lengths[i];
            }

            Vec3d start = entity.getLerpedPos(c.tickDelta());
            Vec3d tip = c.tip().subtract(start);
            Vec3d up = new Vec3d(0, 1, 0);
            Quaternionf toWall = null;
            if (tilt != null) {
                // Where the foot would be on flat ground.
                tip = new Vec3d(tilt.getRotation(c.tickDelta()).conjugate().transform(tip.toVector3f().sub(tilt.getOffset(c.tickDelta()))));
                if (tilt.getWall() != null && tilt.getUp(c.tickDelta()).y < 0.7) {
                    up = tilt.getWallNormal();
                    toWall = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), up.toVector3f());
                    start = getStartOnWall(getSurroundings(c), start, entity, tilt, c.tickDelta());
                }
            }
            Vec3d outwards = new Vec3d(tip.x, 0, tip.z);
            double reach = getReach(entity), size = reach / MIN_REACH;
            double distance = Math.min(outwards.length(), reach);
            double lift = Math.max(tip.y, 0);
            // Legs that are held up high (attacking, blocking, ...) aren't standing on anything.
            double weight = 1 - MathHelper.clamp((lift / total - 0.15) / 0.13, 0, 1);
            if (distance < 0.1 || weight <= 0) return null;

            Vec3d best = null;
            int leastClipping = Integer.MAX_VALUE;
            for (float swing : SWINGS) {
                Vec3d direction = outwards.normalize().rotateY((float) Math.toRadians(swing));
                if (toWall != null) {
                    direction = new Vec3d(toWall.transform(direction.toVector3f()));
                    direction = direction.subtract(up.multiply(direction.dotProduct(up))); // Has to be exactly along the wall.
                }
                List<Box> boxes = getBoxesAlong(getSurroundings(c), start, direction, up, distance);
                List<Spot> path = walk(boxes, start, direction, up, distance, STEP * size);
                Vec3d last = null;
                int tries = 0;
                // The end of the path is where the foot wants to be, go back from there until the whole leg fits.
                for (int i = path.size() - 1; i >= 0 && tries < 14; i--) {
                    Spot spot = path.get(i);
                    if (last != null && spot.position().distanceTo(last) < 0.2 * size) continue;
                    if (spot.position().distanceTo(c.root()) < total * 0.25) break;
                    last = spot.position();
                    tries++;

                    Vec3d foot = spot.position().add(spot.normal().multiply(lift));
                    int clipping = countClipping(c, lengths, total, foot, boxes);
                    if (clipping >= leastClipping) continue;
                    leastClipping = clipping;
                    best = foot;
                    if (clipping == 0) return c.tip().lerp(foot, weight);
                }
            }
            return best == null ? null : c.tip().lerp(best, weight);
        }

        /** The point on the wall that the middle of the model stands on. */
        private static Vec3d getStartOnWall(List<Box> boxes, Vec3d pos, Entity entity, WallTilt tilt, float tickDelta) {
            Vec3d normal = tilt.getWallNormal();
            Vec3d offset = new Vec3d(tilt.getOffset(tickDelta));
            Vec3d center = pos.add(0, offset.y, 0);
            double radius = entity.getWidth() / 2;
            double wall = raycast(boxes, center, normal.negate(), radius + 0.5);
            return center.subtract(normal.multiply(wall < 0 ? radius : wall));
        }

        /** Only what the leg could touch, else this gets slow for big spiders. */
        private static List<Box> getBoxesAlong(List<Box> boxes, Vec3d start, Vec3d direction, Vec3d up, double distance) {
            List<Box> result = new ArrayList<>();
            Vec3d side = direction.crossProduct(up);
            for (Box box : boxes) {
                Vec3d center = box.getCenter().subtract(start);
                double along = center.dotProduct(direction);
                double across = Math.abs(center.dotProduct(side));
                if (across < 1.6 && along > -1.6 && along < distance + 1.6) result.add(box);
            }
            return result;
        }

        private static double getReach(Entity entity) {
            float scale = entity instanceof LivingEntity living ? living.getScale() : 1;
            return MathHelper.clamp(scale * REACH_PER_SCALE, MIN_REACH, MAX_REACH);
        }

        /** Blocks with other blocks on every side can't be touched. That's most of the ground, so it gets a lot faster without them. */
        private static void removeBuried(List<Box> boxes) {
            Set<Long> full = new HashSet<>();
            for (Box box : boxes) if (isFullBlock(box)) full.add(BlockPos.asLong((int) box.minX, (int) box.minY, (int) box.minZ));
            boxes.removeIf(box -> {
                if (!isFullBlock(box)) return false;
                for (Direction side : Direction.values())
                    if (!full.contains(BlockPos.asLong((int) box.minX + side.getOffsetX(), (int) box.minY + side.getOffsetY(), (int) box.minZ + side.getOffsetZ()))) return false;
                return true;
            });
        }

        private static boolean isFullBlock(Box box) {
            return box.getLengthX() == 1 && box.getLengthY() == 1 && box.getLengthZ() == 1
                    && box.minX == Math.rint(box.minX) && box.minY == Math.rint(box.minY) && box.minZ == Math.rint(box.minZ);
        }

        /** All legs of an entity use the same blocks, so only get them once per tick. */
        private List<Box> getSurroundings(Context c) {
            Entity entity = c.entity();
            long time = entity.getWorld().getTime();
            BlockPos center = entity.getBlockPos();
            Surroundings current = surroundings.get(entity);
            if (current != null && current.time() == time && current.center().equals(center)) return current.boxes();

            List<Box> boxes = new ArrayList<>();
            double reach = getReach(entity), height = WallTilt.of(entity) == null ? Math.min(4 * reach / MIN_REACH, 10) : reach + 1;
            for (var shape : c.world().getBlockCollisions(null, new Box(center).expand(reach + 1, height, reach + 1)))
                boxes.addAll(shape.getBoundingBoxes());
            removeBuried(boxes);
            surroundings.put(entity, new Surroundings(time, center, boxes));
            return boxes;
        }

        /** Walks along the surface like an ant and returns every spot on the way. */
        private static List<Spot> walk(List<Box> boxes, Vec3d start, Vec3d forward, Vec3d normal, double remaining, double stepSize) {
            List<Spot> path = new ArrayList<>();
            Vec3d position = start.add(normal.multiply(GAP));
            boolean isSupported = false;

            for (int i = 0; i < 96 && remaining > 0.001; i++) {
                double step = Math.min(stepSize, remaining);

                double wall = raycast(boxes, position, forward, step + GAP);
                if (wall >= 0) {
                    double moved = Math.max(wall - GAP, 0);
                    position = position.add(forward.multiply(moved));
                    remaining -= moved;
                    if (forward.y > 0.5) break; // Ceiling.
                    Vec3d oldNormal = normal;
                    normal = forward.negate();
                    forward = oldNormal;
                    isSupported = true;
                    path.add(new Spot(position.subtract(normal.multiply(GAP)), normal));
                    continue;
                }

                position = position.add(forward.multiply(step));
                remaining -= step;
                double ground = raycast(boxes, position, normal.negate(), GAP + SNAP);
                if (ground >= 0) {
                    position = position.add(normal.multiply(GAP - ground));
                    isSupported = true;
                    path.add(new Spot(position.subtract(normal.multiply(GAP)), normal));
                    continue;
                }
                if (!isSupported) continue; // Standing on the edge of a block, the middle of the entity has nothing below it.
                if (forward.y < -0.5) break; // Bottom of a floating block.

                // Went over an edge: go back to it and continue around the corner.
                double low = 0, high = step;
                for (int j = 0; j < 6; j++) {
                    double middle = (low + high) / 2;
                    if (raycast(boxes, position.subtract(forward.multiply(middle)), normal.negate(), GAP + SNAP) >= 0) high = middle;
                    else low = middle;
                }
                double back = Math.max(low - GAP, 0);
                position = position.subtract(forward.multiply(back));
                remaining += back - GAP * 2;
                path.add(new Spot(position.subtract(forward.add(normal).multiply(GAP)), normal));
                Vec3d oldNormal = normal;
                normal = forward;
                forward = oldNormal.negate();
                position = position.add(forward.multiply(GAP * 2));
            }
            if (isSupported) path.add(new Spot(position.subtract(normal.multiply(GAP)), normal));
            return path;
        }

        private static int countClipping(Context c, float[] lengths, float total, Vec3d foot, List<Box> boxes) {
            Vec3d root = c.root();
            Vector3f[] p = new Vector3f[lengths.length + 1];
            for (int i = 0; i < p.length; i++) p[i] = c.joints().get(i).subtract(root).toVector3f();
            fabrik(p, lengths, total, foot.subtract(root).toVector3f(), SHAPE);

            int clipping = 0;
            Vector3f point = new Vector3f();
            for (int i = 0; i < lengths.length; i++) {
                for (int j = 0; j <= 8; j++) {
                    float t = j / 8f;
                    // The start is inside of the body and the end has to touch the block.
                    if (i == 0 && t < 0.5f || i == lengths.length - 1 && t > 0.95f) continue;
                    p[i].lerp(p[i + 1], t, point);
                    for (Box box : boxes) {
                        if (!box.contains(root.x + point.x, root.y + point.y, root.z + point.z)) continue;
                        clipping++;
                        break;
                    }
                }
            }
            return clipping;
        }

        /** Distance to the first box, or -1. Boxes that it starts in are ignored. */
        private static double raycast(List<Box> boxes, Vec3d from, Vec3d direction, double distance) {
            double best = -1;
            for (Box box : boxes) {
                double enter = Double.NEGATIVE_INFINITY, exit = Double.POSITIVE_INFINITY;
                for (Direction.Axis axis : Direction.Axis.VALUES) {
                    double start = from.getComponentAlongAxis(axis), speed = direction.getComponentAlongAxis(axis);
                    double min = box.getMin(axis), max = box.getMax(axis);
                    if (Math.abs(speed) < 1.0E-9) {
                        if (start >= min && start <= max) continue;
                        exit = Double.NEGATIVE_INFINITY;
                        break;
                    }
                    double a = (min - start) / speed, b = (max - start) / speed;
                    enter = Math.max(enter, Math.min(a, b));
                    exit = Math.min(exit, Math.max(a, b));
                }
                if (enter <= exit && enter >= 0 && enter <= distance && (best < 0 || enter < best)) best = enter;
            }
            return best;
        }
    }

    public static final class Chain {
        private final String[] bones;
        private final Preset preset;
        private float weight = 1f;
        private float smoothing = 18f;
        private int iterations = 12;
        private final Vector3f bendHint = new Vector3f(0, 0, 1);
        private Predicate<Entity> condition = e -> true;
        private boolean keepShape;
        private int turnGroup = -1;
        private boolean warned;
        private boolean disabled;

        private Chain(Preset preset, String[] bones) {
            this.preset = preset;
            this.bones = bones;
        }

        /** 0 = IK off, 1 = full IK. Default 1. */
        public Chain weight(float w) { this.weight = w; return this; }

        /** How fast the limb moves to/from the IK pose (higher = snappier). 0 = instant. Default 18. */
        public Chain smoothing(float perSecond) { this.smoothing = perSecond; return this; }

        /** Solver passes. Default 12. */
        public Chain iterations(int i) { this.iterations = Math.max(1, i); return this; }

        /** Which way a perfectly straight limb should start bending (model space). Default 0,0,1. */
        public Chain bendHint(float x, float y, float z) {
            this.bendHint.set(x, y, z);
            if (this.bendHint.lengthSquared() > 1.0e-8f) this.bendHint.normalize();
            return this;
        }

        /** Turns the whole limb to the goal before bending it, so it keeps the shape from the animation. */
        public Chain keepShape() { this.keepShape = true; return this; }

        /** Which legs it steps together with while turning on the spot, needs {@link IKSystem#turnSteps}. */
        public Chain turnGroup(int group) { this.turnGroup = group; return this; }

        /** Only run IK while this is true (e.g. e -> !e.isSwimming()). */
        public Chain when(Predicate<Entity> condition) { this.condition = condition; return this; }
    }

    /**
     * Keeps the feet where they are while the body turns on the spot, and steps them after it one group at a time.
     * Does nothing by itself, limbs use it with {@link Chain#turnGroup}, {@link Stance#turnGroups} or {@link #leg}.
     */
    public static final class TurnSteps {
        private final int groups;
        private final float angle;
        private float lead, lift = 2, stride, seconds = 0.22f;
        private Predicate<Entity> condition = e -> true;

        private TurnSteps(int groups, float angle) {
            this.groups = groups;
            this.angle = angle;
            this.lead = angle * 0.65f;
        }

        /** How many degrees a foot lands ahead of the body, so it doesn't have to step again right away. */
        public TurnSteps lead(float degrees) { this.lead = degrees; return this; }

        /** How high the feet are lifted, in pixels. Default 2. */
        public TurnSteps lift(float pixels) { this.lift = pixels; return this; }

        /** Only for two legs: how many pixels the outer foot also steps forward. Group 0 has to be the right one. */
        public TurnSteps stride(float pixels) { this.stride = pixels; return this; }

        /** How long a step takes. Gets faster by itself when turning quickly. Default 0.22. */
        public TurnSteps duration(float seconds) { this.seconds = seconds; return this; }

        public TurnSteps when(Predicate<Entity> condition) { this.condition = condition; return this; }
    }

    private static final class TurnState {
        /** How far each foot is turned compared to the body, in degrees like the yaw. */
        final float[] angle;
        final float[] x, z, lift;
        float fromAngle, fromX, fromZ, toAngle, toZ, height;
        float progress, length;
        int stepping = -1, last = -1;
        float yaw, speed, still, standing;
        double lastTime = -1;

        TurnState(int groups) {
            angle = new float[groups];
            x = new float[groups];
            z = new float[groups];
            lift = new float[groups];
        }

        /** @param slowness Big things take slower steps, 1 is normal. */
        void update(TurnSteps c, float newYaw, boolean active, double time, float slowness) {
            float turned = MathHelper.wrapDegrees(newYaw - yaw);
            float dt = (float) (time - lastTime);
            boolean isNew = lastTime < 0 || dt < 0 || dt > 0.5f || Math.abs(turned) > 120;
            yaw = newYaw;
            lastTime = time;
            if (isNew) {
                clear(0);
                speed = 0;
                return;
            }
            if (dt <= 0) return;
            speed += (turned / dt - speed) * approach(12 / slowness, dt);
            standing = active ? standing + dt : 0;
            if (standing < 0.12f * slowness) { // Not between two steps of walking.
                clear((float) Math.exp(-12 / slowness * dt)); // Walking moves the feet by itself.
                return;
            }

            float limit = c.angle * (1 + 1 / slowness); // Past this the foot gets dragged along.
            // Stays where it is in the world, so it turns the other way for the body.
            float sin = (float) Math.sin(Math.toRadians(turned)), cos = (float) Math.cos(Math.toRadians(turned));
            for (int i = 0; i < angle.length; i++) {
                angle[i] = MathHelper.clamp(angle[i] - turned, -limit, limit);
                float oldX = x[i];
                x[i] = cos * oldX + sin * z[i];
                z[i] = cos * z[i] - sin * oldX;
            }
            still = Math.abs(speed) < 12 ? still + dt : 0;

            if (stepping >= 0) {
                fromAngle = MathHelper.clamp(fromAngle - turned, -limit, limit);
                progress = Math.min(progress + dt / length, 1);
                float t = progress * progress * (3 - 2 * progress);
                angle[stepping] = MathHelper.lerp(t, fromAngle, toAngle);
                x[stepping] = MathHelper.lerp(t, fromX, 0);
                z[stepping] = MathHelper.lerp(t, fromZ, toZ);
                lift[stepping] = height * (float) Math.sin(Math.PI * progress);
                if (progress < 1) return;
                lift[stepping] = 0;
                last = stepping;
                stepping = -1;
            }

            boolean settling = still > 0.25f * slowness;
            // Doesn't bother with small angles right away, else it steps back and forth all the time.
            float ignored = still > slowness ? 3 : c.angle * 0.4f;
            float direction = Math.signum(speed);
            int next = -1;
            for (int i = 0; i < angle.length; i++) {
                boolean needed = Math.abs(angle[i]) > (settling ? ignored : c.angle) || settling && x[i] * x[i] + z[i] * z[i] > 1.0e-4f;
                if (!needed) continue;
                float difference = next < 0 ? Float.MAX_VALUE : Math.abs(angle[i]) - Math.abs(angle[next]);
                // Both are equally far behind at the start, then the outer foot goes first.
                if (difference > 1 || difference > -1 && (last < 0 ? direction > 0 : next == last)) next = i;
            }
            if (next < 0) return;

            stepping = next;
            progress = 0;
            fromAngle = angle[next];
            fromX = x[next];
            fromZ = z[next];
            length = settling ? c.seconds * slowness : MathHelper.clamp(c.angle / Math.max(Math.abs(speed), 1), c.seconds * Math.min(0.4f * slowness, 1) * slowness, c.seconds * slowness);
            toAngle = settling ? 0 : direction * Math.min(c.lead, Math.abs(speed) * length);
            // Turning left moves the right foot forward and the other way around.
            toZ = !settling && next == (direction < 0 ? 0 : 1) ? -c.stride / 16f : 0;
            height = c.lift / 16f * MathHelper.clamp(Math.abs(toAngle - fromAngle) / c.angle, 0.4f, 1);
        }

        private void clear(float keep) {
            stepping = -1;
            last = -1;
            still = 0;
            for (int i = 0; i < angle.length; i++) {
                angle[i] *= keep;
                x[i] *= keep;
                z[i] *= keep;
                lift[i] *= keep;
            }
        }

        boolean isMoved(int group) {
            return group >= 0 && group < angle.length && (Math.abs(angle[group]) > 0.05f || lift[group] > 1.0e-4f || Math.abs(x[group]) + Math.abs(z[group]) > 1.0e-4f);
        }

        Quaternionf rotation(int group, float weight) {
            return new Quaternionf().rotationY((float) Math.toRadians(-angle[group] * weight));
        }

        /** Where the foot is instead, in model space and without the lift. */
        Vector3f move(int group, Vector3f tip, float weight) {
            return rotation(group, weight).transform(new Vector3f(tip)).add(x[group] * weight, 0, z[group] * weight);
        }
    }

    /** A simple leg made of two bones that's only used for {@link TurnSteps}. */
    private record Leg(String hip, String knee, Vector3f sole, int group) {}

    private final List<Leg> legs = new ArrayList<>();
    private @Nullable TurnSteps turnSteps;
    private final Map<Entity, TurnState> turnStates = new WeakHashMap<>();

    /**
     * @param groups How many groups of legs there are, only one of them steps at a time.
     * @param angle How many degrees the body can turn before the feet follow.
     */
    public TurnSteps turnSteps(int groups, float angle) {
        this.turnSteps = new TurnSteps(groups, angle);
        return this.turnSteps;
    }

    /**
     * A leg without any other IK, like the ones of the normal mobettes.
     *
     * @param soleX Position of the bottom of the foot as shown in Blockbench, without any animation.
     */
    public IKSystem leg(int turnGroup, String hip, String knee, float soleX, float soleY, float soleZ) {
        legs.add(new Leg(hip, knee, Stance.restPosition(soleX, soleY, soleZ), turnGroup));
        return this;
    }

    private @Nullable TurnState updateTurn(Entity entity, float yaw, double time) {
        if (turnSteps == null) return null;
        TurnState state = turnStates.computeIfAbsent(entity, e -> new TurnState(turnSteps.groups));
        float scale = entity instanceof LivingEntity living ? Math.max(living.getScale(), 1) : 1;
        boolean isStanding = (entity.isOnGround() || WallTilt.of(entity) != null) && !entity.hasVehicle() && EntityUtils.getLocalMovement(entity).length() < 0.01 * scale;
        // Same as real animals, a leg that's 4 times as long swings half as fast.
        state.update(turnSteps, yaw, isStanding && turnSteps.condition.test(entity), time, (float) Math.sqrt(scale));
        return state;
    }

    private static void solveLeg(Leg leg, TurnState turn, GeoModel<?> model) {
        if (!turn.isMoved(leg.group())) return;
        GeoBone hip = model.getBone(leg.hip()).orElse(null), knee = model.getBone(leg.knee()).orElse(null);
        if (hip == null || knee == null) return;

        Vector3f tip = frame(knee).m.transformPosition(new Vector3f(leg.sole()));
        Vector3f goal = turn.move(leg.group(), tip, 1).add(0, turn.lift[leg.group()], 0);
        Quaternionf rotation = turn.rotation(leg.group(), 1);
        setModelRotation(hip, new Quaternionf(rotation).mul(frame(hip).q));

        Vector3f root = jointPos(hip), middle = jointPos(knee);
        tip = frame(knee).m.transformPosition(new Vector3f(leg.sole()));
        float upper = root.distance(middle), lower = middle.distance(tip);
        Vector3f along = goal.sub(root, new Vector3f());
        float distance = MathHelper.clamp(along.length(), Math.abs(upper - lower) + 0.001f, upper + lower - 0.0001f);
        along.normalize();
        // The knee always bends to the front of the foot.
        Vector3f front = rotation.transform(new Vector3f(0, 0, -1));
        front.fma(-front.dot(along), along);
        if (front.lengthSquared() < 1.0e-6f) return;
        front.normalize();
        float down = (upper * upper - lower * lower + distance * distance) / (2 * distance);
        float out = (float) Math.sqrt(Math.max(upper * upper - down * down, 0));
        Vector3f bend = new Vector3f(root).fma(down, along).fma(out, front);

        turnTowards(hip, root, middle, bend);
        middle = jointPos(knee);
        tip = frame(knee).m.transformPosition(new Vector3f(leg.sole()));
        turnTowards(knee, middle, tip, new Vector3f(root).fma(distance, along));
        // Else GeckoLib thinks an animation did this and never resets it.
        hip.resetStateChanges();
        knee.resetStateChanges();
    }

    private static void turnTowards(GeoBone bone, Vector3f pivot, Vector3f from, Vector3f to) {
        Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(from).sub(pivot).normalize(), new Vector3f(to).sub(pivot).normalize());
        setModelRotation(bone, turn.mul(frame(bone).q));
    }

    private final List<Chain> chains = new ArrayList<>();
    private final Map<Entity, List<ChainState>> states = new WeakHashMap<>();
    private float modelScale = 1f;

    /**
     * Makes a mob stand properly on uneven ground: every limb is moved to the ground below it and the body follows.
     * Expects animations made for flat ground, and that they include every bone used here (they get changed each frame).
     * <p>
     * All sizes are in pixels of the model.
     */
    public static final class Stance {
        private record Limb(String[] bones, float front, float back, float side, Predicate<Entity> condition) {
            /** A leg bends at the knee, an arm is one straight piece that can only turn at the shoulder. */
            boolean isArm() { return bones.length == 2; }
        }
        private record Claw(String arm, String bone, Vector3f tip) {}
        private record Drape(String[] bones, Vector3f tip, float rootRadius, float tipRadius, float side, Predicate<Entity> condition) {}

        private final String body;
        private final List<Limb> limbs = new ArrayList<>();
        private final List<Claw> claws = new ArrayList<>();
        private final List<Drape> drapes = new ArrayList<>();
        private float stepUp = 6;
        private float stepDown = 5;
        private float armUp = 10;
        private float armDown = 8;
        private float maxBend = 4.5f;
        private float smoothing = 14f;
        private Predicate<Entity> condition = e -> true;
        private int[] turnGroups = {};
        private boolean warned;
        private boolean disabled;

        private Stance(String body) { this.body = body; }

        /** front/back/side is how far the foot reaches from the ankle. */
        public Stance leg(String hip, String knee, String foot, float front, float back, float side, Predicate<Entity> condition) {
            limbs.add(new Limb(new String[] {hip, knee, foot}, front, back, side, condition));
            return this;
        }

        /** A limb that stands on the pivot of its second bone. Ignored while the animation holds it up in the air. */
        public Stance arm(String shoulder, String end, float front, float back, float side, Predicate<Entity> condition) {
            limbs.add(new Limb(new String[] {shoulder, end}, front, back, side, condition));
            return this;
        }

        /**
         * Digs the claw at the end of an arm into the ground.
         *
         * @param arm The second bone of that {@link #arm}.
         * @param tipX Position of the claw's tip as shown in Blockbench, without any animation.
         */
        public Stance claw(String arm, String claw, float tipX, float tipY, float tipZ) {
            claws.add(new Claw(arm, claw, restPosition(tipX, tipY, tipZ)));
            return this;
        }

        /**
         * Something long that lies on the ground, like a tail. Follows the ground below every bone, so it bends over steps and hangs down from edges.
         * Parts that the animation holds up in the air only get pushed out of the ground.
         *
         * @param tipX Position of the end of the last bone as shown in Blockbench, without any animation.
         * @param rootRadius How far the middle of the first bone is above the ground when it lies on it.
         * @param tipRadius Same for the end of the last bone.
         * @param side How far it reaches to the sides.
         */
        public Stance drape(float tipX, float tipY, float tipZ, float rootRadius, float tipRadius, float side, Predicate<Entity> condition, String... bonesRootToTip) {
            drapes.add(new Drape(bonesRootToTip, restPosition(tipX, tipY, tipZ), rootRadius / 16f, tipRadius / 16f, side / 16f, condition));
            return this;
        }

        /** Same conversion GeckoLib does for the pivots. */
        private static Vector3f restPosition(float x, float y, float z) { return new Vector3f(-x / 16f, y / 16f, z / 16f); }

        /** How far up and down legs look for ground. Anything higher counts as a wall. Default 6, 5. */
        public Stance legReach(float up, float down) { this.stepUp = up; this.stepDown = down; return this; }

        /** Same for arms. Default 10, 8. */
        public Stance armReach(float up, float down) { this.armUp = up; this.armDown = down; return this; }

        /** How far a foot can be above its normal height before the body gets raised with it. Default 4.5. */
        public Stance maxBend(float v) { this.maxBend = v; return this; }

        /** How fast the limbs adjust (higher = snappier). Default 14. */
        public Stance smoothing(float perSecond) { this.smoothing = perSecond; return this; }

        /** Which limbs step together while turning on the spot, in the order they were added. Needs {@link IKSystem#turnSteps}. */
        public Stance turnGroups(int... groups) { this.turnGroups = groups; return this; }

        private int turnGroup(int limb) { return limb < turnGroups.length ? turnGroups[limb] : -1; }

        /** Only stand while this is true (e.g. e -> !e.isSwimming()). */
        public Stance when(Predicate<Entity> condition) { this.condition = condition; return this; }
    }

    /**
     * Something long that gets dragged along behind, like the tail of a snake. Every bone follows the one before it, so it goes through the same turns.
     * Only changes which way the bones point seen from above, how high they are still comes from the animation (or from {@link Stance#drape}).
     */
    public static final class Trail {
        private final String[] bones;
        private final Vector3f tip;
        private float maxBend = 30;
        private float wave = 0;
        private float waveLength = 64;
        private Predicate<Entity> condition = e -> true;
        private Predicate<Entity> waveCondition = e -> true;
        private boolean disabled;

        private Trail(Vector3f tip, String[] bones) { this.tip = tip; this.bones = bones; }

        /** How many degrees a bone can turn away from the one before it. Default 30. */
        public Trail maxBend(float degrees) { this.maxBend = degrees; return this; }

        /**
         * Makes it slither instead of being straight behind.
         *
         * @param degrees How strong the curves are. Default 0.
         * @param length How long a left and right curve are together, in pixels. Default 64.
         */
        public Trail wave(float degrees, float length) { this.wave = degrees; this.waveLength = length; return this; }

        /** Only slither while this is true, else it still follows but is straight. */
        public Trail waveWhen(Predicate<Entity> condition) { this.waveCondition = condition; return this; }

        /** Uses just the animation while this is false. */
        public Trail when(Predicate<Entity> condition) { this.condition = condition; return this; }
    }

    private static final class TrailState {
        final TrailSolver solver;
        float weight;
        float wave = 1;
        double lastTime = -1;

        TrailState(Trail c) {
            this.solver = new TrailSolver(c.bones.length, Math.toRadians(c.maxBend), Math.toRadians(c.wave), c.waveLength / 16);
        }
    }

    private final List<Trail> trails = new ArrayList<>();
    private final Map<Entity, List<TrailState>> trailStates = new WeakHashMap<>();

    /** The tip is the end of the last bone as shown in Blockbench, without any animation. */
    public Trail trail(float tipX, float tipY, float tipZ, String... bonesRootToTip) {
        if (bonesRootToTip.length == 0) throw new IllegalArgumentException("A trail needs at least one bone");
        Trail c = new Trail(Stance.restPosition(tipX, tipY, tipZ), bonesRootToTip);
        trails.add(c);
        return c;
    }

    private static void solveTrail(Trail c, TrailState s, GeoModel<?> model, Entity entity, Space sp, double time) {
        double dt = s.lastTime < 0 ? 0 : MathHelper.clamp(time - s.lastTime, 0.0, 0.25);
        s.lastTime = time;
        boolean active = c.condition.test(entity);
        s.weight += ((active ? 1 : 0) - s.weight) * approach(6, dt);
        if (!active && s.weight < 0.001f) {
            s.weight = 0;
            s.solver.reset();
            return;
        }

        s.wave += ((c.waveCondition.test(entity) ? 1 : 0) - s.wave) * approach(3, dt);

        int n = c.bones.length;
        GeoBone[] bones = new GeoBone[n];
        for (int i = 0; i < n; i++) {
            bones[i] = model.getBone(c.bones[i]).orElse(null);
            if (bones[i] == null) throw new IllegalStateException("Bone '" + c.bones[i] + "' was not found in the model");
        }

        Vec3d[] joints = new Vec3d[n + 1];
        for (int i = 0; i <= n; i++) joints[i] = sp.world(i < n ? jointPos(bones[i]) : trailEnd(c, bones, n - 1));
        double[] length = new double[n], animated = new double[n];
        for (int i = 0; i < n; i++) {
            length[i] = joints[i + 1].subtract(joints[i]).horizontalLength();
            animated[i] = angle(joints[i], joints[i + 1]);
        }
        double behind = angle(sp.origin, sp.world(new Vector3f(0, 0, 1)));
        double[] goals = s.solver.solve(joints[0].x, joints[0].z, behind, length, animated, sp.scale, time, dt, s.wave);

        for (int i = 0; i < n; i++) {
            if (length[i] < 1.0e-4) continue; // Points straight up or down.
            double now = angle(sp.world(jointPos(bones[i])), sp.world(trailEnd(c, bones, i)));
            double goal = animated[i] + TrailSolver.wrap(goals[i] - animated[i]) * s.weight;
            setModelRotation(bones[i], new Quaternionf().rotationY((float) -TrailSolver.wrap(goal - now)).mul(frame(bones[i]).q));
        }
    }

    private static Vector3f trailEnd(Trail c, GeoBone[] bones, int i) {
        return i + 1 < bones.length ? jointPos(bones[i + 1]) : frame(bones[i]).m.transformPosition(new Vector3f(c.tip));
    }

    private static double angle(Vec3d from, Vec3d to) { return Math.atan2(to.z - from.z, to.x - from.x); }

    private static final float ARM_PLANTED = 10 / 16f; // Highest an arm can be lifted during a step.
    private static final float ARM_RAISED = 14 / 16f; // From here on it isn't used for standing.
    private static final float MIN_LEG_LENGTH = 4.6f / 16f;
    private static final float DRAPE_REACH = 16; // How far up and down it looks for ground, in pixels.
    private static final float DRAPE_LYING = 10 / 16f; // Highest a part can be animated to still count as lying down.
    private static final float DRAPE_RAISED = 14 / 16f; // From here on it's held up in the air.
    private static final float DRAPE_SMOOTHING = 10; // How fast it moves onto or off a block, higher is snappier.
    private static final float DRAPE_MAX_TURN = (float) Math.toRadians(50);
    private static final float CLAW_HEIGHT = 0.4f / 16f; // The tip is the middle of the claw, this leaves just its point in the ground.
    private static final float CLAW_MAX_TURN = (float) Math.toRadians(75);
    private static final Chain STANCE_CHAIN = new Chain(null, new String[0]).iterations(24);

    private final List<Stance> stances = new ArrayList<>();
    private final Map<Entity, List<StanceState>> stanceStates = new WeakHashMap<>();

    public Stance stance(String bodyBone) {
        Stance s = new Stance(bodyBone);
        stances.add(s);
        return s;
    }

    public Chain chain(Preset preset, String... bonesRootToTip) {
        if (bonesRootToTip.length == 0) throw new IllegalArgumentException("A chain needs at least one bone");
        Chain c = new Chain(preset, bonesRootToTip);
        chains.add(c);
        return c;
    }

    public Chain chain(String presetId, String... bonesRootToTip) {
        Preset p = PRESETS.get(presetId);
        if (p == null) throw new IllegalArgumentException("Unknown IK preset: " + presetId);
        return chain(p, bonesRootToTip);
    }

    public IKSystem modelScale(float scale) {
        this.modelScale = scale;
        return this;
    }
    public void update(GeoModel<?> model, Entity entity, float tickDelta) {
        if (chains.isEmpty() && stances.isEmpty() && legs.isEmpty() && trails.isEmpty()) return;

        float yaw = entity instanceof LivingEntity living
                ? MathHelper.lerpAngleDegrees(tickDelta, living.prevBodyYaw, living.bodyYaw)
                : entity.getYaw(tickDelta);

        // The renderer scales the model by the entity's scale as well.
        float scale = entity instanceof LivingEntity living ? modelScale * living.getScale() : modelScale;
        if (scale <= 0) return;

        Space space = new Space(entity.getLerpedPos(tickDelta), yaw, scale, WallTilt.of(entity), tickDelta);
        double time = (entity.age + tickDelta) / 20.0;
        TurnState turn = updateTurn(entity, yaw, time);
        if (turn != null) for (Leg leg : legs) solveLeg(leg, turn, model);

        // Before the stances, because those have to know where it is to lay it on the ground.
        List<TrailState> trailList = trailStates.computeIfAbsent(entity, e -> new ArrayList<>());
        while (trailList.size() < trails.size()) trailList.add(new TrailState(trails.get(trailList.size())));
        for (int i = 0; i < trails.size(); i++) {
            Trail c = trails.get(i);
            if (c.disabled) continue;
            try {
                solveTrail(c, trailList.get(i), model, entity, space, time);
            } catch (RuntimeException ex) {
                c.disabled = true;
                LOGGER.error("IK trail {} crashed and was disabled", String.join(",", c.bones), ex);
            }
        }

        List<StanceState> stanceList = stanceStates.computeIfAbsent(entity, e -> new ArrayList<>());
        while (stanceList.size() < stances.size()) stanceList.add(new StanceState(stances.get(stanceList.size())));

        for (int i = 0; i < stances.size(); i++) {
            Stance c = stances.get(i);
            if (c.disabled) continue;
            try {
                solveStance(c, stanceList.get(i), model, entity, space, time, turn);
            } catch (RuntimeException ex) {
                c.disabled = true;
                LOGGER.error("IK stance of {} crashed and was disabled", c.body, ex);
            }
        }

        List<ChainState> list = states.computeIfAbsent(entity, e -> new ArrayList<>());
        while (list.size() < chains.size()) list.add(new ChainState());

        for (int i = 0; i < chains.size(); i++) {
            Chain c = chains.get(i);
            if (c.disabled) continue;
            try {
                solveChain(c, list.get(i), model, entity, space, time, tickDelta, turn);
            } catch (RuntimeException ex) {
                c.disabled = true;
                LOGGER.error("IK chain {} crashed and was disabled", String.join(",", c.bones), ex);
            }
        }
    }

    private void solveChain(Chain c, ChainState s, GeoModel<?> model, Entity entity,
                            Space sp, double time, float tickDelta, @Nullable TurnState turn) {
        int n = c.bones.length;
        GeoBone[] bones = new GeoBone[n];
        for (int i = 0; i < n; i++) {
            bones[i] = model.getBone(c.bones[i]).orElse(null);
            if (bones[i] == null) {
                if (!c.warned) {
                    c.warned = true;
                    LOGGER.warn("IK bone '{}' was not found in the model", c.bones[i]);
                }
                return;
            }
        }

        if (s.post != null) {
            for (int i = 0; i < n; i++) {
                if (same(bones[i], s.post, i * 6)) write(bones[i], s.pre, i * 6);
            }
            s.post = null;
        }
        float[] pre = read(bones);
        Vector3f[] joint = new Vector3f[n];
        for (int i = 0; i < n; i++) joint[i] = jointPos(bones[i]);
        List<Vec3d> jointsW = new ArrayList<>(n);

        for (Vector3f j : joint) {
            jointsW.add(sp.world(j));
        }

        Vec3d tipW = jointsW.get(n - 1);
        Vec3d stepW = tipW;
        if (turn != null && n > 1 && turn.isMoved(c.turnGroup) && c.condition.test(entity)) {
            float length = 0;
            for (int i = 0; i < n - 1; i++) length += joint[i].distance(joint[i + 1]);
            // Legs that are held up in the air don't step.
            float weight = 1 - MathHelper.clamp((joint[n - 1].y / length - 0.15f) / 0.13f, 0, 1);
            stepW = sp.world(turn.move(c.turnGroup, joint[n - 1], weight).add(0, turn.lift[c.turnGroup] * weight, 0));
        }
        Vec3d rootW = jointsW.getFirst();

        Vec3d anchor = n > 1
                ? rootW
                : entity.getPos().add(0, entity.getHeight() * 0.5, 0);

        Vec3d target = c.condition.test(entity)
                ? c.preset.target(new Context(
                CachedWorld.getFor(entity.getWorld()),
                entity,
                rootW,
                stepW,
                anchor,
                tickDelta,
                jointsW
        )) : null;
        Vec3d desired = target == null ? Vec3d.ZERO : target.subtract(stepW);

        double dt = s.lastTime < 0 ? 0 : MathHelper.clamp(time - s.lastTime, 0.0, 0.25);
        s.lastTime = time;
        double k = c.smoothing <= 0 ? 1.0 : 1.0 - Math.exp(-c.smoothing * dt);
        s.offset = s.offset.add(desired.subtract(s.offset).multiply(k));

        Vec3d off = s.offset.add(stepW.subtract(tipW)).multiply(c.weight);
        if (off.lengthSquared() < 1.0e-6) return; // less than 1mm: nothing to do

        Vector3f goal = sp.model(tipW.add(off));
        if (n == 1) translateBone(bones[0], joint[0], goal);
        else aimBones(bones, joint, goal, c);

        s.pre = pre;
        s.post = read(bones);
    }

    // region Stance
    private void solveStance(Stance c, StanceState s, GeoModel<?> model, Entity entity, Space sp, double time, @Nullable TurnState turn) {
        double dt = s.lastTime < 0 ? 1 : MathHelper.clamp(time - s.lastTime, 0.0, 0.25);
        s.lastTime = time;

        boolean active = c.condition.test(entity);
        s.weight += ((active ? 1 : 0) - s.weight) * approach(10, dt);
        if (!active && s.weight < 0.001f) {
            s.reset();
            return;
        }

        int n = c.limbs.size();
        GeoBone body = model.getBone(c.body).orElse(null);
        GeoBone[][] bones = new GeoBone[n][];
        boolean missing = body == null;
        for (int i = 0; i < n; i++) {
            String[] names = c.limbs.get(i).bones();
            bones[i] = new GeoBone[names.length];
            for (int j = 0; j < names.length; j++) {
                bones[i][j] = model.getBone(names[j]).orElse(null);
                missing |= bones[i][j] == null;
            }
        }
        GeoBone[][] drapes = new GeoBone[c.drapes.size()][];
        for (int i = 0; i < drapes.length; i++) {
            String[] names = c.drapes.get(i).bones();
            drapes[i] = new GeoBone[names.length];
            for (int j = 0; j < names.length; j++) {
                drapes[i][j] = model.getBone(names[j]).orElse(null);
                missing |= drapes[i][j] == null;
            }
        }
        GeoBone[] claws = new GeoBone[c.claws.size()];
        for (int i = 0; i < claws.length; i++) {
            claws[i] = model.getBone(c.claws.get(i).bone()).orElse(null);
            missing |= claws[i] == null;
        }
        if (missing) {
            if (!c.warned) LOGGER.warn("A bone used by the IK stance of '{}' was not found in the model", c.body);
            c.warned = true;
            return;
        }

        // How much higher or lower the ground is below each limb, compared to the flat ground of the animation.
        Vector3f[] tips = new Vector3f[n];
        float[] planted = new float[n];
        float[] lifts = new float[n];
        float limb = approach(c.smoothing, dt);
        float sum = 0, count = 0;
        float lowest = -Float.MAX_VALUE, highest = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            Stance.Limb l = c.limbs.get(i);
            GeoBone[] b = bones[i];
            Vector3f root = jointPos(b[0]);
            Vector3f tip = tips[i] = jointPos(b[b.length - 1]);

            planted[i] = l.condition().test(entity) ? 1 : 0;
            if (l.isArm()) planted[i] *= 1 - MathHelper.clamp((tip.y - ARM_PLANTED) / (ARM_RAISED - ARM_PLANTED), 0, 1);
            if (turn != null && turn.isMoved(c.turnGroup(i))) {
                tip = tips[i] = turn.move(c.turnGroup(i), tip, 1);
                lifts[i] = turn.lift[c.turnGroup(i)];
            }

            float ground = planted[i] > 0 ? findGround(c, l, tip, entity, sp) : 0;
            s.ground[i] += (ground - s.ground[i]) * limb;
            if (planted[i] <= 0) continue;

            sum += s.ground[i] * planted[i];
            count += planted[i];
            if (l.isArm()) continue;

            // The body can't be so high that this leg doesn't reach, or so low that it's folded up.
            float length = 0.985f * (root.distance(jointPos(b[1])) + jointPos(b[1]).distance(tip));
            float dx = tip.x - root.x, dz = tip.z - root.z;
            float spare = (float) Math.sqrt(Math.max(length * length - dx * dx - dz * dz, 0)) - (root.y - tip.y);
            highest = Math.min(highest, s.ground[i] + Math.max(spare, 0));
            lowest = Math.max(lowest, s.ground[i] - c.maxBend / 16f);
        }

        // How high they are on flat ground, before anything gets moved.
        float[][] drapeHeights = new float[drapes.length][];
        for (int i = 0; i < drapes.length; i++) {
            drapeHeights[i] = new float[drapes[i].length];
            for (int j = 0; j < drapes[i].length; j++) drapeHeights[i][j] = drapeEnd(c.drapes.get(i), drapes[i], j).y;
        }

        float bodyHeight = count <= 0 ? 0 : Math.min(Math.max(sum / count, lowest), highest);
        s.body += (bodyHeight - s.body) * approach(c.smoothing * 0.6f, dt);

        Vector3f bodyPos = jointPos(body);
        translateBone(body, bodyPos, new Vector3f(bodyPos).add(0, s.body * s.weight, 0));

        for (int i = 0; i < n; i++) {
            float weight = planted[i] * s.weight;
            if (weight <= 0) continue; // Just moves along with the body.
            GeoBone[] b = bones[i];
            Vector3f[] joint = new Vector3f[b.length];
            for (int j = 0; j < b.length; j++) joint[j] = jointPos(b[j]);

            Vector3f goal = new Vector3f(tips[i]).add(0, s.ground[i] + lifts[i], 0);
            goal = new Vector3f(joint[b.length - 1]).lerp(goal, weight);
            if (c.limbs.get(i).isArm()) reachHeight(joint[0], joint[1], goal);
            else keepDistance(joint[0], goal);

            // The foot or hand stays as flat as it was.
            Quaternionf tipRotation = frame(b[b.length - 1]).q;
            if (turn != null && !c.limbs.get(i).isArm() && turn.isMoved(c.turnGroup(i))) tipRotation.premul(turn.rotation(c.turnGroup(i), weight));
            aimBones(b, joint, goal, STANCE_CHAIN);
            setModelRotation(b[b.length - 1], tipRotation);
        }

        for (int i = 0; i < drapes.length; i++) solveDrape(c.drapes.get(i), i, s, drapes[i], drapeHeights[i], entity, sp, dt);

        for (int i = 0; i < claws.length; i++) {
            Stance.Claw claw = c.claws.get(i);
            float weight = 0, lift = 0;
            for (int j = 0; j < n; j++) {
                String[] names = c.limbs.get(j).bones();
                if (names[names.length - 1].equals(claw.arm())) {
                    weight = planted[j] * s.weight;
                    lift = lifts[j];
                }
            }
            if (weight <= 0) continue;

            Vector3f tip = frame(claws[i]).m.transformPosition(new Vector3f(claw.tip()));
            float ground = groundBelow(entity, sp, tip.x, tip.z, c.armUp, c.armDown);
            if (Float.isInfinite(ground)) ground = s.claws[i]; // Off the edge or in a wall, keeps the angle it had.
            s.claws[i] += (ground - s.claws[i]) * limb;
            turnToHeight(claws[i], tip, MathHelper.lerp(weight, tip.y, s.claws[i] + CLAW_HEIGHT + lift), CLAW_MAX_TURN);
        }
    }

    private static void solveDrape(Stance.Drape d, int index, StanceState s, GeoBone[] bones, float[] heights, Entity entity, Space sp, double dt) {
        float[] offsets = s.drapes[index], speeds = s.drapeSpeeds[index];
        boolean active = d.condition().test(entity);
        s.drapeWeights[index] += ((active ? 1 : 0) - s.drapeWeights[index]) * approach(6, dt);
        if (!active && s.drapeWeights[index] < 0.001f) {
            s.drapeWeights[index] = 0;
            Arrays.fill(offsets, 0);
            Arrays.fill(speeds, 0);
            return;
        }
        float weight = s.drapeWeights[index] * s.weight;

        int n = bones.length;
        double[] x = new double[n + 1], y = new double[n + 1], z = new double[n + 1];
        double[] flat = new double[n + 1], lying = new double[n + 1], radius = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            Vector3f joint = i == 0 ? jointPos(bones[0]) : drapeEnd(d, bones, i - 1);
            Vec3d point = sp.world(new Vector3f(joint.x, 0, joint.z));
            x[i] = point.x;
            y[i] = joint.y * sp.scale;
            z[i] = point.z;
            float height = i == 0 ? joint.y : heights[i - 1];
            flat[i] = height * sp.scale;
            lying[i] = 1 - MathHelper.clamp((height - DRAPE_LYING) / (DRAPE_RAISED - DRAPE_LYING), 0, 1);
            radius[i] = getRadius(d, bones, i) * sp.scale;
        }

        double reach = DRAPE_REACH / 16 * sp.scale;
        Map<Long, List<DrapeSolver.Surface>> columns = new HashMap<>();
        DrapeSolver.Ground ground = (blockX, blockZ) -> columns.computeIfAbsent(BlockPos.asLong(blockX, 0, blockZ),
                key -> findSurfaces(entity, blockX, blockZ, sp.origin.y, reach));
        double[] goals = new DrapeSolver(ground, radius, d.side() * sp.scale, reach, DRAPE_MAX_TURN).solve(x, y, z, flat, lying);

        float fade = (float) Math.exp(-DRAPE_SMOOTHING * dt);
        for (int i = 0; i < n; i++) {
            // Starts and stops slowly, so it slides over blocks instead of snapping onto them.
            float goal = (float) (goals[i + 1] / sp.scale) - heights[i];
            float distance = offsets[i] - goal;
            float change = (float) ((speeds[i] + DRAPE_SMOOTHING * distance) * dt);
            speeds[i] = (speeds[i] - DRAPE_SMOOTHING * change) * fade;
            offsets[i] = goal + (distance + change) * fade;

            Vector3f end = drapeEnd(d, bones, i);
            turnToHeight(bones[i], end, MathHelper.lerp(weight, end.y, heights[i] + offsets[i]), DRAPE_MAX_TURN);
        }
    }

    /** The first ground above or below the feet that has space on top, so ceilings don't count. */
    private static List<DrapeSolver.Surface> findSurfaces(Entity entity, int x, int z, double feet, double reach) {
        World world = entity.getWorld();
        ShapeContext context = ShapeContext.of(entity);
        BlockPos.Mutable pos = new BlockPos.Mutable(x, MathHelper.floor(feet + 0.01), z);
        VoxelShape shape = world.getBlockState(pos).getCollisionShape(world, pos, context);
        if (shape.isEmpty()) {
            while (shape.isEmpty()) {
                pos.move(Direction.DOWN);
                if (pos.getY() + 1 < feet - reach) return List.of();
                shape = world.getBlockState(pos).getCollisionShape(world, pos, context);
            }
        } else {
            while (true) {
                if (pos.getY() > feet + reach) return List.of(new DrapeSolver.Surface(x, z, x + 1, z + 1, DrapeSolver.WALL));
                pos.move(Direction.UP);
                VoxelShape above = world.getBlockState(pos).getCollisionShape(world, pos, context);
                if (above.isEmpty()) break;
                shape = above;
            }
            pos.move(Direction.DOWN);
        }

        List<DrapeSolver.Surface> surfaces = new ArrayList<>();
        for (Box box : shape.getBoundingBoxes()) {
            surfaces.add(new DrapeSolver.Surface(x + box.minX, z + box.minZ, x + box.maxX, z + box.maxZ, pos.getY() + box.maxY - feet));
        }
        return surfaces;
    }

    private static float getRadius(Stance.Drape d, GeoBone[] bones, float bone) {
        return MathHelper.lerp(bone / bones.length, d.rootRadius(), d.tipRadius());
    }

    private static Vector3f drapeEnd(Stance.Drape d, GeoBone[] bones, int i) {
        return i + 1 < bones.length ? jointPos(bones[i + 1]) : frame(bones[i]).m.transformPosition(new Vector3f(d.tip()));
    }

    /** Turns the bone up or down until this point of it is at the given height. */
    private static void turnToHeight(GeoBone bone, Vector3f point, float height, float maxTurn) {
        Vector3f root = jointPos(bone);
        Vector3f from = new Vector3f(point).sub(root);
        float length = from.length();
        float horizontal = (float) Math.sqrt(from.x * from.x + from.z * from.z);
        if (length < 1.0e-5f || horizontal < 1.0e-5f) return;

        float pitch = (float) Math.asin(MathHelper.clamp(from.y / length, -1, 1));
        float goal = (float) Math.asin(MathHelper.clamp((height - root.y) / length, -0.98f, 0.98f));
        goal = MathHelper.clamp(goal, pitch - maxTurn, pitch + maxTurn);

        float k = (float) Math.cos(goal) * length / horizontal;
        Vector3f to = new Vector3f(from.x * k, (float) Math.sin(goal) * length, from.z * k);
        setModelRotation(bone, new Quaternionf().rotationTo(from.normalize(), to.normalize()).mul(frame(bone).q));
    }

    /** Height of the ground in model space. Negative infinity if there's none in reach, positive infinity inside of a wall. */
    private static float groundBelow(Entity entity, Space sp, float x, float z, float up, float down) {
        Vec3d point = sp.world(new Vector3f(x, 0, z));
        BlockHitResult hit = entity.getWorld().raycast(new RaycastContext(
                new Vec3d(point.x, sp.origin.y + up / 16.0 * sp.scale, point.z),
                new Vec3d(point.x, sp.origin.y - down / 16.0 * sp.scale, point.z),
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                entity
        ));
        if (hit.getType() != HitResult.Type.BLOCK) return Float.NEGATIVE_INFINITY;
        if (hit.isInsideBlock()) return Float.POSITIVE_INFINITY;
        return (float) ((hit.getPos().y - sp.origin.y) / sp.scale);
    }

    /** Height of the highest ground below the foot in model space, or 0 if there's none in reach. */
    private static float findGround(Stance c, Stance.Limb limb, Vector3f tip, Entity entity, Space sp) {
        double up = (limb.isArm() ? c.armUp : c.stepUp) / 16.0 * sp.scale;
        double down = (limb.isArm() ? c.armDown : c.stepDown) / 16.0 * sp.scale;
        double best = Double.NEGATIVE_INFINITY;

        // Close enough together that no block fits in between.
        int length = Math.max(1, (int) Math.ceil((limb.front() + limb.back()) / 16.0 * sp.scale));
        int width = Math.max(1, (int) Math.ceil(limb.side() * 2 / 16.0 * sp.scale));
        for (int i = 0; i <= length; i++) {
            for (int j = 0; j <= width; j++) {
                float z = MathHelper.lerp((float) i / length, -limb.front(), limb.back()) / 16f;
                float x = MathHelper.lerp((float) j / width, -limb.side(), limb.side()) / 16f;
                Vec3d point = sp.world(new Vector3f(tip).add(x, 0, z));
                BlockHitResult hit = entity.getWorld().raycast(new RaycastContext(
                        new Vec3d(point.x, sp.origin.y + up, point.z),
                        new Vec3d(point.x, sp.origin.y - down, point.z),
                        RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE,
                        entity
                ));
                if (hit.getType() != HitResult.Type.BLOCK || hit.isInsideBlock()) continue; // Nothing there, or a wall.
                best = Math.max(best, hit.getPos().y - sp.origin.y);
            }
        }
        return best == Double.NEGATIVE_INFINITY ? 0 : (float) (best / sp.scale);
    }

    /** Moves the goal in or out, so a limb of a fixed length ends up at the right height. */
    private static void reachHeight(Vector3f root, Vector3f tip, Vector3f goal) {
        float length = root.distance(tip);
        float dy = MathHelper.clamp(goal.y - root.y, -0.98f * length, 0.98f * length);
        float dx = goal.x - root.x, dz = goal.z - root.z;
        float horizontal = (float) Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 1.0e-5f) return;
        float k = (float) Math.sqrt(length * length - dy * dy) / horizontal;
        goal.set(root.x + dx * k, root.y + dy, root.z + dz * k);
    }

    private static void keepDistance(Vector3f root, Vector3f goal) {
        Vector3f d = new Vector3f(goal).sub(root);
        float length = d.length();
        if (length < 1.0e-5f || length >= MIN_LEG_LENGTH) return;
        goal.set(root).fma(MIN_LEG_LENGTH / length, d);
    }

    private static void setModelRotation(GeoBone bone, Quaternionf rotation) {
        Vector3f e = RotationUtils.getEulerAnglesZYX(new Quaternionf(frame(bone.getParent()).q).invert().mul(rotation));
        bone.setRotX(e.x);
        bone.setRotY(e.y);
        bone.setRotZ(e.z);
    }

    private static float approach(float perSecond, double dt) {
        return perSecond <= 0 ? 1 : (float) (1.0 - Math.exp(-perSecond * dt));
    }

    private static final class StanceState {
        final float[] ground;
        final float[] claws;
        final float[][] drapes;
        final float[][] drapeSpeeds;
        final float[] drapeWeights;
        float body;
        float weight;
        double lastTime = -1;

        StanceState(Stance stance) {
            this.ground = new float[stance.limbs.size()];
            this.claws = new float[stance.claws.size()];
            this.drapes = new float[stance.drapes.size()][];
            for (int i = 0; i < this.drapes.length; i++) this.drapes[i] = new float[stance.drapes.get(i).bones().length];
            this.drapeSpeeds = new float[this.drapes.length][];
            for (int i = 0; i < this.drapes.length; i++) this.drapeSpeeds[i] = new float[this.drapes[i].length];
            this.drapeWeights = new float[this.drapes.length];
        }

        void reset() {
            Arrays.fill(ground, 0);
            Arrays.fill(claws, 0);
            for (float[] drape : drapes) Arrays.fill(drape, 0);
            for (float[] speeds : drapeSpeeds) Arrays.fill(speeds, 0);
            Arrays.fill(drapeWeights, 0);
            body = 0;
            weight = 0;
        }
    }
    // endregion

    private static void translateBone(GeoBone b, Vector3f from, Vector3f to) {
        Frame parent = frame(b.getParent());
        Vector3f d = new Vector3f(to).sub(from);
        new Matrix4f(parent.m).invert().transformDirection(d);
        // GeckoLib renders position as translate(-posX, posY, posZ) / 16
        b.setPosX(b.getPosX() - d.x * 16f);
        b.setPosY(b.getPosY() + d.y * 16f);
        b.setPosZ(b.getPosZ() + d.z * 16f);
    }

    private static void aimBones(GeoBone[] bones, Vector3f[] joint, Vector3f goal, Chain c) {
        int n = bones.length;
        float[] len = new float[n - 1];
        float total = 0;
        for (int i = 0; i < n - 1; i++) {
            len[i] = joint[i].distance(joint[i + 1]);
            total += len[i];
        }
        if (total < 1.0e-5f) return;

        Vector3f[] p = new Vector3f[n];
        for (int i = 0; i < n; i++) p[i] = new Vector3f(joint[i]);
        fabrik(p, len, total, goal, c);

        for (int i = 0; i < n - 1; i++) {
            Frame fi = frame(bones[i]);
            Frame parent = frame(bones[i].getParent());
            Vector3f ji = pivotInModelSpace(bones[i], fi);
            Vector3f jn = pivotInModelSpace(bones[i + 1], frame(bones[i + 1]));

            Vector3f cur = new Vector3f(jn).sub(ji);
            Vector3f want = new Vector3f(p[i + 1]).sub(ji);
            if (cur.lengthSquared() < 1.0e-10f || want.lengthSquared() < 1.0e-10f) continue;
            cur.normalize();
            want.normalize();

            Quaternionf delta = new Quaternionf().rotationTo(cur, want);
            Quaternionf local = new Quaternionf(parent.q).invert().mul(delta).mul(fi.q).normalize();
            Vector3f e = RotationUtils.getEulerAnglesZYX(local);
            bones[i].setRotX(e.x);
            bones[i].setRotY(e.y);
            bones[i].setRotZ(e.z);
        }
    }

    private static void fabrik(Vector3f[] p, float[] len, float total, Vector3f goal, Chain c) {
        int n = p.length;
        Vector3f root = new Vector3f(p[0]);
        float dist = root.distance(goal);
        if (dist >= total) {
            Vector3f dir = new Vector3f(goal).sub(root).div(dist);
            float acc = 0;
            for (int i = 1; i < n; i++) {
                acc += len[i - 1];
                p[i].set(root).fma(acc, dir);
            }
            return;
        }

        if (c.keepShape) {
            Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(p[n - 1]).sub(root), new Vector3f(goal).sub(root));
            for (int i = 1; i < n; i++) turn.transform(p[i].sub(root)).add(root);
        }

        if (n > 2) {
            Vector3f axis = new Vector3f(p[n - 1]).sub(root);
            float axisLen = axis.length();
            boolean straight = true;
            for (int i = 1; i < n - 1 && straight; i++) {
                float off = new Vector3f(axis).cross(new Vector3f(p[i]).sub(root)).length() / Math.max(axisLen, 1.0e-6f);
                if (off > 0.01f * total) straight = false;
            }
            if (straight) for (int i = 1; i < n - 1; i++) p[i].fma(0.1f * total, c.bendHint);
        }

        for (int it = 0; it < c.iterations; it++) {
            p[n - 1].set(goal);
            for (int i = n - 2; i >= 0; i--) place(p[i + 1], p[i], len[i], p[i]);
            p[0].set(root);
            for (int i = 1; i < n; i++) place(p[i - 1], p[i], len[i - 1], p[i]);
            if (p[n - 1].distance(goal) < 0.001f) break;
        }
    }

    private static void place(Vector3f anchor, Vector3f toward, float length, Vector3f out) {
        float dx = toward.x - anchor.x, dy = toward.y - anchor.y, dz = toward.z - anchor.z;
        float l2 = dx * dx + dy * dy + dz * dz;
        if (l2 < 1.0e-12f) { dx = 0; dy = 1; dz = 0; l2 = 1; }
        float s = length / (float) Math.sqrt(l2);
        out.set(anchor.x + dx * s, anchor.y + dy * s, anchor.z + dz * s);
    }

    private static final class Frame {
        final Matrix4f m = new Matrix4f();
        final Quaternionf q = new Quaternionf();
    }

    private static Frame frame(@Nullable GeoBone b) {
        if (b == null) return new Frame();
        Frame f = frame(b.getParent());
        float px = b.getPivotX() / 16f, py = b.getPivotY() / 16f, pz = b.getPivotZ() / 16f;
        f.m.translate(-b.getPosX() / 16f, b.getPosY() / 16f, b.getPosZ() / 16f)
                .translate(px, py, pz)
                .rotateZ(b.getRotZ()).rotateY(b.getRotY()).rotateX(b.getRotX())
                .scale(b.getScaleX(), b.getScaleY(), b.getScaleZ())
                .translate(-px, -py, -pz);
        f.q.rotateZ(b.getRotZ()).rotateY(b.getRotY()).rotateX(b.getRotX());
        return f;
    }

    private static Vector3f pivotInModelSpace(GeoBone b, Frame f) {
        Vector3f v = new Vector3f(b.getPivotX() / 16f, b.getPivotY() / 16f, b.getPivotZ() / 16f);
        f.m.transformPosition(v);
        return v;
    }

    private static Vector3f jointPos(GeoBone b) {
        return pivotInModelSpace(b, frame(b));
    }

    private static final class Space {
        final Vec3d origin;
        final Quaternionf toWorld;
        final Quaternionf toModel;
        final float scale;

        Space(Vec3d origin, float bodyYawDegrees, float scale, @Nullable WallTilt tilt, float tickDelta) {
            this.origin = tilt == null ? origin : origin.add(new Vec3d(tilt.getOffset(tickDelta)));
            this.scale = scale;
            // Same rotation the entity renderer applies: 180 - bodyYaw around Y.
            this.toWorld = new Quaternionf().rotationY((float) Math.toRadians(180.0 - bodyYawDegrees));
            if (tilt != null) this.toWorld.premul(tilt.getRotation(tickDelta));
            this.toModel = new Quaternionf(toWorld).invert();
        }

        Vec3d world(Vector3f p) {
            Vector3f v = new Vector3f(p).mul(scale);
            toWorld.transform(v);
            return origin.add(v.x, v.y, v.z);
        }

        Vector3f model(Vec3d w) {
            Vector3f v = new Vector3f((float) (w.x - origin.x), (float) (w.y - origin.y), (float) (w.z - origin.z));
            toModel.transform(v);
            return v.div(scale);
        }
    }

    private static final class ChainState {
        float[] pre;   // bone values after animation, before IK
        float[] post;  // bone values after IK
        Vec3d offset = Vec3d.ZERO;
        double lastTime = -1;
    }

    private static float[] read(GeoBone[] bones) {
        float[] v = new float[bones.length * 6];
        for (int i = 0; i < bones.length; i++) {
            GeoBone b = bones[i];
            int o = i * 6;
            v[o] = b.getRotX();
            v[o + 1] = b.getRotY();
            v[o + 2] = b.getRotZ();
            v[o + 3] = b.getPosX();
            v[o + 4] = b.getPosY();
            v[o + 5] = b.getPosZ();
        }
        return v;
    }

    private static void write(GeoBone b, float[] v, int o) {
        b.setRotX(v[o]);
        b.setRotY(v[o + 1]);
        b.setRotZ(v[o + 2]);
        b.setPosX(v[o + 3]);
        b.setPosY(v[o + 4]);
        b.setPosZ(v[o + 5]);
    }

    private static boolean same(GeoBone b, float[] v, int o) {
        return b.getRotX() == v[o] && b.getRotY() == v[o + 1] && b.getRotZ() == v[o + 2]
                && b.getPosX() == v[o + 3] && b.getPosY() == v[o + 4] && b.getPosZ() == v[o + 5];
    }

    public abstract static class IKEntityModel<T extends GeoAnimatable> extends DefaultedEntityGeoModel<T> {
        private final IKSystem ik = new IKSystem();
        private boolean ready;

        public IKEntityModel(Identifier assetSubPath) {
            super(assetSubPath);
        }

        public IKEntityModel(Identifier assetSubPath, boolean turnsHead) {
            super(assetSubPath, turnsHead);
        }

        public IKEntityModel(Identifier assetSubpath, @Nullable String headBone) {
            super(assetSubpath, headBone);
        }

        protected abstract void setupIK(IKSystem ik);

        @Override
        public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> animationState) {
            super.setCustomAnimations(animatable, instanceId, animationState);
            if (!ready) {
                setupIK(ik);
                ready = true;
            }
            Entity entity = animationState.getData(DataTickets.ENTITY);
            if (entity == null && animatable instanceof Entity e) entity = e;
            if (entity != null) ik.update(this, entity, animationState.getPartialTick());
        }
    }
}