package com.zetaplugins.lifestealz.core.death;

/** Language file keys used by the death rules. */
public final class MessageKeys {
    private MessageKeys() {}

    public static final String ALT_KILL = "altKill";
    public static final String BYPASS_VICTIM = "bypassVictim";
    /** Placeholder {@code %player%}: victim name. */
    public static final String BYPASS_KILLER = "bypassKiller";
    public static final String NO_HEART_LOSS_IN_GRACE_PERIOD = "noHeartLossInGracePeriod";
    public static final String NO_HEART_GAIN_IN_GRACE_PERIOD = "noHeartGainInGracePeriod";
    /** Placeholder {@code %time%}: remaining {@link java.time.Duration}. */
    public static final String HEART_GAIN_COOLDOWN = "heartGainCooldown";
    /** Placeholder {@code %limit%}: cap in whole hearts. */
    public static final String MAX_HEART_LIMIT_REACHED = "maxHeartLimitReached";
    /** Placeholders {@code %player%}, {@code %killer%}. */
    public static final String ELIMINATED_BY_PLAYER = "eliminationAnnouncement";
    /** Placeholder {@code %player%}. The typo stays for backwards compatability. */
    public static final String ELIMINATED_BY_NATURE = "eliminateionAnnouncementNature";
}
