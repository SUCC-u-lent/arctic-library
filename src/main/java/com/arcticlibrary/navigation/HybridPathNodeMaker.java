//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.navigation;

import com.arcticlibrary.entity.FlyingEntity;
import com.arcticlibrary.navigation.scaled.ScaledBirdPathNodeMaker;
import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.block.*;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class HybridPathNodeMaker extends ScaledBirdPathNodeMaker {
    private static final float SMASH_PENALTY = 2; // How many blocks it would rather walk around than smash through one node.
    private static final float TAKE_OFF_PENALTY = 4; // Same thing, but for going through the air while it's walking.
    private static final double MARGIN = 0.3; // Can be this close to a wall without counting as blocked.
    // Both only for the current search. Every column of 16 blocks is one number with a bit per block (and another 16 for the unbreakable ones), big ones would check the same blocks thousands of times otherwise.
    private final Long2IntMap solidColumns = new Long2IntOpenHashMap();
    private final Long2BooleanMap fittingNodes = new Long2BooleanOpenHashMap();
    private final Long2BooleanMap nodesNearGround = new Long2BooleanOpenHashMap();
    private boolean canSmashThrough, prefersWalking;

    public HybridPathNodeMaker(int separation) {
        super(separation);
    }

    public void setCanSmashThrough(boolean canSmashThrough) {
        this.canSmashThrough = canSmashThrough;
    }

    public void setPrefersWalking(boolean prefersWalking) {
        this.prefersWalking = prefersWalking;
    }

    @Override
    public void init(ChunkCache cachedWorld, MobEntity entity) {
        this.solidColumns.clear();
        this.fittingNodes.clear();
        this.nodesNearGround.clear();
        super.init(cachedWorld, entity);
    }

    /** It only has to fly if the ground is further down than it can step. */
    @Override
    protected PathNodeType getNodeType(int x, int y, int z) {
        PathNodeType type = super.getNodeType(x, y, z);
        return this.prefersWalking && type == PathNodeType.OPEN && this.isNearGround(x, y, z) ? PathNodeType.WALKABLE : type;
    }

    private boolean isNearGround(int x, int y, int z) {
        return this.nodesNearGround.computeIfAbsent(BlockPos.asLong(x, y, z), pos -> {
            int depth = MathHelper.floor(this.entity.getStepHeight());
            int radius = this.entity.getWidth() > 2 ? 1 : 0; // Wide ones don't fall into small holes.
            for (int blockX = x - radius; blockX <= x + radius; blockX++)
                for (int blockZ = z - radius; blockZ <= z + radius; blockZ++)
                    for (int i = 0; i < depth; i++) if (this.hasGround(blockX, y - i, blockZ)) return true;
            return false;
        });
    }

    /** Closer together than its own width, else it can't find a way around anything. */
    @Override
    public int modifyHorizontalNodeAddition(int baseValue) {
        return this.entity.getWidth() > 2 ? MathHelper.ceil(this.entity.getWidth() / 2) : baseValue;
    }

    /** Also checks if its whole body fits, at the node and everywhere on the way to it. */
    @Override
    protected boolean isGapClear(int x, int y, int z) {
        if (!super.isGapClear(x, y, z)) return false;
        if (this.expandingNode == null) return true;
        // Already touching something where it starts, only the next spot has to be free then.
        if (!this.fits(this.expandingNode.x, this.expandingNode.y, this.expandingNode.z)) return this.fits(x, y, z);
        int dx = x - this.expandingNode.x, dy = y - this.expandingNode.y, dz = z - this.expandingNode.z;
        int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        for (int t = 1; t <= steps; t++) {
            if (!this.fits(
                    this.expandingNode.x + Math.round((float) dx * t / steps),
                    this.expandingNode.y + Math.round((float) dy * t / steps),
                    this.expandingNode.z + Math.round((float) dz * t / steps)
            )) return false;
        }
        return true;
    }

    /** Only used for the nodes next to a diagonal one, the way to a node already gets checked with its whole body. */
    @Override
    protected boolean isPassable(@Nullable PathNode node) {
        return true;
    }

    private boolean fits(int x, int y, int z) {
        return this.fittingNodes.computeIfAbsent(BlockPos.asLong(x, y, z), pos -> {
            if (this.isBodyClear(x, y, z, false)) return true;
            // On the ground it just steps over anything low.
            return this.getNodeType(x, y, z) == PathNodeType.WALKABLE && this.isBodyClear(x, y + MathHelper.floor(this.entity.getStepHeight()), z, false);
        });
    }

    /** Straight ahead or up along the ground, with nothing unbreakable in the way. */
    private boolean canSmashTo(int x, int y, int z) {
        if (!this.canSmashThrough || this.expandingNode == null || this.expandingNode.type == PathNodeType.OPEN) return false;
        int dx = x - this.expandingNode.x, dy = y - this.expandingNode.y, dz = z - this.expandingNode.z;
        if (dy < 0 || (dx == 0 && dz == 0) || !this.hasGround(x, y, z)) return false;
        int steps = Math.max(Math.abs(dx), Math.max(dy, Math.abs(dz)));
        for (int t = 1; t <= steps; t++) {
            if (!this.isBodyClear(
                    this.expandingNode.x + Math.round((float) dx * t / steps),
                    this.expandingNode.y + Math.round((float) dy * t / steps),
                    this.expandingNode.z + Math.round((float) dz * t / steps),
                    true
            )) return false;
        }
        return true;
    }

    /** The other ones it avoids are things like lava, those don't become safe by smashing them. */
    private static boolean isSolidType(PathNodeType type) {
        return switch (type) {
            case BLOCKED, FENCE, LEAVES, DOOR_WOOD_CLOSED, DOOR_IRON_CLOSED -> true;
            default -> false;
        };
    }

    private boolean hasGround(int x, int y, int z) {
        return (this.getSolidColumn(x, y - 1 >> 4, z) >> (y - 1 & 15) & 1) != 0;
    }

    private boolean isBodyClear(int x, int y, int z, boolean onlyUnbreakable) {
        double radius = Math.max(this.entity.getWidth() / 2 - MARGIN, 0.1);
        int from = MathHelper.floor(0.5 - radius), to = MathHelper.floor(0.5 + radius);
        int top = y + MathHelper.ceil(this.entity.getHeight()) - 1;
        for (int blockX = x + from; blockX <= x + to; blockX++) {
            for (int blockZ = z + from; blockZ <= z + to; blockZ++) {
                for (int section = y >> 4; section <= top >> 4; section++) {
                    int solid = this.getSolidColumn(blockX, section, blockZ);
                    solid = onlyUnbreakable ? solid >>> 16 : solid & 0xFFFF;
                    if (solid == 0) continue;
                    int lowest = Math.max(y - (section << 4), 0), highest = Math.min(top - (section << 4), 15);
                    int body = (1 << highest + 1) - (1 << lowest);
                    if ((solid & body) != 0) return false;
                }
            }
        }
        return true;
    }

    private int getSolidColumn(int x, int section, int z) {
        return this.solidColumns.computeIfAbsent(BlockPos.asLong(x, section, z), key -> {
            BlockPos.Mutable pos = new BlockPos.Mutable();
            int solid = 0;
            for (int i = 0; i < 16; i++) {
                pos.set(x, (section << 4) + i, z);
                BlockState state = this.context.getBlockState(pos);
                if (!state.isAir() && !state.getCollisionShape(this.context.getWorld(), pos).isEmpty()) {
                    solid |= 1 << i;
                    if (state.getHardness(this.context.getWorld(), pos) < 0) solid |= 1 << i + 16;
                }
            }
            return solid;
        });
    }

    @Override
    protected @Nullable PathNode getPassableNode(int x, int y, int z) {
        PathNode pathNode = null;
        PathNodeType pathNodeType = this.getNodeType(x, y, z);
        float f = this.entity.getPathfindingPenalty(pathNodeType);
        if (this.prefersWalking && f >= 0.0F && pathNodeType == PathNodeType.OPEN && !((FlyingEntity) this.entity).isFlying()) f += TAKE_OFF_PENALTY;
        if (f >= 0.0F && this.isGapClear(x, y, z)) {
            pathNode = this.getNode(x, y, z);
            pathNode.type = pathNodeType;
            pathNode.penalty = Math.max(pathNode.penalty, f);
        }
        else if ((f >= 0.0F || isSolidType(pathNodeType)) && this.canSmashTo(x, y, z)) {
            pathNode = this.getNode(x, y, z);
            pathNode.type = PathNodeType.WALKABLE;
            pathNode.penalty = Math.max(pathNode.penalty, SMASH_PENALTY);
        }

        return pathNode;
    }
}
