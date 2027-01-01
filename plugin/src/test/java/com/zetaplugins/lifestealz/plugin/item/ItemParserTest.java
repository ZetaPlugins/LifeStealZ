package com.zetaplugins.lifestealz.plugin.item;

import com.zetaplugins.lifestealz.core.Health;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemParserTest {
    private static ItemCatalog parse(String yaml) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.loadFromString(yaml);
        } catch (InvalidConfigurationException e) {
            throw new AssertionError(e);
        }
        return ItemParser.parse(config);
    }

    @Test
    void readsShippedItems() {
        ItemCatalog items = ItemParser.parse(YamlConfiguration.loadConfiguration(new InputStreamReader(
                ItemParserTest.class.getClassLoader().getResourceAsStream("items.yml"), StandardCharsets.UTF_8)));

        assertThat(items.ids()).containsExactly("defaultheart", "revive");
        CustomItem heart = items.find("defaultheart").orElseThrow();
        assertThat(heart.type()).isEqualTo(ItemType.HEART);
        assertThat(heart.heart().value()).isEqualTo(Health.ofHearts(1));
        assertThat(heart.heart().maximum()).isEmpty();
        assertThat(heart.sound()).isPresent();
        assertThat(heart.texture()).hasValueSatisfying(t -> assertThat(t).hasToString("lifestealz:hardcore_heart"));
        assertThat(heart.recipes()).singleElement().satisfies(r -> assertThat(r.slots()).hasSize(9)
                .startsWith("GOLD_BLOCK").endsWith("DIAMOND_BLOCK"));
        CustomItem beacon = items.find("revive").orElseThrow();
        assertThat(beacon.type()).isEqualTo(ItemType.REVIVE_BEACON);
        assertThat(beacon.beacon().reviveSeconds()).isEqualTo(30);
        assertThat(beacon.sound()).isEmpty();
        assertThat(beacon.texture()).hasValueSatisfying(t -> assertThat(t).hasToString("lifestealz:revive_beacon"));
    }

    @Test
    void defaultsAndSingleRecipe() {
        CustomItem item = parse("""
                shard:
                  material: paper
                  whitelistedWorlds: [arena]
                  recipe:
                    rowOne: [AIR, AIR, AIR]
                    rowTwo: [AIR, "#logs", AIR]
                    rowThree: [AIR, AIR, AIR]
                """).find("shard").orElseThrow();

        assertThat(item.type()).isEqualTo(ItemType.NONE);
        assertThat(item.material()).isEqualTo(Material.PAPER);
        assertThat(item.despawnable()).isTrue();
        assertThat(item.texture()).isEmpty();
        assertThat(item.recipes()).extracting(CustomItem.Recipe::id).containsExactly("default");
        assertThat(item.isAllowedIn("arena")).isTrue();
        assertThat(item.isAllowedIn("world")).isFalse();
    }

    @Test
    void reviveBeaconsAreAlwaysBeacons() {
        assertThat(parse("r: {customItemType: revivebeacon, material: STONE}").find("r").orElseThrow().material())
                .isEqualTo(Material.BEACON);
    }

    @Test
    void explainsInvalidValues() {
        assertThatThrownBy(() -> parse("a: {material: NOPE}")).hasMessage("items.yml: a.material: unknown material 'NOPE'");
        assertThatThrownBy(() -> parse("a: {customItemType: hart}")).hasMessageContaining("a.customItemType").hasMessageContaining("hart");
        assertThatThrownBy(() -> parse("a: {customHeartValue: 0}")).hasMessageContaining("a.customHeartValue");
        assertThatThrownBy(() -> parse("a: {customItemType: heart, texture: hart}")).hasMessageContaining("a.texture").hasMessageContaining("hart");
        assertThatThrownBy(() -> parse("a: {customItemType: revivebeacon, texture: heart}")).hasMessageStartingWith("items.yml: a.texture: 'heart' can't be used");
        assertThatThrownBy(() -> parse("a: {particleColor: BEIGE}")).hasMessageContaining("a.particleColor");
        assertThatThrownBy(() -> parse("a: {recipes: {1: {rowOne: [DIRT]}}}")).hasMessageContaining("a.recipes.1.rowOne");
        assertThatThrownBy(() -> parse("\"a b\": {}")).hasMessageContaining("a b");
        assertThatThrownBy(() -> parse("a: {}\nA: {}")).hasMessageContaining("another item");
    }
}
