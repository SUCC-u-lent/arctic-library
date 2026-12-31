//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.model;

import software.bernie.geckolib.cache.object.*;
import software.bernie.geckolib.loading.json.raw.ModelProperties;

import java.util.List;

public class GeoModelCloning {
    public static BakedGeoModel cloneBakedModel(BakedGeoModel bakedModel) {
        ModelProperties modelProperties = new ModelProperties(
                bakedModel.properties().animationArmsDown(),
                bakedModel.properties().animationArmsOutFront(),
                bakedModel.properties().animationDontShowArmor(),
                bakedModel.properties().animationInvertedCrouch(),
                bakedModel.properties().animationNoHeadBob(),
                bakedModel.properties().animationSingleArmAnimation(),
                bakedModel.properties().animationSingleLegAnimation(),
                bakedModel.properties().animationStationaryLegs(),
                bakedModel.properties().animationStatueOfLibertyArms(),
                bakedModel.properties().animationUpsideDown(),
                bakedModel.properties().identifier(),
                bakedModel.properties().preserveModelPose(),
                bakedModel.properties().textureHeight(),
                bakedModel.properties().textureWidth(),
                bakedModel.properties().visibleBoundsHeight(),
                bakedModel.properties().visibleBoundsOffset(),
                bakedModel.properties().visibleBoundsWidth()
        );
        List<GeoBone> topLevelBones = bakedModel.topLevelBones()
                .stream()
                .map(GeoModelCloning::deepCloneBone)
                .toList();
        return new BakedGeoModel(topLevelBones,modelProperties);
    }
    public static GeoBone deepCloneBone(GeoBone bone) {
        return deepCloneBone(bone, bone.getParent());
    }

    public static GeoBone deepCloneBone(GeoBone bone, GeoBone parent) {
        GeoBone copy = new GeoBone(
                parent,
                bone.getName(),
                bone.getMirror(),
                bone.getInflate(),
                bone.shouldNeverRender(),
                bone.getReset()
        );

        copy.setHidden(bone.isHidden());
        copy.setChildrenHidden(bone.isHidingChildren());
        copy.setScaleX(bone.getScaleX());
        copy.setScaleY(bone.getScaleY());
        copy.setScaleZ(bone.getScaleZ());
        copy.setPosX(bone.getPosX());
        copy.setPosY(bone.getPosY());
        copy.setPosZ(bone.getPosZ());
        copy.setPivotX(bone.getPivotX());
        copy.setPivotY(bone.getPivotY());
        copy.setPivotZ(bone.getPivotZ());
        copy.setRotX(bone.getRotX());
        copy.setRotY(bone.getRotY());
        copy.setRotZ(bone.getRotZ());

        if (bone.hasPositionChanged()) copy.markPositionAsChanged();
        if (bone.hasRotationChanged()) copy.markRotationAsChanged();
        if (bone.hasScaleChanged()) copy.markScaleAsChanged();
        copy.setTrackingMatrices(bone.isTrackingMatrices());
        copy.setModelSpaceMatrix(bone.getModelSpaceMatrix());
        copy.setLocalSpaceMatrix(bone.getLocalSpaceMatrix());
        copy.setWorldSpaceMatrix(bone.getWorldSpaceMatrix());
        copy.setWorldSpaceNormal(bone.getWorldSpaceNormal());

        if (bone.getInitialSnapshot() != null)
            copy.saveInitialSnapshot();

        copy.getCubes().addAll(bone.getCubes());

        for (GeoBone child : bone.getChildBones())
            copy.getChildBones().add(deepCloneBone(child, copy));

        return copy;
    }
}
