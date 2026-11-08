package com.zetaplugins.lifestealz.core;

/**
 * An amount of max health in Minecraft health points (1 heart = 2 points).
 *
 * <p>Using whole points instead of a {@code double} keeps the arithmetic exact.
 */
public record Health(int points) implements Comparable<Health> {
    public static final Health ZERO = new Health(0);

    public Health {
        if (points < 0) throw new IllegalArgumentException("Health cannot be negative: " + points);
    }

    public static Health ofHearts(int hearts) {
        return new Health(Math.multiplyExact(hearts, 2));
    }

    public static Health ofPoints(int points) {
        return new Health(points);
    }

    /** Whole hearts, rounding half hearts down. */
    public int hearts() {
        return points / 2;
    }

    public boolean isZero() {
        return points == 0;
    }

    public Health plus(Health other) {
        return new Health(Math.addExact(points, other.points));
    }

    /** @throws IllegalArgumentException if the result would be negative */
    public Health minus(Health other) {
        return new Health(points - other.points);
    }

    public boolean isGreaterThan(Health other) {
        return points > other.points;
    }

    public boolean isAtMost(Health other) {
        return points <= other.points;
    }

    @Override
    public int compareTo(Health other) {
        return Integer.compare(points, other.points);
    }

    @Override
    public String toString() {
        return points % 2 == 0 ? hearts() + "♥" : (points / 2.0) + "♥";
    }
}
