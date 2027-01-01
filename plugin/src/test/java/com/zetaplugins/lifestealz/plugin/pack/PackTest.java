package com.zetaplugins.lifestealz.plugin.pack;

import com.zetaplugins.lifestealz.plugin.config.MainConfig;
import com.zetaplugins.lifestealz.plugin.item.ItemType;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PackTest {
    private static final Path PACK = Path.of("../resourcepack");

    private final MainConfig.ResourcePack config = new MainConfig.ResourcePack();
    private final Properties official = new Properties();

    PackTest() {
        official.setProperty("url", "https://example.com/official.zip");
        official.setProperty("sha1", "a".repeat(40));
    }

    @Test
    void namesMatchThePack() throws IOException {
        assertThat(itemModels("assets/lifestealz/items")).containsExactlyInAnyOrderElementsOf(
                Stream.of(PackTextures.HEARTS, PackTextures.REVIVES, PackTextures.REVIVE_BEACONS).flatMap(List::stream).toList());
    }

    @Test
    void everyBeaconTextureHasAPlacedVariant() throws IOException {
        assertThat(itemModels("assets/lifestealz/items/placed")).containsExactlyInAnyOrderElementsOf(PackTextures.REVIVE_BEACONS);
        assertThat(PackTextures.placed(new NamespacedKey("lifestealz", "revive_beacon"))).hasToString("lifestealz:placed/revive_beacon");
        assertThat(PackTextures.placed(new NamespacedKey("mypack", "beacon"))).hasToString("mypack:beacon");
    }

    private static List<String> itemModels(String folder) throws IOException {
        try (Stream<Path> files = Files.list(PACK.resolve(folder))) {
            return files.filter(Files::isRegularFile).map(f -> f.getFileName().toString())
                    .filter(name -> name.endsWith(".json")).map(name -> name.replace(".json", "")).toList();
        }
    }

    @Test
    void buildStoresHashOfTheZip() throws Exception {
        Properties built = new Properties();
        try (InputStream in = PackTest.class.getResourceAsStream("/resourcepack.properties")) {
            built.load(in);
        }
        byte[] hash = MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(Path.of("target/LifeStealZ-Pack.zip")));
        assertThat(built.getProperty("sha1")).isEqualTo(HexFormat.of().formatHex(hash));
        assertThat(built.getProperty("url")).startsWith("https://github.com/").doesNotContain("$");
    }

    @Test
    void parsesTextures() {
        assertThat(PackTextures.parse("none", ItemType.HEART)).isEmpty();
        assertThat(PackTextures.parse("heart", ItemType.HEART)).contains(new NamespacedKey("lifestealz", "heart"));
        assertThat(PackTextures.parse("mypack:hearts/ruby", ItemType.NONE)).contains(new NamespacedKey("mypack", "hearts/ruby"));
        assertThatThrownBy(() -> PackTextures.parse("hart", ItemType.HEART)).hasMessageContaining("hart").hasMessageContaining("crystal_heart");
        assertThatThrownBy(() -> PackTextures.parse("My Pack:x", ItemType.HEART)).hasMessageContaining("My Pack:x");
    }

    @Test
    void texturesOnlyFitTheirItemType() {
        assertThat(PackTextures.parse("revive_beacon_skull", ItemType.REVIVE_BEACON)).isPresent();
        assertThat(PackTextures.parse("revive_crystal", ItemType.REVIVE)).isPresent();
        assertThatThrownBy(() -> PackTextures.parse("revive_crystal", ItemType.REVIVE_BEACON)).hasMessageContaining("\"revivebeacon\"");
        assertThatThrownBy(() -> PackTextures.parse("broken_heart", ItemType.REVIVE_BEACON))
                .hasMessageContaining("broken_heart").hasMessageContaining("\"revivebeacon\"").hasMessageContaining("revive_beacon_skull");
        assertThatThrownBy(() -> PackTextures.parse("revive_beacon", ItemType.HEART)).hasMessageContaining("\"heart\"");
        assertThatThrownBy(() -> PackTextures.parse("lifestealz:revive_beacon", ItemType.HEART)).hasMessageContaining("\"heart\"");
        for (ItemType type : List.of(ItemType.REVIVE, ItemType.NONE, ItemType.NON_USABLE)) {
            assertThat(PackTextures.parse("none", type)).isEmpty();
            assertThatThrownBy(() -> PackTextures.parse("heart", type)).hasMessageContaining(type.id());
            assertThatThrownBy(() -> PackTextures.parse("revive_beacon", type)).hasMessageContaining(type.id());
        }
    }

    @Test
    void isOptIn() {
        assertThat(PackSettings.from(config, official)).isEmpty();
    }

    @Test
    void usesOfficialPackUnlessThereIsAnother() {
        config.enabled = true;
        config.sha1 = "b".repeat(40); // belongs to a custom url
        PackSettings pack = PackSettings.from(config, official).orElseThrow();
        assertThat(pack.url()).hasToString("https://example.com/official.zip");
        assertThat(pack.sha1()).isEqualTo("a".repeat(40));

        config.url = "https://example.com/mine.zip";
        pack = PackSettings.from(config, official).orElseThrow();
        assertThat(pack.url()).hasToString("https://example.com/mine.zip");
        assertThat(pack.sha1()).isEqualTo("b".repeat(40));
    }

    @Test
    void explainsInvalidValues() {
        config.enabled = true;
        config.url = "pack.zip";
        assertThatThrownBy(() -> PackSettings.from(config, official)).hasMessageContaining("resourcePack.url");
        config.url = "https://example.com/mine.zip";
        config.sha1 = "abc";
        assertThatThrownBy(() -> PackSettings.from(config, official)).hasMessageContaining("resourcePack.sha1");
    }
}
