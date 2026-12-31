//Human Made, AI Edited (24 created, 0 deleted, 7 modified)
package com.arcticlibrary.animation;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

import com.google.common.collect.MapMaker;
import net.minecraft.entity.Entity;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

public final class SequenceAnimator implements AutoCloseable {
    // Weak and by identity: goes away with the entity, and a reloaded entity gets a fresh one.
    private static final Map<Entity, Map<SequenceAnimation, SequenceAnimator>> SEQUENCE_MAP =
            new MapMaker().weakKeys().makeMap();
    /** Entities that had one closed before. The next one is a replacement and not from a freshly loaded entity. */
    private static final Set<Entity> REPLACED =
            Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

    private static final Map<String, RawAnimation> LOOP_CACHE =
            new ConcurrentHashMap<>();
    private static final Map<String, RawAnimation> HOLD_CACHE =
            new ConcurrentHashMap<>();

    public static SequenceAnimator createFor(
            Entity entity, SequenceAnimation animation) {
        return createFor(entity, animation, 0);
    }

    /**
     * @param clipTransitionTicks Blend time into the outro, which can cut a loop short at any point.
     * The other clips only start once the previous one has ended, so those don't blend.
     * Only use this if the controller also plays the idle/walk animations. On a separate
     * controller it has to be 0, there GeckoLib blends from the pose of the controllers before it.
     */
    public static synchronized SequenceAnimator createFor(
            Entity entity, SequenceAnimation animation, int clipTransitionTicks) {

        Objects.requireNonNull(entity, "Entity cannot be null");
        Objects.requireNonNull(animation, "Sequence cannot be null");

        return SEQUENCE_MAP
                .computeIfAbsent(entity, _ -> new HashMap<>())
                .computeIfAbsent(animation, sequence -> new SequenceAnimator(entity, sequence, clipTransitionTicks));
    }

    private enum Phase {
        INTRO,
        LOOP,
        OUTRO,
        FINISHED
    }

    private final WeakReference<Entity> entity; // Weak, else the map would keep the entity loaded forever.
    private final boolean isReplacement;
    private final SequenceAnimation sequence;
    private final int clipTransitionTicks;

    private Phase phase = Phase.FINISHED;
    private int introIndex;

    private String currentName;
    private boolean pendingStart;
    private int startTransitionTicks;
    private boolean updatedBefore;
    private boolean closed;

    private static int TRANSITION_TICKS = 6;

    /** A closed one never plays anything again, get a new one with {@link #createFor}. */
    public boolean isClosed() {
        return closed;
    }

    /** Stops it and removes it from the cache, so {@link #createFor} makes a new one the next time. */
    @Override
    public void close() {
        this.stop();
        this.closed = true;
        synchronized (SequenceAnimator.class) {
            Entity entity = this.entity.get();
            if (entity == null) return;
            Map<SequenceAnimation, SequenceAnimator> animators = SEQUENCE_MAP.get(entity);
            if (animators != null && animators.remove(this.sequence, this)) REPLACED.add(entity);
        }
    }

    public static void setTransitionTicks(int transitionTicks) {
        TRANSITION_TICKS = transitionTicks; // Due to being a library this is the only way to modify it.
    }

    private SequenceAnimator(Entity entity, SequenceAnimation sequence, int clipTransitionTicks) {
        this.entity = new WeakReference<>(entity);
        this.isReplacement = REPLACED.contains(entity);
        this.sequence = sequence;
        this.clipTransitionTicks = clipTransitionTicks;

        if (!sequence.isBuilt()) {
            throw new IllegalArgumentException(
                    "Sequence must be built before creating its animator");
        }
    }

    /** Starts the sequence from the beginning. */
    public void restart() {
        if (closed) return;
        introIndex = 0;

        if (sequence.getIntroAnimations().isEmpty()) {
            phase = Phase.LOOP;
            chooseLoop();
        } else {
            phase = Phase.INTRO;
            select(sequence.getIntroAnimations().getFirst());
        }
        startTransitionTicks = TRANSITION_TICKS;
    }

    /**
     * Requests the outro. The current clip will be replaced by the outro.
     * Repeated requests are ignored.
     */
    public void requestOutro() {
        if (phase == Phase.OUTRO || phase == Phase.FINISHED) {
            return;
        }

        startOutro();
        startTransitionTicks = clipTransitionTicks;
    }

