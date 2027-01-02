//Human Made, AI Edited (6 created, 0 deleted, 3 modified)
package com.arcticlibrary.model;

import com.arcticlibrary.entity.SixAxisEntity;
import net.minecraft.entity.*;
import net.minecraft.util.math.*;
import org.joml.*;
import org.joml.Math;
import software.bernie.geckolib.cache.object.*;

import java.util.*;

public class GeoModelUtils {
    public static GlobalGeoBone getBoneBounds(float yaw, GeoBone bone, List<GeoBone> parentPath, Entity entity) {
        return GlobalGeoBone.of(yaw, bone, parentPath, entity);
    }
    /**
     * Where a bone's pivot currently is in model space (blocks, before entity scale / yaw), following its
     * whole parent chain with the bone's current animated pos/rot/scale.
     * Translating a pose stack that is in model space (what a GeoRenderLayer gets) by this lands on the visible bone.
     */
    public static Vector3f getModelSpacePivot(BakedGeoModel model, GeoBone bone) {
        Matrix4f chain = new Matrix4f();
        for (GeoBone parent : getParentPath(model, bone)) GlobalGeoBone.applyBone(chain, parent);
        GlobalGeoBone.applyBone(chain, bone);
        return chain.transformPosition(new Vector3f(
                bone.getPivotX() / 16f,
                bone.getPivotY() / 16f,
                bone.getPivotZ() / 16f
        ));
    }
    /**
     * A bone's current rotation in model space (before entity yaw), including every parent's animated rotation.
     * So a head bone that is pitched, or an arm bone swinging, comes back as that tilt.
     */
    public static Quaternionf getModelSpaceRotation(BakedGeoModel model, GeoBone bone) {
        Matrix4f chain = new Matrix4f();
        for (GeoBone parent : getParentPath(model, bone)) GlobalGeoBone.applyBone(chain, parent);
        GlobalGeoBone.applyBone(chain, bone);
        return chain.getNormalizedRotation(new Quaternionf());
    }
    public static List<GeoBone> flattenModelBones(BakedGeoModel model) {
        List<GeoBone> bones = new ArrayList<>( model.topLevelBones() );
        model.topLevelBones().forEach(b->__recurseFlatten(bones,b));
        return bones;
    }
    public static List<GeoBone> flattenChildBones(GeoBone root) {
        List<GeoBone> bones = new ArrayList<>( root.getChildBones() );
        root.getChildBones().forEach(b->__recurseFlatten(bones,b));
        return bones;
    }
    /** Also true if one of its parents hides it. */
    public static boolean isHidden(GeoBone bone) {
        for (GeoBone parent = bone.getParent(); parent != null; parent = parent.getParent())
            if (parent.isHidingChildren()) return true;
        return bone.isHidden();
    }
    public static List<GeoBone> getParentPath(BakedGeoModel model, GeoBone target) {
        List<GeoBone> path = new ArrayList<>();

        for (GeoBone topLevel : model.topLevelBones()) {
            if (findParentPath(topLevel, target, path)) {
                return List.copyOf(path);
            }
        }

        throw new IllegalArgumentException(
                "Bone '" + target.getName() + "' was not found in the model"
        );
    }

    private static boolean findParentPath(
            GeoBone current,
            GeoBone target,
            List<GeoBone> path
    ) {
        path.add(current);

        if (current.equals(target)) {
            path.removeLast();
            return true;
        }

        for (GeoBone child : current.getChildBones()) {
            if (findParentPath(child, target, path)) {
                return true;
            }
        }

        path.removeLast();
        return false;
    }
    public static boolean isPartOfHead(BakedGeoModel model, GeoBone bone) {
        if (model == null) return false;
        Optional<GeoBone> headBone = model.getBone("head");
        if (headBone.isEmpty()) return false;
        if (headBone.get().equals(bone)) return true;
        List<GeoBone> children = GeoModelUtils.flattenChildBones(headBone.get());
        return children.stream().anyMatch(e->e.equals(bone));
    }
    private static void __recurseFlatten(List<GeoBone> list,GeoBone root) {
        list.addAll(root.getChildBones());
        root.getChildBones().forEach(b->__recurseFlatten(list,b));
    }

    public static Matrix4f getBoneWorldMatrix(GeoBone bone, Entity entity) {
        EulerAngle eulerAngle = new EulerAngle(
                Math.toRadians(entity.getPitch()),
                Math.toRadians(entity.getYaw()),
                0f
        );
        if (entity instanceof SixAxisEntity sae) eulerAngle = sae.getAngle();

        Matrix4f matrix4f = new Matrix4f();
        matrix4f.setTranslation(entity.getPos().toVector3f());
        matrix4f.setRotationXYZ(Math.toRadians(eulerAngle.getPitch()), Math.toRadians(eulerAngle.getYaw()), Math.toRadians(eulerAngle.getRoll()));
        return new Matrix4f(matrix4f).mul(bone.getModelSpaceMatrix());
    }
}
