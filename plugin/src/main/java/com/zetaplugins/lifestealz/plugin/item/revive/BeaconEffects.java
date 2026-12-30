package com.zetaplugins.lifestealz.plugin.item.revive;

import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ParticleColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything there is to see at one revive beacon. The displays are not saved with the world, so none
 * can be left behind; {@link ReviveBeacons} recreates them when the chunk loads.
 */
final class BeaconEffects {
    private static final long PARTICLE_TICKS = 10;
    private static final float DECOY_SIZE = 1.01f;
    private static final int DECOY_GROW_TICKS = 5;
    private static final float LASER_HEIGHT = 150;
    private static final int LASER_GROW_TICKS = 150;
    private static final double RING_RADIUS = 1.5;
    private static final int RING_POINTS = 25;

    private final JavaPlugin plugin;
    private final Location corner;
    private final CustomItem.Beacon style;
    private final List<BlockDisplay> laser = new ArrayList<>();
    private BlockDisplay decoy;
    private BukkitTask idleParticles;
    private BukkitTask ring;

    BeaconEffects(JavaPlugin plugin, Location corner, CustomItem.Beacon style) {
        this.plugin = plugin;
        this.corner = corner;
        this.style = style;
        if (!style.decoy().isAir()) decoy = spawnDecoy();
        if (style.enchantParticles()) {
            Location top = corner.clone().add(0.5, 1, 0.5);
            idleParticles = Bukkit.getScheduler().runTaskTimer(plugin, () ->
                    top.getWorld().spawnParticle(Particle.ENCHANT, top, 25, 0.6, 0.5, 0.6, 0), 0, PARTICLE_TICKS);
        }
    }

    void startReviving() {
        if (style.laser()) {
            laser.add(spawnBeam(style.innerLaser(), 0.3f));
            laser.add(spawnBeam(style.outerLaser(), 0.5f));
        }
        if (style.particleRing()) {
            ring = Bukkit.getScheduler().runTaskTimer(plugin, () -> spawnRing(style.particleColor()), 0, PARTICLE_TICKS);
        }
    }

    /** @param animate let the laser collapse instead of vanishing; needs the plugin to stay enabled */
    void remove(boolean animate) {
        if (idleParticles != null) idleParticles.cancel();
        if (ring != null) ring.cancel();
        if (decoy != null) decoy.remove();
        if (!animate) {
            laser.forEach(BlockDisplay::remove);
            return;
        }
        for (BlockDisplay beam : laser) {
            Vector3f scale = beam.getTransformation().getScale();
            animate(beam, LASER_GROW_TICKS, new Vector3f(0, LASER_HEIGHT / 2, 0), new Vector3f(scale.x, 0, scale.z));
        }
        List<BlockDisplay> collapsing = List.copyOf(laser);
        Bukkit.getScheduler().runTaskLater(plugin, () -> collapsing.forEach(BlockDisplay::remove), LASER_GROW_TICKS);
    }

    private BlockDisplay spawnDecoy() {
        float inset = (1 - DECOY_SIZE) / 2;
        BlockDisplay display = spawn(corner, style.decoy(), new Vector3f(inset, 0.5f, inset), new Vector3f(DECOY_SIZE, 0, DECOY_SIZE));
        display.setBrightness(new Display.Brightness(8, 8));
        animateNextTick(display, DECOY_GROW_TICKS, new Vector3f(inset, inset, inset),
                new Vector3f(DECOY_SIZE, DECOY_SIZE, DECOY_SIZE));
        return display;
    }

    private BlockDisplay spawnBeam(Material material, float width) {
        Location location = corner.clone().add((1 - width) / 2, 0, (1 - width) / 2);
        BlockDisplay display = spawn(location, material, new Vector3f(), new Vector3f(width, 0.1f, width));
        animateNextTick(display, LASER_GROW_TICKS, new Vector3f(), new Vector3f(width, LASER_HEIGHT, width));
        return display;
    }

    private static BlockDisplay spawn(Location location, Material material, Vector3f translation, Vector3f scale) {
        return location.getWorld().spawn(location, BlockDisplay.class, display -> {
            display.setBlock(material.createBlockData());
            display.setPersistent(false);
            display.setTransformation(new Transformation(translation, new Quaternionf(), scale, new Quaternionf()));
        });
    }

    /** Clients only animate from a state they have already received. */
    private void animateNextTick(BlockDisplay display, int ticks, Vector3f translation, Vector3f scale) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (display.isValid()) animate(display, ticks, translation, scale);
        }, 2);
    }

    private static void animate(BlockDisplay display, int ticks, Vector3f translation, Vector3f scale) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformation(new Transformation(translation, new Quaternionf(), scale, new Quaternionf()));
    }

    private void spawnRing(ParticleColor color) {
        Location center = corner.clone().add(0.5, 0.75, 0.5);
        for (int i = 0; i < RING_POINTS; i++) {
            double angle = 2 * Math.PI * i / RING_POINTS;
            center.getWorld().spawnParticle(Particle.DUST,
                    center.clone().add(Math.cos(angle) * RING_RADIUS, 0, Math.sin(angle) * RING_RADIUS),
                    1, 0, 0, 0, new Particle.DustOptions(color.randomShade(), 1.2f));
        }
    }
}
