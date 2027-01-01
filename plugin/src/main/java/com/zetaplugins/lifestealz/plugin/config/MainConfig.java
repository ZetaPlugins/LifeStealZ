package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.zetacore.config.annotation.ConfigFile;
import com.zetaplugins.zetacore.config.annotation.ConfigSection;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;

import java.util.ArrayList;
import java.util.List;

@ConfigFile("config")
public class MainConfig {
    public String lang = "en-US";
    public boolean checkForUpdates = true;
    public Hearts hearts = new Hearts();
    public Death death = new Death();
    public Elimination elimination = new Elimination();
    public HeartGainCooldown heartGainCooldown = new HeartGainCooldown();
    public AntiAlt antiAlt = new AntiAlt();
    public GracePeriod gracePeriod = new GracePeriod();
    public Bypass bypass = new Bypass();
    public HeartItems heartItems = new HeartItems();
    public HeartUse heartUse = new HeartUse();
    public Withdraw withdraw = new Withdraw();
    public Revival revival = new Revival();
    public boolean preventCustomItemsInItemFrames = true;
    public ResourcePack resourcePack = new ResourcePack();
    public Webhook webhook = new Webhook();

    @ConfigSection
    public static class Hearts {
        public int start = 10;
        public int max = 20;
        public int min = 0;
        public int revive = 1;
        public int maxRevives = -1;
        public boolean enforceMaxOnAdminCommands = false;
    }

    @ConfigSection
    public static class Death {
        public int heartsPerKill = 1;
        public int heartsPerNaturalDeath = 1;
        public boolean loseHeartsToPlayers = true;
        public boolean loseHeartsToNature = true;
        public boolean dropHeartsOnKill = false;
        public boolean dropHeartsOnNaturalDeath = true;
        public boolean dropHeartsIfKillerAtMax = true;
    }

    @ConfigSection
    public static class Elimination {
        public EliminationMode mode = EliminationMode.BAN;
        // duration is not mapped, as it may be a text or a number; see SettingsMapper#toEliminationTimer
        public boolean announce = true;
        public boolean rewardKiller = true;
        public List<String> commands = new ArrayList<>();
    }

    @ConfigSection
    public static class HeartGainCooldown {
        public boolean enabled = false;
        public long duration = 120;
        public boolean dropOnCooldown = true;
        public boolean preventPickup = true;
    }

    @ConfigSection
    public static class AntiAlt {
        public boolean enabled = true;
        public boolean logAttempt = true;
        public boolean preventKill = false;
        public boolean sendMessage = false;
        public List<String> commands = new ArrayList<>();
    }

    @ConfigSection
    public static class GracePeriod {
        public boolean enabled = false;
        public long duration = 60;
        public boolean pvp = false;
        public boolean loseHearts = false;
        public boolean gainHearts = false;
        public boolean useHearts = false;
    }

    @ConfigSection
    public static class Bypass {
        public boolean enabled = true;
        public boolean loseHearts = false;
        public boolean gainHearts = false;
        public boolean useHearts = false;
    }

    @ConfigSection
    public static class HeartItems {
        public String withdraw = "defaultheart";
        public String kill = "defaultheart";
        public String naturalDeath = "defaultheart";
        public String heartGainCooldown = "defaultheart";
        public String maxHearts = "defaultheart";
    }

    @ConfigSection
    public static class HeartUse {
        public long cooldown = 0;
        public boolean heal = false;
        public boolean totemEffect = false;
        public List<String> commands = new ArrayList<>();
    }

    @ConfigSection
    public static class Withdraw {
        public int minRemainingHearts = 0;
        public boolean allowElimination = true;
        public boolean duringGracePeriod = false;
    }

    @ConfigSection
    public static class Revival {
        public List<String> startCommands = new ArrayList<>();
        public List<String> commands = new ArrayList<>();
        public Bossbar bossbar = new Bossbar();
    }

    @ConfigSection
    public static class ResourcePack {
        public boolean enabled = false;
        public boolean force = false;
        public String prompt = "";
        public String url = "";
        public String sha1 = "";
    }

    @ConfigSection
    public static class Webhook {
        public boolean elimination = false;
        public boolean revive = false;
        public String url = "";
    }

    @ConfigSection
    public static class Bossbar {
        public boolean enabled = false;
        public BarColor color = BarColor.RED;
        public BarStyle style = BarStyle.SOLID;
    }
}
