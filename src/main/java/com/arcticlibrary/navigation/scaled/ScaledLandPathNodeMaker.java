//Human Made, AI Edited (0 created, 2 deleted, 1 modified)
package com.arcticlibrary.navigation.scaled;

import net.minecraft.block.*;
import net.minecraft.entity.ai.pathing.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.fluid.*;
import net.minecraft.registry.tag.*;
import net.minecraft.util.math.*;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.ChunkCache;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ScaledLandPathNodeMaker extends LandPathNodeMaker {
	protected final int SEPARATION;
	private final PathNode[] successors;
	private final List<TargetPathNode> targets = new ArrayList<>();
	public ScaledLandPathNodeMaker(int separation) {
		super();
		this.SEPARATION = separation;
		this.successors = new PathNode[Direction.Type.HORIZONTAL.getFacingCount()];
	}

	@Override
	public void init(ChunkCache cachedWorld, MobEntity entity) {
		super.init(cachedWorld, entity);
		this.targets.clear();
		int maxSeparation = Math.max(this.getSeparation(), 1);
		this.entityBlockXSize = Math.clamp(this.entityBlockXSize, 1, maxSeparation); //Node distance basically, if its too high it causes lag, thus using entity.getWidth doesn't work on large entities.
		this.entityBlockYSize = Math.clamp(this.entityBlockYSize, 1, maxSeparation);
		this.entityBlockZSize = Math.clamp(this.entityBlockZSize, 1, maxSeparation);
	}

	@Override
	public void clear() {
		if (this.entity != null) super.clear();
	}

	@Override
	public TargetPathNode getNode(double x, double y, double z) {
		TargetPathNode target = super.getNode(x, y, z);
		this.targets.add(target);
		return target;
	}

	public int modifyHorizontalNodeAddition(int baseValue) { return baseValue; }
	public int modifyVerticalNodeAddition(int baseValue) { return baseValue; }

	public int getSeparation() {
		return (int) Math.max(this.getEntityWidth() / 2, SEPARATION);
	}
	public int getEntityWidth() {
		return (int) Math.ceil(this.entity.getWidth());
	}
	public int getEntityHeight() {
		return (int) Math.ceil(this.entity.getHeight());
	}
	private boolean shouldUseDefaultNavigation() {
		return this.getEntityWidth() < 1f || this.getSeparation() <= 1;
	}

	@Override
	public int getSuccessors(PathNode[] successors, PathNode node) {
		if (this.shouldUseDefaultNavigation()) return super.getSuccessors(successors, node);
		int i = 0;
		int maxYStep = 0;
		int horizontalNodeAddition = Math.max(modifyHorizontalNodeAddition(this.getEntityWidth() + this.getSeparation()), 1);
		int verticalNodeAddition = Math.max(modifyVerticalNodeAddition(this.getEntityHeight() + this.getSeparation()), 1);
		PathNodeType pathNodeType = this.getNodeType(node.x, node.y + verticalNodeAddition, node.z);
		PathNodeType pathNodeType2 = this.getNodeType(node.x, node.y, node.z);
		if (this.entity.getPathfindingPenalty(pathNodeType) >= 0.0F && pathNodeType2 != PathNodeType.STICKY_HONEY) {
			maxYStep = MathHelper.floor(Math.max(1.0F, this.entity.getStepHeight()));
		}

		double prevFootY = this.getFeetY(new BlockPos(node.x, node.y, node.z));

		for(Direction direction : Direction.Type.HORIZONTAL) {
			PathNode pathNode = this.getPathNode(node.x + (direction.getOffsetX() * horizontalNodeAddition), node.y, node.z + (direction.getOffsetZ() * horizontalNodeAddition), maxYStep, prevFootY, direction, pathNodeType2);
			this.successors[direction.getHorizontal()] = pathNode;
			if (this.isValidAdjacentSuccessor(pathNode, node)) {
				successors[i++] = pathNode;
			}
		}

		for(Direction direction : Direction.Type.HORIZONTAL) {
			Direction direction2 = direction.rotateYClockwise();
			if (this.isValidDiagonalSuccessor(node, this.successors[direction.getHorizontal()], this.successors[direction2.getHorizontal()])) {
				PathNode pathNode2 = this.getPathNode(node.x + (direction.getOffsetX() * horizontalNodeAddition) + (direction2.getOffsetX() * horizontalNodeAddition), node.y, node.z + (direction.getOffsetZ() * horizontalNodeAddition) + (direction2.getOffsetZ() * horizontalNodeAddition), maxYStep, prevFootY, direction, pathNodeType2);
				if (this.isValidDiagonalSuccessor(pathNode2)) {
					successors[i++] = pathNode2;
				}
			}
		}

		for (TargetPathNode target : this.targets) {
			if (i >= successors.length) break;
			PathNode targetNode = this.getNodeNearTarget(target, node, horizontalNodeAddition, maxYStep, prevFootY, pathNodeType2);
			if (targetNode != null && !targetNode.visited) successors[i++] = targetNode;
		}

		return i;
	}

	/** The target is usually in the gap between two nodes, so once it's close enough it gets a node of its own. If it can't fit there it's the closest spot on the way. */
	private @Nullable PathNode getNodeNearTarget(PathNode target, PathNode node, int gap, int maxYStep, double prevFootY, PathNodeType nodeType) {
		int dx = target.x - node.x, dz = target.z - node.z;
		int steps = Math.max(Math.abs(dx), Math.abs(dz));
		if (steps == 0 || steps >= gap) return null;
		Direction direction = Direction.getFacing((double) dx, 0, dz);
		for (int t = steps; t > 0; t--) {
			PathNode pathNode = this.getPathNode(node.x + Math.round((float) dx * t / steps), node.y, node.z + Math.round((float) dz * t / steps), maxYStep, prevFootY, direction, nodeType);
			if (pathNode != null && pathNode.penalty >= 0 && this.isGapClear(node, pathNode)) return pathNode;
		}
		return null;
	}

	private boolean isGapClear(PathNode from, PathNode to) {
		int dx = to.x - from.x, dz = to.z - from.z;
		int steps = Math.max(Math.abs(dx), Math.abs(dz));
		for (int t = 1; t < steps; t++) {
			if (!fits(this.entity, from.x + 0.5 + (double) dx * t / steps, Math.max(from.y, to.y), from.z + 0.5 + (double) dz * t / steps)) return false;
		}
		return true;
	}

	@Override
	protected boolean isValidAdjacentSuccessor(@Nullable PathNode node, PathNode successor) {
		if (this.shouldUseDefaultNavigation()) return super.isValidAdjacentSuccessor(node, successor);
		return node != null && !node.visited && (node.penalty >= 0.0F || successor.penalty < 0.0F);
	}

	@Override
	protected boolean isValidDiagonalSuccessor(PathNode xNode, @Nullable PathNode zNode, @Nullable PathNode xDiagNode) {
		if (this.shouldUseDefaultNavigation()) return super.isValidDiagonalSuccessor(xNode, zNode, xDiagNode);
		if (xDiagNode != null && zNode != null && xDiagNode.y <= xNode.y && zNode.y <= xNode.y) {
			if (zNode.type != PathNodeType.WALKABLE_DOOR && xDiagNode.type != PathNodeType.WALKABLE_DOOR) {
				boolean bl = xDiagNode.type == PathNodeType.FENCE && zNode.type == PathNodeType.FENCE && (double)this.getEntityWidth() < (double)0.5F;
				return (xDiagNode.y < xNode.y || xDiagNode.penalty >= 0.0F || bl) && (zNode.y < xNode.y || zNode.penalty >= 0.0F || bl);
			} else {
				return false;
			}
		} else {
			return false;
		}
	}

	@Override
	protected boolean isValidDiagonalSuccessor(@Nullable PathNode node) {
		if (this.shouldUseDefaultNavigation()) return super.isValidDiagonalSuccessor(node);
		if (node != null && !node.visited) {
			if (node.type == PathNodeType.WALKABLE_DOOR) {
				return false;
			} else {
				return node.penalty >= 0.0F;
			}
		} else {
			return false;
		}
	}

	@Override
	protected double getFeetY(BlockPos pos) {
		if (this.shouldUseDefaultNavigation()) return super.getFeetY(pos);
		BlockView blockView = this.context.getWorld();
		return (this.canSwim() || this.isAmphibious()) && blockView.getFluidState(pos).isIn(FluidTags.WATER) ? (double)pos.getY() + (double)0.5F : getFeetY(blockView, pos);
	}

	@Override
	protected boolean isAmphibious() {
		return this.shouldUseDefaultNavigation() && super.isAmphibious();
	}

	@Override
	public PathNodeType getNodeType(PathContext context, int x, int y, int z, MobEntity mob) {
		if (this.shouldUseDefaultNavigation()) return super.getNodeType(context, x, y, z, mob);
		Set<PathNodeType> set = this.getCollidingNodeTypes(context, x, y, z);
		if (set.contains(PathNodeType.FENCE)) {
			return PathNodeType.FENCE;
		} else if (set.contains(PathNodeType.UNPASSABLE_RAIL)) {
			return PathNodeType.UNPASSABLE_RAIL;
		} else {
			PathNodeType pathNodeType = PathNodeType.BLOCKED;

			for(PathNodeType pathNodeType2 : set) {
				if (mob.getPathfindingPenalty(pathNodeType2) < 0.0F) {
					return pathNodeType2;
				}

				if (mob.getPathfindingPenalty(pathNodeType2) >= mob.getPathfindingPenalty(pathNodeType)) {
					pathNodeType = pathNodeType2;
				}
			}

			if (this.entityBlockXSize <= 1 && pathNodeType != PathNodeType.OPEN && mob.getPathfindingPenalty(pathNodeType) == 0.0F && this.getDefaultNodeType(context, x, y, z) == PathNodeType.OPEN) {
				return PathNodeType.OPEN;
			} else {
				return pathNodeType;
			}
		}
	}

	@Override
	protected @Nullable PathNode getPathNode(int x, int y, int z, int maxYStep, double prevFeetY, Direction direction, PathNodeType nodeType) {
		PathNode pathNode = super.getPathNode(x, y, z, maxYStep, prevFeetY, direction, nodeType);
		if (pathNode == null || pathNode.penalty < 0) return pathNode;
		// Not at the given y, the node can be a step above or below it.
		if (!fits(this.entity, pathNode.x + 0.5, pathNode.y, pathNode.z + 0.5)) {
			pathNode.penalty = -1;
			pathNode.type = PathNodeType.BLOCKED;
		}
		return pathNode;
	}

	/** If the entity can be there. Wide ones hang over the edge of the blocks next to them, so anything they can step on isn't in the way. */
	static boolean fits(MobEntity entity, double x, double y, double z) {
		int margin = Math.round(entity.getWidth() / 4);
		Box box = entity.getBoundingBox().contract(0.001 + margin / 2.0, 0.001, 0.001 + margin / 2.0).offset(x - entity.getX(), y - entity.getY(), z - entity.getZ());
		return isEmpty(entity, box) || isEmpty(entity, box.offset(0, Math.max(1, entity.getStepHeight()), 0));
	}

	private static boolean isEmpty(MobEntity entity, Box box) {
		return !entity.getWorld().getBlockCollisions(entity, box).iterator().hasNext();
	}

	@Override
	public Set<PathNodeType> getCollidingNodeTypes(PathContext context, int x, int y, int z) {
		if (this.shouldUseDefaultNavigation()) return super.getCollidingNodeTypes(context, x, y, z);
		EnumSet<PathNodeType> enumSet = EnumSet.noneOf(PathNodeType.class);

		for(int i = 0; i < this.entityBlockXSize; ++i) {
			for(int j = 0; j < this.entityBlockYSize; ++j) {
				for(int k = 0; k < this.entityBlockZSize; ++k) {
					int l = i + x;
					int m = j + y;
					int n = k + z;
					PathNodeType pathNodeType = this.getDefaultNodeType(context, l, m, n);
					BlockPos blockPos = this.entity.getBlockPos();
					boolean bl = this.canEnterOpenDoors();
					if (pathNodeType == PathNodeType.DOOR_WOOD_CLOSED && this.canOpenDoors() && bl) {
						pathNodeType = PathNodeType.WALKABLE_DOOR;
					}

					if (pathNodeType == PathNodeType.DOOR_OPEN && !bl) {
						pathNodeType = PathNodeType.BLOCKED;
					}

					if (pathNodeType == PathNodeType.RAIL && this.getDefaultNodeType(context, blockPos.getX(), blockPos.getY(), blockPos.getZ()) != PathNodeType.RAIL && this.getDefaultNodeType(context, blockPos.getX(), blockPos.getY() - 1, blockPos.getZ()) != PathNodeType.RAIL) {
						pathNodeType = PathNodeType.UNPASSABLE_RAIL;
					}

					enumSet.add(pathNodeType);
				}
			}
		}

		return enumSet;
	}

	@Override
	public PathNodeType getDefaultNodeType(PathContext context, int x, int y, int z) {
		if (this.shouldUseDefaultNavigation()) return super.getDefaultNodeType(context, x, y, z);
		return getLandNodeType(context, new BlockPos.Mutable(x, y, z));
	}
}