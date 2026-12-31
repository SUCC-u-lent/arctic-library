//Human Made, AI Edited (0 created, 1 deleted, 3 modified)
package com.arcticlibrary.model;

import com.arcticlibrary.wall_walking.WallTilt;
import com.arcticlibrary.utils.RotationUtils;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.*;
import net.minecraft.util.math.*;
import org.joml.*;
import org.joml.Math;
import software.bernie.geckolib.cache.object.*;

import java.util.*;

public record GlobalGeoBone(
        Matrix4f globalMatrix,
        RotatedBox largestBounds,
        RotatedBox[] cubeBounds,
        Matrix4f globalPivot, // Global position of the pivot.
        Quaternionf globalRotation
)
{
    public double getSizeY() {
        return Arrays.stream(cubeBounds)
                .mapToDouble(e->e.unrotatedBox.getLengthY())
                .max()
                .orElse(0);
    }
    public record RotatedBox(Box unrotatedBox, float pitch, float yaw, float roll, Quaternionf rotation) {
        public enum Side {
            TOP,
            BOTTOM,
            LEFT,
            RIGHT,
            FORWARD,
            BACKWARD
        }
        public Matrix4f getMatrixOf() {
            Vec3d c = unrotatedBox.getCenter();
            return new Matrix4f()
                    .translate((float) c.x, (float) c.y, (float) c.z)
                    .rotate(rotation);
        }
        public Matrix4f getMatrixOfSide(Side side) {
            Matrix4f matrix4f = getMatrixOf();
            switch (side) {
                case TOP -> matrix4f.translate(0, (float) (unrotatedBox.getLengthY() / 2), 0);
                case BOTTOM -> matrix4f.translate(0, (float) (-unrotatedBox.getLengthY() / 2), 0);
                case LEFT -> matrix4f.translate( (float) (unrotatedBox.getLengthX() / 2), 0, 0);
                case RIGHT -> matrix4f.translate( (float) (-unrotatedBox.getLengthX() / 2), 0, 0);
                case FORWARD -> matrix4f.translate(0, 0, (float) (unrotatedBox.getLengthZ() / 2));
                case BACKWARD -> matrix4f.translate(0, 0, (float) (-unrotatedBox.getLengthZ() / 2));
            }

            return matrix4f;
        }
    }

    /** parentPath must be ordered root -> direct parent (not including the bone itself). */
    public static GlobalGeoBone of(float yaw, GeoBone bone, List<GeoBone> parentPath, Entity entity) {
        return of(yaw, bone, parentPath, entity, 1);
    }
    public static GlobalGeoBone of(float yaw, GeoBone bone, List<GeoBone> parentPath, Entity entity, float tickDelta) {
        float entityScale = entity instanceof LivingEntity le ? le.getScale() : 1f;

        // Same as GeoEntityRenderer: scale, then rotate by 180 - yaw
        WallTilt tilt = WallTilt.of(entity);
        Matrix4f matrix = (tilt == null ? new Matrix4f() : tilt.getTransform(tickDelta))
                .scale(entityScale)
                .rotateY((float) Math.toRadians(180.0 - yaw));

        for (GeoBone parent : parentPath) applyBone(matrix, parent);
        applyBone(matrix, bone);
        Vector3f globalPivotPos = matrix.transformPosition(new Vector3f(
                bone.getPivotX() / 16f,
                bone.getPivotY() / 16f,
                bone.getPivotZ() / 16f
        ));
        Quaternionf globalRotation = matrix.getNormalizedRotation(new Quaternionf());

// Pivot as a matrix: position + bone rotation
        Matrix4f globalPivot = new Matrix4f()
                .translation(globalPivotPos)
                .rotate(globalRotation);

        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        List<RotatedBox> cubeBoxes = new ArrayList<>();

        Vector3f tmp = new Vector3f();

        for (GeoCube cube : bone.getCubes()) {
            var pivot = cube.pivot().multiply(1.0 / 16.0);
            var rotation = cube.rotation();

            Matrix4f cubeMatrix = new Matrix4f()
                    .translate((float) pivot.x, (float) pivot.y, (float) pivot.z)
                    .rotateZ((float) rotation.z)
                    .rotateY((float) rotation.y)
                    .rotateX((float) rotation.x)
                    .translate((float) -pivot.x, (float) -pivot.y, (float) -pivot.z);

            Matrix4f t = new Matrix4f(matrix).mul(cubeMatrix);

            Vector3f localMin = new Vector3f(Float.POSITIVE_INFINITY);
            Vector3f localMax = new Vector3f(Float.NEGATIVE_INFINITY);

            for (GeoQuad quad : cube.quads()) {
                if (quad == null) continue;
                for (GeoVertex vertex : quad.vertices()) {
                    Vector3f p = vertex.position();
                    localMin.min(p);
                    localMax.max(p);

                    t.transformPosition(p, tmp);
                    min.min(tmp);
                    max.max(tmp);
                }
            }

            Vector3f center = t.transformPosition(
                    new Vector3f(localMin).add(localMax).mul(0.5f), new Vector3f());
            Vector3f half = new Vector3f(localMax).sub(localMin).mul(0.5f)
                    .mul(t.getScale(new Vector3f()));

            Vector3f euler = RotationUtils.getEulerAnglesZYX(t.getNormalizedRotation(new Quaternionf()));

            Quaternionf cubeRot = t.getNormalizedRotation(new Quaternionf());
            cubeBoxes.add(new RotatedBox(
                    new Box(center.x - half.x, center.y - half.y, center.z - half.z,
                            center.x + half.x, center.y + half.y, center.z + half.z),
                    euler.x, euler.y, euler.z, cubeRot
            ));
        }

        float largestPitch = 0, largestYaw = 0, largetRoll = 0;
        if (cubeBoxes.size() == 1) {
            largestPitch = cubeBoxes.stream().findFirst().orElseThrow().pitch;
            largestYaw = cubeBoxes.stream().findFirst().orElseThrow().yaw;
            largetRoll = cubeBoxes.stream().findFirst().orElseThrow().roll;
        } else if (cubeBoxes.size() > 1) {
            RotatedBox baseBox = null;
            for (RotatedBox box : cubeBoxes) {
                if (baseBox == null) {
                    baseBox = box;
                    continue;
                } else {
                    float bbPitch = baseBox.pitch;
                    float bbYaw = baseBox.yaw;
                    float bbRoll = baseBox.roll;
                    float bPitch = box.pitch;
                    float bYaw = box.yaw;
                    float bRoll = box.roll;
                    if (bbPitch != bPitch || bbYaw != bYaw || bbRoll != bRoll) {
                        baseBox = null;
                        break;
                    }
                }
            }
            if (baseBox != null){
                largestPitch = baseBox.pitch;
                largestYaw = baseBox.yaw;
                largetRoll = baseBox.roll;
            }
        }
        RotatedBox largest = cubeBoxes.isEmpty()
                ? new RotatedBox(new Box(globalPivotPos.x, globalPivotPos.y, globalPivotPos.z,
                globalPivotPos.x, globalPivotPos.y, globalPivotPos.z), largestPitch, largestYaw, largetRoll,new Quaternionf().rotationZYX(largetRoll, largestYaw, largestPitch))
                : new RotatedBox(new Box(min.x, min.y, min.z, max.x, max.y, max.z), largestPitch, largestYaw, largetRoll,new Quaternionf().rotationZYX(largetRoll, largestYaw, largestPitch));
        return new GlobalGeoBone(matrix, largest, cubeBoxes.toArray(new RotatedBox[0]), globalPivot, globalRotation);
    }

    // Same order Geckolib uses when rendering a bone.
    static void applyBone(Matrix4f m, GeoBone b) {
        m.translate(-b.getPosX() / 16f, b.getPosY() / 16f, b.getPosZ() / 16f)
                .translate(b.getPivotX() / 16f, b.getPivotY() / 16f, b.getPivotZ() / 16f)
                .rotateZ(b.getRotZ())
                .rotateY(b.getRotY())
                .rotateX(b.getRotX())
                .scale(b.getScaleX(), b.getScaleY(), b.getScaleZ())
                .translate(-b.getPivotX() / 16f, -b.getPivotY() / 16f, -b.getPivotZ() / 16f);
    }
}
