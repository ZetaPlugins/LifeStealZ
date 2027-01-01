package com.zetaplugins.lifestealz.core.player;

import com.zetaplugins.lifestealz.core.Health;

/**
 * Who may be revived and what they come back with.
 *
 * @param reviveHealth max health after a revive
 * @param maxRevives   how often a player may be revived. Negative means unlimited.
 */
public record RevivePolicy(Health reviveHealth, int maxRevives) {

    public static RevivePolicy unlimited(Health reviveHealth) {
        return new RevivePolicy(reviveHealth, -1);
    }

    public boolean isUnlimited() {
        return maxRevives < 0;
    }

    public boolean canRevive(PlayerRecord player) {
        return player.isEliminated() && (isUnlimited() || player.timesRevived() < maxRevives);
    }

    /** @return the revived player, or the unchanged player if they can't be revived */
    public PlayerRecord apply(PlayerRecord player) {
        return canRevive(player) ? player.revived(reviveHealth) : player;
    }
}
