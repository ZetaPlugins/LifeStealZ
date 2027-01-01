package com.zetaplugins.lifestealz.core.death;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.death.DeathEffect.*;
import com.zetaplugins.lifestealz.core.death.DeathOutcome.Kind;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Decides what a player death does to hearts.
 *
 * <p>Order of checks:
 * <ol>
 *     <li>Region / config: does this kind of death cost hearts at all?</li>
 *     <li>Anti-alt: same IP kills may be blocked entirely.</li>
 *     <li>Bypass: a protected victim or killer cancels the whole heart transfer.</li>
 *     <li>Grace period: a protected victim keeps their hearts; a protected killer just gains nothing.</li>
 *     <li>Where the victim's lost hearts go: to the killer, dropped, or nowhere.</li>
 *     <li>Elimination if the victim would end at or below the minimum.</li>
 * </ol>
 */
public final class DeathResolver {

    public DeathOutcome resolve(DeathContext ctx, LifestealSettings settings) {
        List<DeathEffect> effects = new ArrayList<>();
        Participant victim = ctx.victim();
        Participant killer = ctx.killer();
        boolean pvp = ctx.isPvp();

        Health loss = pvp ? settings.death().lossOnPlayerKill() : settings.death().lossOnNaturalDeath();
        boolean deathCostsHearts = pvp ? settings.death().loseHeartsToPlayers() : settings.death().loseHeartsToNature();
        if (!ctx.heartLossAllowedHere() || !deathCostsHearts || loss.isZero()) {
            return new DeathOutcome(Kind.NO_HEART_LOSS, effects);
        }

        // Anti-alt
        LifestealSettings.AntiAlt antiAlt = settings.antiAlt();
        if (pvp && antiAlt.enabled() && ctx.sameAddress()) {
            if (antiAlt.logAttempt()) effects.add(new LogAltKill(killer.name(), victim.name()));
            if (antiAlt.sendMessage()) effects.add(new Message(killer.id(), MessageKeys.ALT_KILL, Map.of()));
            if (!antiAlt.commands().isEmpty()) {
                effects.add(new RunConsoleCommands(substitute(antiAlt.commands(), killer.name(), victim.name())));
            }
            if (antiAlt.preventKill()) return new DeathOutcome(Kind.ALT_KILL_PREVENTED, effects);
        }

        // Bypass: blocks the whole transfer, even if only one side is protected.
        boolean victimBypass = victim.hasBypass() && !settings.bypass().loseHearts();
        boolean killerBypass = pvp && killer.hasBypass() && !settings.bypass().gainHearts();
        if (victimBypass || killerBypass) {
            if (victimBypass) effects.add(new Message(victim.id(), MessageKeys.BYPASS_VICTIM, Map.of()));
            if (killerBypass) {
                effects.add(new Message(killer.id(), MessageKeys.BYPASS_KILLER, Map.of("%player%", victim.name())));
            }
            return new DeathOutcome(Kind.BYPASS, effects);
        }

        // Grace period: the victim keeps their hearts; a killer in grace simply can't gain any.
        boolean victimGrace = victim.inGracePeriod() && !settings.gracePeriod().loseHearts();
        boolean killerGrace = pvp && killer.inGracePeriod() && !settings.gracePeriod().gainHearts();
        if (victimGrace) effects.add(new Message(victim.id(), MessageKeys.NO_HEART_LOSS_IN_GRACE_PERIOD, Map.of()));
        if (killerGrace) effects.add(new Message(killer.id(), MessageKeys.NO_HEART_GAIN_IN_GRACE_PERIOD, Map.of()));
        if (victimGrace) return new DeathOutcome(Kind.GRACE_PERIOD, effects);

        HeartSink sink = pvp
                ? pvpSink(ctx, settings, loss, killerGrace, effects)
                : naturalSink(settings);

        boolean eliminated = victim.maxHealth().points() - loss.points() <= settings.hearts().min().points();
        if (eliminated) {
            eliminate(ctx, settings, loss, sink, effects);
            return new DeathOutcome(Kind.ELIMINATION, effects);
        }

        effects.add(new SetMaxHealth(victim.id(), victim.maxHealth().minus(loss)));
        applySink(sink, ctx, loss, effects);
        return new DeathOutcome(pvp ? Kind.PVP_DEATH : Kind.NATURAL_DEATH, effects);
    }

