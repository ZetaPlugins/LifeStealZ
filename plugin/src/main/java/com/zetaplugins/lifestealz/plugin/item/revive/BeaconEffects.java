package com.zetaplugins.lifestealz.plugin.item.revive;

import com.zetaplugins.lifestealz.plugin.item.CustomItem;
import com.zetaplugins.lifestealz.plugin.item.ParticleColor;
import com.zetaplugins.lifestealz.plugin.pack.PackTextures;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Everything there is to see at one revive beacon. The displays are not saved with the world, so none
 * can be left behind; {@link ReviveBeacons} recreates them when the chunk loads.
 */
final class BeaconEffects {
    private static final long PARTICLE_TICKS = 10;
    private static final float DECOY_SIZE = 1.01f;
    /** Hides the beacon below a full-size model, but stays inside the decoy. */
    private static final float TEXTURE_SIZE = 1.005f;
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
    private NamespacedKey texture;
    private ItemDisplay textureDisplay;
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

    /**
     * Covers the beacon with an item model. Resource packs can't tell our beacons from normal ones.
     * @param model   null for the normal look
     * @param viewers who has the resource pack; everyone else would see a missing model
     */
    void setTexture(NamespacedKey model, Predicate<Player> viewers) {
        if (Objects.equals(model, texture)) return;
        texture = model;
        if (textureDisplay != null) textureDisplay.remove();
        textureDisplay = null;
        if (model == null) return;

        ItemStack stack = new ItemStack(Material.BEACON);
        stack.editMeta(meta -> meta.setItemModel(PackTextures.placed(model)));
        textureDisplay = corner.getWorld().spawn(corner.clone().add(0.5, 0.5, 0.5), ItemDisplay.class, display -> {
            display.setItemStack(stack);
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setViewRange(2); // else the normal core would appear from afar
            display.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(TEXTURE_SIZE), new Quaternionf()));
        });
        for (Player player : Bukkit.getOnlinePlayers()) setTextureVisible(player, viewers.test(player));
    }

    void setTextureVisible(Player player, boolean visible) {
        if (textureDisplay == null) return;
        if (visible) player.showEntity(plugin, textureDisplay);
        else player.hideEntity(plugin, textureDisplay);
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
        if (textureDisplay != null) textureDisplay.remove();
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
