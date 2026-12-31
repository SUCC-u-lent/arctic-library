//Human Made, AI Edited (0 created, 1 deleted, 1 modified)
package com.arcticlibrary.navigation.scaled;

import it.unimi.dsi.fastutil.longs.*;
import net.minecraft.block.*;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.*;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ScaledBirdPathNodeMaker extends LandPathNodeMaker {
	private final Long2ObjectMap<PathNodeType> pathNodes = new Long2ObjectOpenHashMap();
	private static final float MAXIMUM_SIDE_LENGTH = 1.0F;
	private static final float BOX_SCALE_OFFSET = 1.1F;
	private static final int RANDOM_BLOCK_COUNT = 10;

	int SEPARATION;
	protected PathNode expandingNode;
	private final List<TargetPathNode> targets = new ArrayList<>();
	public ScaledBirdPathNodeMaker(int separation) {
		super();
		this.SEPARATION = separation;
	}
	public void setSeparation(int separation) {
		this.SEPARATION = separation;
	}

	public void init(ChunkCache cachedWorld, MobEntity entity) {
		super.init(cachedWorld, entity);
		this.pathNodes.clear();
		this.targets.clear();
		int blockSize = Math.max(1 + SEPARATION, 1);
		this.entityBlockXSize = Math.clamp(this.entityBlockXSize, 1, blockSize); //Node distance basically, if its too high it causes lag, thus using entity.getWidth doesn't work on large entities.
		this.entityBlockYSize = Math.clamp(this.entityBlockYSize, 1, blockSize);
		this.entityBlockZSize = Math.clamp(this.entityBlockZSize, 1, blockSize);
		entity.onStartPathfinding();
	}

	public void clear() {
		this.entity.onFinishPathfinding();
		this.pathNodes.clear();
		this.expandingNode = null;
		super.clear();
	}

	public PathNode getStart() {
		int i;
		if (this.canSwim() && this.entity.isTouchingWater()) {
			i = this.entity.getBlockY();
			BlockPos.Mutable mutable = new BlockPos.Mutable(this.entity.getX(), (double)i, this.entity.getZ());

			for(BlockState blockState = this.context.getBlockState(mutable); blockState.isOf(Blocks.WATER); blockState = this.context.getBlockState(mutable)) {
				++i;
				mutable.set(this.entity.getX(), (double)i, this.entity.getZ());
			}
		} else {
			i = MathHelper.floor(this.entity.getY() + (double)0.5F);
		}

		BlockPos blockPos = BlockPos.ofFloored(this.entity.getX(), (double)i, this.entity.getZ());
		if (!this.canPathThrough(blockPos)) {
			for(BlockPos blockPos2 : this.getPotentialEscapePositions(this.entity)) {
				if (this.canPathThrough(blockPos2)) {
					return super.getStart(blockPos2);
				}
			}
		}

		return super.getStart(blockPos);
	}

	protected boolean canPathThrough(BlockPos pos) {
		PathNodeType pathNodeType = this.getNodeType(pos.getX(), pos.getY(), pos.getZ());
		return this.entity.getPathfindingPenalty(pathNodeType) >= 0.0F;
	}

	public TargetPathNode getNode(double x, double y, double z) {
		TargetPathNode target = this.createNode(x, y, z);
		this.targets.add(target);
		return target;
	}

	public int modifyHorizontalNodeAddition(int baseValue) { return baseValue; }
	public int modifyVerticalNodeAddition(int baseValue) { return baseValue; }

	public int getSuccessors(PathNode[] successors, PathNode node) {
		this.expandingNode = node;
		int i = 0;
		int horizontalNodeAddition = Math.max(modifyHorizontalNodeAddition(Math.round( this.entity.getWidth() + SEPARATION )), 1);
		int verticalNodeAddition = Math.max(modifyVerticalNodeAddition( SEPARATION ), 1);

		PathNode pathNode = this.getPassableNode(node.x, node.y, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode)) {
			successors[i++] = pathNode;
		}

		PathNode pathNode2 = this.getPassableNode(node.x - horizontalNodeAddition, node.y, node.z);
		if (this.unvisited(pathNode2)) {
			successors[i++] = pathNode2;
		}

		PathNode pathNode3 = this.getPassableNode(node.x + horizontalNodeAddition, node.y, node.z);
		if (this.unvisited(pathNode3)) {
			successors[i++] = pathNode3;
		}

		PathNode pathNode4 = this.getPassableNode(node.x, node.y, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode4)) {
			successors[i++] = pathNode4;
		}

		PathNode pathNode5 = this.getPassableNode(node.x, node.y + verticalNodeAddition, node.z);
		if (this.unvisited(pathNode5)) {
			successors[i++] = pathNode5;
		}

		PathNode pathNode6 = this.getPassableNode(node.x, node.y - verticalNodeAddition, node.z);
		if (this.unvisited(pathNode6)) {
			successors[i++] = pathNode6;
		}

		PathNode pathNode7 = this.getPassableNode(node.x, node.y + verticalNodeAddition, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode7) && this.isPassable(pathNode) && this.isPassable(pathNode5)) {
			successors[i++] = pathNode7;
		}

		PathNode pathNode8 = this.getPassableNode(node.x - horizontalNodeAddition, node.y + verticalNodeAddition, node.z);
		if (this.unvisited(pathNode8) && this.isPassable(pathNode2) && this.isPassable(pathNode5)) {
			successors[i++] = pathNode8;
		}

		PathNode pathNode9 = this.getPassableNode(node.x + horizontalNodeAddition, node.y + verticalNodeAddition, node.z);
		if (this.unvisited(pathNode9) && this.isPassable(pathNode3) && this.isPassable(pathNode5)) {
			successors[i++] = pathNode9;
		}

		PathNode pathNode10 = this.getPassableNode(node.x, node.y + verticalNodeAddition, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode10) && this.isPassable(pathNode4) && this.isPassable(pathNode5)) {
			successors[i++] = pathNode10;
		}

		PathNode pathNode11 = this.getPassableNode(node.x, node.y - verticalNodeAddition, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode11) && this.isPassable(pathNode) && this.isPassable(pathNode6)) {
			successors[i++] = pathNode11;
		}

		PathNode pathNode12 = this.getPassableNode(node.x - horizontalNodeAddition, node.y - verticalNodeAddition, node.z);
		if (this.unvisited(pathNode12) && this.isPassable(pathNode2) && this.isPassable(pathNode6)) {
			successors[i++] = pathNode12;
		}

		PathNode pathNode13 = this.getPassableNode(node.x + horizontalNodeAddition, node.y - verticalNodeAddition, node.z);
		if (this.unvisited(pathNode13) && this.isPassable(pathNode3) && this.isPassable(pathNode6)) {
			successors[i++] = pathNode13;
		}

		PathNode pathNode14 = this.getPassableNode(node.x, node.y - verticalNodeAddition, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode14) && this.isPassable(pathNode4) && this.isPassable(pathNode6)) {
			successors[i++] = pathNode14;
		}

		PathNode pathNode15 = this.getPassableNode(node.x + horizontalNodeAddition, node.y, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode15) && this.isPassable(pathNode4) && this.isPassable(pathNode3)) {
			successors[i++] = pathNode15;
		}

		PathNode pathNode16 = this.getPassableNode(node.x + horizontalNodeAddition, node.y, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode16) && this.isPassable(pathNode) && this.isPassable(pathNode3)) {
			successors[i++] = pathNode16;
		}

		PathNode pathNode17 = this.getPassableNode(node.x - horizontalNodeAddition, node.y, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode17) && this.isPassable(pathNode4) && this.isPassable(pathNode2)) {
			successors[i++] = pathNode17;
		}

		PathNode pathNode18 = this.getPassableNode(node.x - horizontalNodeAddition, node.y, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode18) && this.isPassable(pathNode) && this.isPassable(pathNode2)) {
			successors[i++] = pathNode18;
		}

		PathNode pathNode19 = this.getPassableNode(node.x + horizontalNodeAddition, node.y + verticalNodeAddition, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode19) && this.isPassable(pathNode15) && this.isPassable(pathNode4) && this.isPassable(pathNode3) && this.isPassable(pathNode5) && this.isPassable(pathNode10) && this.isPassable(pathNode9)) {
			successors[i++] = pathNode19;
		}

		PathNode pathNode20 = this.getPassableNode(node.x + horizontalNodeAddition, node.y + verticalNodeAddition, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode20) && this.isPassable(pathNode16) && this.isPassable(pathNode) && this.isPassable(pathNode3) && this.isPassable(pathNode5) && this.isPassable(pathNode7) && this.isPassable(pathNode9)) {
			successors[i++] = pathNode20;
		}

		PathNode pathNode21 = this.getPassableNode(node.x - horizontalNodeAddition, node.y + verticalNodeAddition, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode21) && this.isPassable(pathNode17) && this.isPassable(pathNode4) && this.isPassable(pathNode2) && this.isPassable(pathNode5) && this.isPassable(pathNode10) && this.isPassable(pathNode8)) {
			successors[i++] = pathNode21;
		}

		PathNode pathNode22 = this.getPassableNode(node.x - horizontalNodeAddition, node.y + verticalNodeAddition, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode22) && this.isPassable(pathNode18) && this.isPassable(pathNode) && this.isPassable(pathNode2) && this.isPassable(pathNode5) && this.isPassable(pathNode7) && this.isPassable(pathNode8)) {
			successors[i++] = pathNode22;
		}

		PathNode pathNode23 = this.getPassableNode(node.x + horizontalNodeAddition, node.y - verticalNodeAddition, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode23) && this.isPassable(pathNode15) && this.isPassable(pathNode4) && this.isPassable(pathNode3) && this.isPassable(pathNode6) && this.isPassable(pathNode14) && this.isPassable(pathNode13)) {
			successors[i++] = pathNode23;
		}

		PathNode pathNode24 = this.getPassableNode(node.x + horizontalNodeAddition, node.y - verticalNodeAddition, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode24) && this.isPassable(pathNode16) && this.isPassable(pathNode) && this.isPassable(pathNode3) && this.isPassable(pathNode6) && this.isPassable(pathNode11) && this.isPassable(pathNode13)) {
			successors[i++] = pathNode24;
		}

		PathNode pathNode25 = this.getPassableNode(node.x - horizontalNodeAddition, node.y - verticalNodeAddition, node.z - horizontalNodeAddition);
		if (this.unvisited(pathNode25) && this.isPassable(pathNode17) && this.isPassable(pathNode4) && this.isPassable(pathNode2) && this.isPassable(pathNode6) && this.isPassable(pathNode14) && this.isPassable(pathNode12)) {
			successors[i++] = pathNode25;
		}

		PathNode pathNode26 = this.getPassableNode(node.x - horizontalNodeAddition, node.y - verticalNodeAddition, node.z + horizontalNodeAddition);
		if (this.unvisited(pathNode26) && this.isPassable(pathNode18) && this.isPassable(pathNode) && this.isPassable(pathNode2) && this.isPassable(pathNode6) && this.isPassable(pathNode11) && this.isPassable(pathNode12)) {
			successors[i++] = pathNode26;
		}

		for (TargetPathNode target : this.targets) {
			if (i >= successors.length) break;
			PathNode targetNode = this.getNodeNearTarget(target, node, horizontalNodeAddition, verticalNodeAddition);
			if (this.unvisited(targetNode)) successors[i++] = targetNode;
		}

		return i;
	}

	/** The target is usually in the gap between two nodes, so once it's close enough it gets a node of its own. If it can't fit there it's the closest spot on the way. */
	private @Nullable PathNode getNodeNearTarget(PathNode target, PathNode node, int horizontalGap, int verticalGap) {
		int dx = target.x - node.x, dy = target.y - node.y, dz = target.z - node.z;
		int steps = Math.max(Math.abs(dx), Math.abs(dz));
		if (steps == 0 || steps >= horizontalGap || Math.abs(dy) > verticalGap) return null;
		for (int t = steps; t > 0; t--) {
			PathNode pathNode = this.getPassableNode(
					node.x + Math.round((float) dx * t / steps),
					node.y + Math.round((float) dy * t / steps),
					node.z + Math.round((float) dz * t / steps)
			);
			if (pathNode != null) return pathNode;
		}
		return null;
	}

	protected boolean isPassable(@Nullable PathNode node) {
		return node != null && node.penalty >= 0.0F;
	}

	private boolean unvisited(@Nullable PathNode node) {
		return node != null && !node.visited;
	}

	/** Nodes are spaced out by the entity's width, so the gap between them needs checking for walls. */
	protected boolean isGapClear(int x, int y, int z) {
		if (this.expandingNode == null) return true;
		int dx = x - this.expandingNode.x, dy = y - this.expandingNode.y, dz = z - this.expandingNode.z;
		int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
		for (int t = 1; t < steps; t++) {
			PathNodeType type = this.getNodeType(
					this.expandingNode.x + Math.round((float) dx * t / steps),
					this.expandingNode.y + Math.round((float) dy * t / steps),
					this.expandingNode.z + Math.round((float) dz * t / steps)
			);
			if (this.entity.getPathfindingPenalty(type) < 0.0F) return false;
		}
		return true;
	}

	@Nullable
	protected PathNode getPassableNode(int x, int y, int z) {
		PathNode pathNode = null;
		PathNodeType pathNodeType = this.getNodeType(x, y, z);
		float f = this.entity.getPathfindingPenalty(pathNodeType);
		if (f >= 0.0F && this.isGapClear(x, y, z)) {
			pathNode = this.getNode(x, y, z);
			pathNode.type = pathNodeType;
			pathNode.penalty = Math.max(pathNode.penalty, f);
			if (pathNodeType == PathNodeType.WALKABLE) {
				++pathNode.penalty;
			}
		}

		return pathNode;
	}

	protected PathNodeType getNodeType(int x, int y, int z) {
		return (PathNodeType)this.pathNodes.computeIfAbsent(BlockPos.asLong(x, y, z), (pos) -> this.getNodeType(this.context, x, y, z, this.entity));
	}

	public PathNodeType getDefaultNodeType(PathContext context, int x, int y, int z) {
		PathNodeType pathNodeType = context.getNodeType(x, y, z);
		if (pathNodeType == PathNodeType.OPEN && y >= context.getWorld().getBottomY() + Math.max(this.SEPARATION, 1)) {
			BlockPos blockPos = new BlockPos(x, y - Math.max(this.SEPARATION, 1), z);
			PathNodeType pathNodeType2 = context.getNodeType(blockPos.getX(), blockPos.getY(), blockPos.getZ());
			if (pathNodeType2 != PathNodeType.DAMAGE_FIRE && pathNodeType2 != PathNodeType.LAVA) {
				if (pathNodeType2 == PathNodeType.DAMAGE_OTHER) {
					pathNodeType = PathNodeType.DAMAGE_OTHER;
				} else if (pathNodeType2 == PathNodeType.COCOA) {
					pathNodeType = PathNodeType.COCOA;
				} else if (pathNodeType2 == PathNodeType.FENCE) {
					if (!blockPos.equals(context.getEntityPos())) {
						pathNodeType = PathNodeType.FENCE;
					}
				} else {
					pathNodeType = pathNodeType2 != PathNodeType.WALKABLE && pathNodeType2 != PathNodeType.OPEN && pathNodeType2 != PathNodeType.WATER ? PathNodeType.WALKABLE : PathNodeType.OPEN;
				}
			} else {
				pathNodeType = PathNodeType.DAMAGE_FIRE;
			}
		}

		if (pathNodeType == PathNodeType.WALKABLE || pathNodeType == PathNodeType.OPEN) {
			pathNodeType = getNodeTypeFromNeighbors(context, x, y, z, pathNodeType);
		}

		return pathNodeType;
	}

	private Iterable<BlockPos> getPotentialEscapePositions(MobEntity entity) {
		Box box = entity.getBoundingBox();
		boolean bl = box.getAverageSideLength() < (double)MAXIMUM_SIDE_LENGTH;
		if (!bl) {
			return List.of(BlockPos.ofFloored(box.minX, (double)entity.getBlockY(), box.minZ), BlockPos.ofFloored(box.minX, (double)entity.getBlockY(), box.maxZ), BlockPos.ofFloored(box.maxX, (double)entity.getBlockY(), box.minZ), BlockPos.ofFloored(box.maxX, (double)entity.getBlockY(), box.maxZ));
		} else {
			double d = Math.max((double)0.0F, (double)BOX_SCALE_OFFSET - box.getLengthZ());
			double e = Math.max((double)0.0F, (double)BOX_SCALE_OFFSET - box.getLengthX());
			double f = Math.max((double)0.0F, (double)BOX_SCALE_OFFSET - box.getLengthY());
			Box box2 = box.expand(e, f, d);
			return BlockPos.iterateRandomly(entity.getRandom(), RANDOM_BLOCK_COUNT, MathHelper.floor(box2.minX), MathHelper.floor(box2.minY), MathHelper.floor(box2.minZ), MathHelper.floor(box2.maxX), MathHelper.floor(box2.maxY), MathHelper.floor(box2.maxZ));
		}
	}
}