//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.model;

public class IrisConstraint {
    public static final IrisConstraint ONE_BY_TWO = new IrisConstraint(0.1f,0.1f,1f);
    public static final IrisConstraint TWO_BY_TWO = new IrisConstraint(0.1f,0.1f,1f);
    final float upConstraint;
    final float downConstraint;
    final float sideConstraint;
    public IrisConstraint(float upConstraint, float downConstraint, float sideConstraint) {
        this.upConstraint = upConstraint;
        this.downConstraint = downConstraint;
        this.sideConstraint = sideConstraint;
    }

    public float getUpConstraint() {
        return upConstraint;
    }

    public float getDownConstraint() {
        return downConstraint;
    }

    public float getSideConstraint() {
        return sideConstraint;
    }
}
