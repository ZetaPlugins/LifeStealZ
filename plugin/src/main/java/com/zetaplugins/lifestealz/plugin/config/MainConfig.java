package com.zetaplugins.lifestealz.plugin.config;

import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.zetacore.config.annotation.ConfigFile;
import com.zetaplugins.zetacore.config.annotation.ConfigSection;

import java.util.ArrayList;
import java.util.List;

@ConfigFile("config")
public class MainConfig {
    public String lang = "en-US";
    public Hearts hearts = new Hearts();
    public Death death = new Death();
    public Elimination elimination = new Elimination();
    public HeartGainCooldown heartGainCooldown = new HeartGainCooldown();
    public AntiAlt antiAlt = new AntiAlt();
    public GracePeriod gracePeriod = new GracePeriod();
    public Bypass bypass = new Bypass();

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
        public boolean announce = true;
        public boolean rewardKiller = true;
        public List<String> commands = new ArrayList<>();
    }

    @ConfigSection
    public static class HeartGainCooldown {
        public boolean enabled = false;
        public long duration = 120;
        public boolean dropOnCooldown = true;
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
        public boolean loseHearts = false;
        public boolean gainHearts = false;
    }

    @ConfigSection
    public static class Bypass {
        public boolean enabled = true;
        public boolean loseHearts = false;
        public boolean gainHearts = false;
    }
}
