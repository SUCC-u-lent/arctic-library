package com.arcticlibrary.entity;

public interface DelayedDismount {
    /** How long the dismount takes */
    int getDismountTime();
    /** Invoked when the player first requests dismount, use to activate animations. */
    void onDismountStart();
    /**
     * Invoked when the {@link DelayedDismount#getDismountTime()} has passed.
     * <br/><b style="color:red">WARNING!</b> it is not reliable whether this fired before OR after the player has already been ejected.
     */
    void onDismounted();
}
