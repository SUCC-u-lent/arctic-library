//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.vehicle.ability;

public enum Activation {
        PRESS(10),
        HOLD(-1)
        ;

        final int highlightDuration;
        Activation(int highlightDuration) { this.highlightDuration = highlightDuration; }
        Activation() { this.highlightDuration = -1; }
        public boolean isStayHighlighted() { return this.highlightDuration < 0; }
        public int getHighlightDuration() { return this.highlightDuration; }
    }