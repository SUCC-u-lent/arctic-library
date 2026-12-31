//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.utils;

import net.minecraft.util.math.*;

public class Vec3dUtils {
    public static Vec3d parseTo(Position position) {
        return new Vec3d(
                position.getX(),
                position.getY(),
                position.getZ()
        );
    }

    /** Equalizes the height between a and b setting the y level of A to B */
    public static Vec3d equalizeHeight(Vec3d a, Vec3d b) {
        return new Vec3d(
                a.x,
                b.y,
                a.z
        );
    }

    /**
     * Zeros out the Vec3d supplied.
     * @return Parameter {@code a} with its {@code y} set to {@code 0}.
     */
    public static Vec3d zeroVec3d(Vec3d a)
    {
        return new Vec3d(a.x, 0, a.z);
    }

    /**
     * Gets the distance between a and b disregarding y level.
     * <br/><br/>In other words if a is at <code>x=80 y=200 z=80</code>
     * and b is at <code>x=81 y=-10 z=80</code>
     * the result of this method would be <code>1.0</code> instead of <code>211.0</code>
     * @implNote This method calls {@link Vec3dUtils#equalizedDifference(Vec3d, Vec3d)}. It is the same as running: <pre><code>
     *         Vec3d returnedValue = Vec3dUtils.equalizedDifference(a,b).length();
     * </code></pre>
     */
    public static double equalizedDistance(Vec3d a, Vec3d b) {
        return equalizedDifference(a,b).length();
    }

    /**
     * Gets the direction from a to b disregarding y level.
     * <br/><br/>In other words if a is at <code>x=80 y=200 z=80</code>
     * and b is at <code>x=81 y=-10 z=80</code>
     * the result of this method would be the same as if a and b were both at <code>y=200</code>
     * @implNote This method calls {@link Vec3dUtils#equalizedDifference(Vec3d, Vec3d)}. It is the same as running: <pre><code>
     *         Vec3d returnedValue = Vec3dUtils.equalizedDifference(a,b).normalize();
     * </code></pre>
     */
    public static Vec3d equalizedDirection(Vec3d a, Vec3d b) {
        return equalizedDifference(a,b).normalize();
    }

    /**
     * Gets the difference between a and b disregarding y level.
     * <br/><br/>In other words if a is at <code>x=80 y=200 z=80</code>
     * and b is at <code>x=81 y=-10 z=80</code>
     * the result of this method would be the same as if a and b were both at <code>y=200</code>
     */
    public static Vec3d equalizedDifference(Vec3d a, Vec3d b) {
        Vec3d sampleA = zeroVec3d(a);
        Vec3d sampleB = zeroVec3d(b);
        return sampleB.subtract(sampleA);
    }

    public static Vec3d difference(Vec3d a, Vec3d b) {
        return b.subtract(a);
    }
    public static Vec3d direction(Vec3d a, Vec3d b) {
        return difference(a, b).normalize();
    }
    public static double distance(Vec3d a, Vec3d b) {
        return difference(a, b).length();
    }

    public static double distanceSquared(Vec3d a, Vec3d b) {
        return difference(a,b).lengthSquared();
    }
}
