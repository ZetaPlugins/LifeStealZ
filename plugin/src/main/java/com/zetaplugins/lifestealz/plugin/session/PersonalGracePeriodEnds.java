package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.lifestealz.core.player.PlayerRecord;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/** Notices when the personal grace period of an online player ends, whether it ran out or was skipped. */
final class PersonalGracePeriodEnds {
    /** The online players who were in their personal grace period at the last update. */
    private Set<UUID> active = Set.of();

    /** @return the online players whose personal grace period has ended since the last call */
    List<UUID> update(Collection<PlayerRecord> online, Predicate<PlayerRecord> isActive) {
        Set<UUID> nowActive = new HashSet<>();
        List<UUID> ended = new ArrayList<>();
        for (PlayerRecord player : online) {
            if (isActive.test(player)) nowActive.add(player.id());
            else if (active.contains(player.id())) ended.add(player.id());
        }
        active = nowActive;
        return ended;
    }
}
