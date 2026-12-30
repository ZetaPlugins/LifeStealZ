package com.zetaplugins.lifestealz.plugin.session;

import com.zetaplugins.zetacore.di.annotation.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public final class HeartGainCooldowns {
    private final Map<UUID, Instant> lastGain = new ConcurrentHashMap<>();

    public Instant lastGain(UUID player) {
        return lastGain.get(player);
    }

    public void record(UUID player, Instant at) {
        lastGain.put(player, at);
    }
}
