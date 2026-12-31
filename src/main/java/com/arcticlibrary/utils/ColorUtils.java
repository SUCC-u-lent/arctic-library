//Human Made, AI Edited (0 created, 0 deleted, 1 modified)
package com.arcticlibrary.utils;

public class ColorUtils {
    public static int withAlpha(int color, double alpha) {
        alpha = Math.clamp(alpha, 0.0, 1.0);
        int a = (int) Math.round(alpha * 255.0f);
        return (color & 0x00FFFFFF) | (a << 24);
    }
    public static int blendColors(int colorA, int colorB, float t) {
        t = Math.clamp(t, 0.0f, 1.0f);

        int a = colorA >> 24 & 0xFF;
        int r = colorA >> 16 & 0xFF;
        int g = colorA >> 8 & 0xFF;
        int b = colorA & 0xFF;

        int a2 = (colorB >> 24) & 0xFF;
        int r2 = (colorB >> 16) & 0xFF;
        int g2 = (colorB >> 8) & 0xFF;
        int b2 = colorB & 0xFF;

        int alpha = (int) (a + (a2 - a) * t);
        int red = (int) (r + (r2 - r) * t);
        int green = (int) (g + (g2 - g) * t);
        int blue = (int) (b + (b2 - b) * t);

        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