    /** Decides where the hearts lost in a PvP death end up, adding any messages explaining why. */
    private HeartSink pvpSink(DeathContext ctx, LifestealSettings settings, Health loss,
                              boolean killerGrace, List<DeathEffect> effects) {
        Participant killer = ctx.killer();
        LifestealSettings.DeathRules death = settings.death();
        HeartSink fallback = death.dropOnPlayerKill() ? HeartSink.drop(DropSite.VICTIM, HeartItemKind.KILL) : HeartSink.NONE;

        if (killerGrace) return fallback;

        Duration cooldownLeft = cooldownRemaining(killer, ctx.now(), settings.heartGainCooldown());
        if (cooldownLeft != null) {
            effects.add(new Message(killer.id(), MessageKeys.HEART_GAIN_COOLDOWN, Map.of("%time%", cooldownLeft)));
            return settings.heartGainCooldown().dropOnCooldown()
                    ? HeartSink.drop(DropSite.KILLER, HeartItemKind.HEART_GAIN_COOLDOWN)
                    : fallback;
        }

        if (killer.maxHealth().plus(loss).isGreaterThan(killer.healthCap())) {
            if (death.dropIfKillerAtMax()) return HeartSink.drop(DropSite.KILLER, HeartItemKind.MAX_HEARTS);
            effects.add(new Message(killer.id(), MessageKeys.MAX_HEART_LIMIT_REACHED,
                    Map.of("%limit%", killer.healthCap().hearts())));
            return fallback;
        }

        return death.dropOnPlayerKill() ? fallback : HeartSink.GAIN;
    }

    private HeartSink naturalSink(LifestealSettings settings) {
        return settings.death().dropOnNaturalDeath()
                ? HeartSink.drop(DropSite.VICTIM, HeartItemKind.NATURAL_DEATH)
                : HeartSink.NONE;
    }

    private void eliminate(DeathContext ctx, LifestealSettings settings, Health loss, HeartSink sink,
                           List<DeathEffect> effects) {
        Participant victim = ctx.victim();
        LifestealSettings.EliminationRules rules = settings.elimination();

        if (!rules.commands().isEmpty()) {
            effects.add(new RunConsoleCommands(substitute(rules.commands(), victim.name())));
        }
        if (rules.rewardKiller()) applySink(sink, ctx, loss, effects);

        if (rules.mode() == EliminationMode.RESPAWN) {
            effects.add(new SetMaxHealth(victim.id(), settings.hearts().revive()));
            return;
        }

        effects.add(new Eliminate(victim.id(), rules.mode()));
        String killerName = ctx.optionalKiller().map(Participant::name).orElse(null);
        if (rules.announce()) {
            effects.add(killerName != null
                    ? new Broadcast(MessageKeys.ELIMINATED_BY_PLAYER, Map.of("%player%", victim.name(), "%killer%", killerName))
                    : new Broadcast(MessageKeys.ELIMINATED_BY_NATURE, Map.of("%player%", victim.name())));
            effects.add(new SuppressDeathMessage());
        }
        effects.add(new EliminationWebhook(victim.name(), killerName));
    }

    private void applySink(HeartSink sink, DeathContext ctx, Health loss, List<DeathEffect> effects) {
        switch (sink.type()) {
            case NONE -> { }
            case GAIN -> {
                Participant killer = ctx.killer();
                effects.add(new SetMaxHealth(killer.id(), killer.maxHealth().plus(loss)));
                effects.add(new Heal(killer.id(), loss));
                effects.add(new RecordHeartGain(killer.id(), ctx.now()));
            }
            case DROP -> {
                if (loss.hearts() > 0) effects.add(new DropHearts(sink.site(), sink.item(), loss.hearts()));
            }
        }
    }

    /** @return time left on the killer's heart gain cooldown, or {@code null} if not on cooldown */
    private static Duration cooldownRemaining(Participant killer, Instant now, LifestealSettings.HeartGainCooldown cooldown) {
        if (!cooldown.enabled() || killer.lastHeartGain() == null) return null;
        Instant ends = killer.lastHeartGain().plus(cooldown.duration());
        return ends.isAfter(now) ? Duration.between(now, ends) : null;
    }

    private static List<String> substitute(List<String> commands, String... playerNames) {
        List<String> result = new ArrayList<>();
        for (String name : playerNames) {
            for (String command : commands) result.add(command.replace("&player&", name));
        }
        return result;
    }

    private record HeartSink(Type type, DropSite site, HeartItemKind item) {
        enum Type { NONE, GAIN, DROP }

        static final HeartSink NONE = new HeartSink(Type.NONE, null, null);
        static final HeartSink GAIN = new HeartSink(Type.GAIN, null, null);

        static HeartSink drop(DropSite site, HeartItemKind item) {
            return new HeartSink(Type.DROP, site, item);
        }
    }
}
