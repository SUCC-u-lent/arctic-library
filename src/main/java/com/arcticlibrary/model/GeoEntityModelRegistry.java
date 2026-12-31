//Human Made, AI Edited (0 created, 0 deleted, 4 modified)
package com.arcticlibrary.model;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.entity.*;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;

import java.util.*;
import java.util.function.Function;

public class GeoEntityModelRegistry {
    private static final Map<EntityType<?>, Function<GeoAnimatable, BakedGeoModel>> MODEL_MAP = new HashMap<>();
    private static final Map<EntityType<?>, GeoModel<?>> DEFAULTED_MODEL_MAP = new HashMap<>();
    public static <T extends Entity & GeoAnimatable> GeoModel<T> register(EntityType<T> type, GeoModel<T> model) {
        if (MODEL_MAP.containsKey(type)) throw new IllegalStateException("Duplicate entity models registered");
        DEFAULTED_MODEL_MAP.put(type, model);
        MODEL_MAP.put(type, (entity) -> {
            try {
                //noinspection unchecked,deprecation
                Identifier modelLocation = model.getModelResource((T) entity);
                return GeckoLibCache.getBakedModels().get(modelLocation);
            } catch (Exception e) {
                ArcticLibrary.LOGGER.info("Failed to obtain model", e);
                return null;
            }
        });
        return model;
    }

    public static <T extends Entity & GeoAnimatable> BakedGeoModel getModel(EntityType<?> entityType, T entity) {
        if (!MODEL_MAP.containsKey(entityType)) throw new IllegalStateException("No model registered for "+entityType.getName());
        var getter = MODEL_MAP.get(entityType);
        return getter.apply(entity);
    }
    public static <T extends Entity & GeoAnimatable, M extends GeoModel<T>> M getRawModel(EntityType<?> entityType) {
        if (!MODEL_MAP.containsKey(entityType)) throw new IllegalStateException("No model registered for "+entityType.getName());
        try{
            //noinspection unchecked
            return (M) DEFAULTED_MODEL_MAP.get(entityType);
        }catch (Exception ignored){}
        return null;
    }
}
