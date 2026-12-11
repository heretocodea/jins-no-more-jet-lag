package com.jin.nomorejetlag;

import android.graphics.Color;
import static com.jin.nomorejetlag.Model.Kind;

public final class Palette {
    private Palette() {}
    public static final int BACKGROUND = Color.rgb(252, 247, 242);
    public static final int CARD = Color.rgb(255, 252, 250);
    public static final int PURPLE = Color.rgb(110, 61, 173);
    public static final int TEXT = Color.rgb(48, 36, 61);
    public static final int MUTED = Color.rgb(110, 97, 117);
    public static final int AMBER = Color.rgb(150, 82, 18);
    public static final int TERRACOTTA = Color.rgb(156, 74, 46);
    public static final int ROSE = Color.rgb(153, 64, 92);
    public static final int LAVENDER = Color.rgb(240, 230, 250);
    public static final int PEACH = Color.rgb(252, 227, 209);
    public static final int BLUSH = Color.rgb(252, 230, 235);
    public static int color(Kind kind) {
        switch (kind) {
            case BRIGHT_LIGHT: case SOME_LIGHT: return AMBER;
            case CAFFEINE: return TERRACOTTA;
            case MELATONIN: return ROSE;
            default: return PURPLE;
        }
    }
    public static int surface(Kind kind) {
        switch (kind) {
            case BRIGHT_LIGHT: case SOME_LIGHT: case CAFFEINE: return PEACH;
            case MELATONIN: return BLUSH;
            default: return LAVENDER;
        }
    }
}