    /** Ends the sequence right away, without the outro. */
    public void stop() {
        phase = Phase.FINISHED;
        currentName = null;
        pendingStart = false;
    }

    public boolean isFinished() {
        return phase == Phase.FINISHED;
    }

    public boolean isActive() {
        return phase != Phase.FINISHED;
    }

    /**
     * Call from the animation controller predicate, every time and not only while active.
     * Plays the intro when active turns true, loops while it stays true and plays the outro when it
     * turns false. This can be repeated as often as needed.
     * Returns null while there is nothing to play.
     */
    public RawAnimation update(AnimationController<?> controller, boolean active) {
        if (closed) return null;
        if (active && (phase == Phase.OUTRO || phase == Phase.FINISHED)) {
            restart();

            // It was already active when the entity got loaded, so the intro has been played before.
            if (!updatedBefore && !isReplacement && !sequence.getLoopAnimations().isEmpty()) {
                phase = Phase.LOOP;
                chooseLoop();
            }
        } else if (!active) {
            requestOutro();
        }

        updatedBefore = true;
        return play(controller);
    }

    /**
     * For sequences that are always active, like idles.
     * Returns null after the sequence has finished.
     */
    public RawAnimation update(AnimationController<?> controller) {
        if (closed) return null;
        if (!updatedBefore) {
            updatedBefore = true;
            restart();
        }

        return play(controller);
    }

    private RawAnimation play(AnimationController<?> controller) {
        // Something else was playing on this controller, so blend back in from that.
        if (phase != Phase.FINISHED && !pendingStart
                && !getCurrentClip().equals(controller.getCurrentRawAnimation())) {
            pendingStart = true;
            startTransitionTicks = TRANSITION_TICKS;
        }

        // Clips hold their last frame, which pauses the controller. The pose stays until the next one starts.
        if (phase != Phase.FINISHED && !pendingStart
                && controller.getAnimationState() == AnimationController.State.PAUSED) {
            advance();
        }

        int missingClips = 0;
        while (phase != Phase.FINISHED && pendingStart) {
            RawAnimation clip = getCurrentClip();

            controller.transitionLength(startTransitionTicks);
            // Without the reset GeckoLib ignores a clip that is the same as the previous one.
            controller.forceAnimationReset();
            controller.setAnimation(clip);
            pendingStart = false;

            // GeckoLib refuses clips that don't exist, skip those instead of getting stuck on them.
            if (!clip.equals(controller.getCurrentRawAnimation())) {
                if (++missingClips > sequence.getIntroAnimations().size() + sequence.getLoopAnimations().size()) stop();
                else advance();
            }
        }

        return phase == Phase.FINISHED ? null : getCurrentClip();
    }

    private void advance() {
        switch (phase) {
            case INTRO -> {
                List<String> intros = sequence.getIntroAnimations();

                introIndex++;

                if (introIndex < intros.size()) {
                    select(intros.get(introIndex));
                } else {
                    phase = Phase.LOOP;
                    chooseLoop();
                }
            }

            case LOOP -> chooseLoop();

            case OUTRO -> stop();

            case FINISHED -> {
                // Nothing to advance.
            }
        }
    }

    private void chooseLoop() {
        List<String> loops = sequence.getLoopAnimations();

        if (loops.isEmpty()) {
            // No loops defined: go straight to the outro, or finish.
            startOutro();
            return;
        }

        select(loops.get(ThreadLocalRandom.current().nextInt(loops.size())));
    }

    private void startOutro() {
        String outro = sequence.getOutroAnimation();
        if (outro == null) {
            stop();
            return;
        }

        phase = Phase.OUTRO;
        select(outro);
    }

    private void select(String animationName) {
        currentName = animationName;
        pendingStart = true;
        startTransitionTicks = 0;
    }

    private RawAnimation getCurrentClip() {
        // A single loop can just keep looping, everything else has to end so the next clip can be picked.
        if (phase == Phase.LOOP && sequence.getLoopAnimations().size() == 1)
            return LOOP_CACHE.computeIfAbsent(currentName, name -> RawAnimation.begin().thenLoop(name));
        return HOLD_CACHE.computeIfAbsent(currentName, name -> RawAnimation.begin().thenPlayAndHold(name));
    }
}
