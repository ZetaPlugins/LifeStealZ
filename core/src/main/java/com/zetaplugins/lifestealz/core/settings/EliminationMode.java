package com.zetaplugins.lifestealz.core.settings;

public enum EliminationMode {
    /** The player is kicked and can't rejoin until revived (v2 default). */
    BAN,
    /** The player stays online but is locked into spectator mode until revived. */
    SPECTATOR,
    /** The player is not eliminated and keeps playing with {@code reviveHearts} (v2 {@code disablePlayerBanOnElimination}). */
    RESPAWN
}
