//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.animation;

import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class SequenceAnimation {
    private final List<String> introAnimations = new ArrayList<>();
    private final List<String> loopAnimations = new ArrayList<>();
    private String outroAnimation;
    private boolean built;

    private SequenceAnimation() {}

    public static SequenceAnimation begin() {
        return new SequenceAnimation();
    }

    public static SequenceAnimation createFrom(RawAnimation idleHappy) {
        String animationName = idleHappy.getAnimationStages().getFirst().animationName();
        return SequenceAnimation
                .begin()
                .thenPlay(animationName)
                .thenLoop(animationName)
                .thenOutro(animationName)
                .build();
    }

    public SequenceAnimation thenPlay(String animationName) {
        checkMutable();
        introAnimations.add(requireName(animationName));
        return this;
    }

    public SequenceAnimation thenLoop(String animationName) {
        checkMutable();
        loopAnimations.add(requireName(animationName));
        return this;
    }

    public SequenceAnimation thenOutro(String animationName) {
        checkMutable();

        if (outroAnimation != null)
            throw new IllegalStateException("An outro has already been defined");

        outroAnimation = requireName(animationName);
        return this;
    }
    public SequenceAnimation thenOutroAndBuild(String animationName) {
        return this.thenOutro(animationName)
                .build();
    }

    public SequenceAnimation build() {
        checkMutable();

        if (introAnimations.isEmpty() && loopAnimations.isEmpty() && outroAnimation == null)
            throw new IllegalStateException("A sequence needs at least animation");

        built = true;
        return this;
    }

    private void checkMutable() {
        if (built)
            throw new IllegalStateException("Sequence is already built");
    }

    private static String requireName(String name) {
        Objects.requireNonNull(name, "Animation name cannot be null");

        if (name.isBlank())
            throw new IllegalArgumentException("Animation name cannot be blank");

        return name;
    }

    public List<String> getIntroAnimations() {
        return List.copyOf(introAnimations);
    }

    public List<String> getLoopAnimations() {
        return List.copyOf(loopAnimations);
    }

    public String getOutroAnimation() {
        return outroAnimation;
    }

    public boolean isBuilt() {
        return built;
    }
}
