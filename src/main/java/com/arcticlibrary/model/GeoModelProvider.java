//Human Made, AI Edited (8 created, 2 deleted, 5 modified)
package com.arcticlibrary.model;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.entity.*;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Box;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.*;

import java.util.List;
import java.util.Optional;

public interface GeoModelProvider extends GeoEntity {
    default BakedGeoModel getModel() {
        try{
            var entity = (Entity & GeoModelProvider) this;
            EntityType<?> entityType = entity.getType();
            return GeoEntityModelRegistry.getModel(entityType, entity);
        }catch (Exception ignored) {}
        return null;
    }
    /**
     * The red boxes around its bones while hitboxes are shown (F3 + B). Anything done to the list is what gets drawn, only on the client.
     * <pre><code> boxes.clear(); // Hide all of them
     * boxes.removeIf(box -> box.isPartOf("head")); // Hide the head and everything on it
     * boxes.replaceAll(box -> box.isBone("body") ? box.withColor(0, 1, 0, 1) : box); // Make one green </code></pre>
     */
    default void editDebugBoxes(List<DebugBox> boxes) {}
    private void logNoModelWarning(String translationKey) {
        ArcticLibrary.LOGGER.warn("Failed to get model for: {}", translationKey);
    }
    private void logNoBoneWarning(String name, String translationKey) {
        ArcticLibrary.LOGGER.warn("Cannot find bone {} for model: {}", name, translationKey);
    }

    default GeoBone getBone(String name) {
        Entity entity = (Entity) this;
        BakedGeoModel bakedGeoModel = this.getModel();
        if (bakedGeoModel == null) {
            logNoModelWarning(entity.getType().getTranslationKey());
            return null;
        }
        Optional<GeoBone> anchorBone = bakedGeoModel.getBone(name);
        if (anchorBone.isEmpty()) {
            logNoBoneWarning(name,entity.getType().getTranslationKey());
            return null;
        }
        return anchorBone.get();
    }
    default GlobalGeoBone getGlobalBone(String name, boolean useHeadYaw) {
        Entity entity = (Entity) this;
        BakedGeoModel bakedGeoModel = this.getModel();
        if (bakedGeoModel == null) {
            logNoModelWarning(entity.getType().getTranslationKey());
            return null;
        }
        Optional<GeoBone> anchorBone = bakedGeoModel.getBone(name);
        if (anchorBone.isEmpty()) {
            logNoBoneWarning(name,entity.getType().getTranslationKey());
            return null;
        }
        return GeoModelUtils.getBoneBounds(useHeadYaw ? entity.getHeadYaw() : entity.getBodyYaw(), anchorBone.get(), GeoModelUtils.getParentPath(bakedGeoModel, anchorBone.get()), entity);
    }
    default GlobalGeoBone getArmItemAnchorBounds(Arm arm, boolean useHeadYaw) {
        Entity entity = (Entity) this;
        BakedGeoModel bakedGeoModel = this.getModel();
        if (bakedGeoModel == null) {
            logNoModelWarning(entity.getType().getTranslationKey());
            return null;
        }
        Optional<GeoBone> anchorBone = switch (arm) {
            case LEFT -> bakedGeoModel.getBone("left_heldItemAnchor");
            case RIGHT -> bakedGeoModel.getBone("right_heldItemAnchor");
        };
        if (anchorBone.isEmpty()) {
            logNoBoneWarning( arm == Arm.LEFT ? "left_heldItemAnchor" : "right_heldItemAnchor",entity.getType().getTranslationKey());
            return null;
        }
        return GeoModelUtils.getBoneBounds(useHeadYaw ? entity.getHeadYaw() : entity.getBodyYaw(), anchorBone.get(), GeoModelUtils.getParentPath(bakedGeoModel, anchorBone.get()), entity);
    }
}
