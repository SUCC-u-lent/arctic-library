//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.utils;

import net.minecraft.util.math.MathHelper;
import org.joml.*;

public class RotationUtils {
    /**
     * Use this instead of {@link Quaternionf#getEulerAnglesZYX(Vector3f)}. The one in Minecraft's JOML version (1.10.5) has a wrong sign for x,
     * the further it's turned sideways the more it's off, and past 90 degrees it ends up upside down.
     */
    public static Vector3f getEulerAnglesZYX(Quaternionfc rotation) {
        Quaternionf q = new Quaternionf(rotation).normalize();
        return new Vector3f(
                (float) java.lang.Math.atan2(q.y * q.z + q.w * q.x, 0.5f - q.x * q.x - q.y * q.y),
                (float) java.lang.Math.asin(MathHelper.clamp(-2 * (q.x * q.z - q.w * q.y), -1, 1)),
                (float) java.lang.Math.atan2(q.x * q.y + q.w * q.z, 0.5f - q.y * q.y - q.z * q.z)
        );
    }
}
