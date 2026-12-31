//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.animation;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;

public record AnimationKey(BigInteger key, boolean isTerm) {
    public static AnimationKey from(String str) {
        return new AnimationKey(new BigInteger(str.getBytes(StandardCharsets.UTF_8)), true);
    }

    public static AnimationKey from(int keyId) {
        return new AnimationKey(BigInteger.valueOf(keyId), false);
    }

    public String getTerm() {
        if (!this.isTerm()) throw new IllegalStateException("Attempt to get term from a key not made using a term");
        return new String(key.toByteArray(), StandardCharsets.UTF_8);
    }
    public boolean isMatching(BigInteger value) {
        // Entities get both kinds of keys (e.g. "swing_hand"), so the other kind just doesn't match.
        return !this.isTerm() && this.key().equals(value);
    }
    public boolean isMatching(int value) {
        return this.isMatching(BigInteger.valueOf(value));
    }
    public boolean isMatching(String term) {
        return this.isTerm() && this.getTerm().equals(term);
    }
}
