//Human Made, AI Edited (1 created, 0 deleted, 5 modified)
package com.arcticlibrary.fake_player;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class FakePlayerModel extends GeoModel<FakePlayerAnimatable> {
    @Override
    public Identifier getModelResource(FakePlayerAnimatable animatable) {
        if (!(animatable.getReference() instanceof AbstractClientPlayerEntity clientPlayer)) return ArcticLibrary.id("geo/entity/fake_player_wide.geo.json");
        boolean isSlim = clientPlayer.getSkinTextures().model() == SkinTextures.Model.SLIM;
        return ArcticLibrary.id("geo/entity/fake_player_"+(isSlim?"slim":"wide")+".geo.json");
    }

    @Override
    public Identifier getTextureResource(FakePlayerAnimatable animatable) {
        if (!(animatable.getReference() instanceof AbstractClientPlayerEntity clientPlayer)) return Identifier.of("textures/entity/player/wide/steve.png");
        return clientPlayer.getSkinTextures().texture();
    }

    @Override
    public Identifier getAnimationResource(FakePlayerAnimatable animatable) {
        if (animatable.getReference().getRootVehicle() instanceof FakeablePlayerConnector connector) return connector.getFakePlayerAnimations();
        return FakeablePlayerConnector.DEFAULT_ANIMATIONS;
    }
}
