package com.zetaplugins.lifestealz.plugin.item;

import org.bukkit.Color;

import java.util.concurrent.ThreadLocalRandom;

/** Slightly varying shades of a color, for livelier particles. */
public enum ParticleColor {
    WHITE(230, 255, 230, 255, 230, 255),
    GRAY(100, 155, 100, 155, 100, 155),
    RED(200, 255, 0, 39, 0, 39),
    ORANGE(230, 255, 100, 150, 0, 19),
    YELLOW(230, 255, 230, 255, 0, 39),
    GREEN(0, 39, 200, 255, 0, 39),
    BLUE(0, 39, 0, 39, 200, 255),
    PURPLE(150, 230, 0, 39, 150, 230),
    PINK(230, 255, 100, 150, 150, 230);

    /** Inclusive min and max of red, green and blue. */
    private final int[] bounds;

    ParticleColor(int... bounds) {
        this.bounds = bounds;
    }

    public Color randomShade() {
        return Color.fromRGB(random(0), random(2), random(4));
    }

    private int random(int index) {
        return ThreadLocalRandom.current().nextInt(bounds[index], bounds[index + 1] + 1);
    }
}
