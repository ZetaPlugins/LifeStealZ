package com.zetaplugins.lifestealz.core.death;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.death.DeathEffect.*;
import com.zetaplugins.lifestealz.core.death.DeathOutcome.Kind;
import com.zetaplugins.lifestealz.core.settings.EliminationMode;
import com.zetaplugins.lifestealz.core.settings.LifestealSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

import static com.zetaplugins.lifestealz.core.death.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class DeathResolverInvariantsTest {

    private static final int CASES = 200_000;
    private static final long SEED = 0x11FE57EA1L;

    private final DeathResolver resolver = new DeathResolver();

    record Case(LifestealSettings settings, DeathContext ctx) {}

    @Test
    void invariantsHoldForAllConfigCombinations() {
        SplittableRandom random = new SplittableRandom(SEED);
        List<String> failures = new ArrayList<>();

        for (int i = 0; i < CASES && failures.size() < 10; i++) {
            Case c = randomCase(random);
            DeathOutcome outcome = resolver.resolve(c.ctx(), c.settings());
            List<String> violated = check(c, outcome);
            if (!violated.isEmpty()) {
                failures.add("case " + i + " violated " + violated + "\n  " + c + "\n  -> " + outcome);
            }
        }

        assertThat(failures).as("invariant violations").isEmpty();
    }

    private static Case randomCase(SplittableRandom r) {
        var s = settings();
        s.minHearts = r.nextInt(3);
        s.reviveHearts = 1 + r.nextInt(3);
        s.heartsPerKill = r.nextInt(3);
        s.heartsPerNaturalDeath = r.nextInt(3);
        s.loseHeartsToPlayers = r.nextBoolean();
        s.loseHeartsToNature = r.nextBoolean();
        s.dropOnPlayerKill = r.nextBoolean();
        s.dropOnNaturalDeath = r.nextBoolean();
        s.dropIfKillerAtMax = r.nextBoolean();
        s.eliminationMode = EliminationMode.values()[r.nextInt(EliminationMode.values().length)];
        s.announceElimination = r.nextBoolean();
        s.rewardKillerOnElimination = r.nextBoolean();
        if (r.nextBoolean()) s.eliminationCommands.add("say &player&");
        s.cooldownEnabled = r.nextBoolean();
        s.dropOnCooldown = r.nextBoolean();
        s.antiAltEnabled = r.nextBoolean();
        s.antiAltPreventKill = r.nextBoolean();
        s.antiAltLog = r.nextBoolean();
        s.antiAltMessage = r.nextBoolean();
        if (r.nextBoolean()) s.antiAltCommands.add("kick &player&");
        s.graceLoseHearts = r.nextBoolean();
        s.graceGainHearts = r.nextBoolean();
        s.bypassLoseHearts = r.nextBoolean();
        s.bypassGainHearts = r.nextBoolean();

        var victim = player("victim").hearts(1 + r.nextInt(6));
        if (r.nextBoolean()) victim.inGracePeriod();
        if (r.nextBoolean()) victim.withBypass();

        Participant killer = null;
        if (r.nextBoolean()) {
            int cap = 5 + r.nextInt(3);
            var k = player("killer").cap(cap).hearts(cap - r.nextInt(4));
            if (r.nextBoolean()) k.inGracePeriod();
            if (r.nextBoolean()) k.withBypass();
            switch (r.nextInt(3)) {
                case 0 -> k.gainedHeartsAgo(Duration.ofSeconds(10));
                case 1 -> k.gainedHeartsAgo(Duration.ofHours(1));
                default -> { }
            }
            killer = k.build();
        }

        DeathContext ctx = new DeathContext(victim.build(), killer, NOW, r.nextInt(5) > 0, r.nextBoolean());
        return new Case(s.build(), ctx);
    }

    private static List<String> check(Case c, DeathOutcome o) {
        List<String> violated = new ArrayList<>();
        LifestealSettings s = c.settings();
        DeathContext ctx = c.ctx();
        Participant victim = ctx.victim();
        Participant killer = ctx.killer();
        boolean pvp = ctx.isPvp();
        Health loss = pvp ? s.death().lossOnPlayerKill() : s.death().lossOnNaturalDeath();
        boolean costsHearts = ctx.heartLossAllowedHere() && !loss.isZero()
                && (pvp ? s.death().loseHeartsToPlayers() : s.death().loseHeartsToNature());

        List<SetMaxHealth> victimSets = o.effects(SetMaxHealth.class).stream().filter(e -> e.player().equals(victim.id())).toList();
        List<SetMaxHealth> killerSets = pvp
                ? o.effects(SetMaxHealth.class).stream().filter(e -> e.player().equals(killer.id())).toList()
                : List.of();
        List<Eliminate> eliminations = o.effects(Eliminate.class);
        int dropped = o.effects(DropHearts.class).stream().mapToInt(DropHearts::amount).sum();
        boolean victimChanged = !victimSets.isEmpty() || !eliminations.isEmpty();

        // Only the two players involved are ever targeted.
        Set<UUID> involved = pvp ? Set.of(victim.id(), killer.id()) : Set.of(victim.id());
        for (DeathEffect e : o.effects()) {
            UUID target = switch (e) {
                case SetMaxHealth x -> x.player();
                case Heal x -> x.player();
                case RecordHeartGain x -> x.player();
                case Eliminate x -> x.player();
                case Message x -> x.recipient();
                default -> null;
            };
            if (target != null && !involved.contains(target)) violated.add("targets uninvolved player");
        }

        if (!costsHearts && !o.effects().isEmpty()) violated.add("effects although death costs no hearts");
        if (victimSets.size() + eliminations.size() > 1) violated.add("victim changed more than once");
        if (killerSets.size() > 1) violated.add("killer changed more than once");

        // Victim ends up exactly one loss lower, eliminated, or respawned.
        boolean belowMin = victim.maxHealth().points() - loss.points() <= s.hearts().min().points();
        for (SetMaxHealth set : victimSets) {
            boolean respawned = belowMin && s.elimination().mode() == EliminationMode.RESPAWN
                    && set.value().equals(s.hearts().revive());
            boolean lostExactly = !belowMin && set.value().equals(victim.maxHealth().minus(loss));
            if (!respawned && !lostExactly) violated.add("victim set to unexpected value");
            if (!respawned && set.value().isAtMost(s.hearts().min())) violated.add("victim left at/below min without elimination");
        }
        if (!eliminations.isEmpty() && !belowMin) violated.add("eliminated while above min");
        if (o.kind() == Kind.ELIMINATION && s.elimination().mode() != EliminationMode.RESPAWN && eliminations.size() != 1) {
            violated.add("elimination without Eliminate effect");
        }

        // Killer gains exactly the loss, never above their cap, and gain is all-or-nothing.
        for (SetMaxHealth set : killerSets) {
            if (!set.value().equals(killer.maxHealth().plus(loss))) violated.add("killer gained wrong amount");
            if (set.value().isGreaterThan(killer.healthCap())) violated.add("killer above cap");
        }
        boolean gained = !killerSets.isEmpty();
        if (gained != o.has(Heal.class) || gained != o.has(RecordHeartGain.class)) violated.add("partial heart gain");

        // Hearts are never duplicated.
        int created = (gained ? loss.hearts() : 0) + dropped;
        if (created > loss.hearts()) violated.add("hearts created from nothing (" + created + " > " + loss.hearts() + ")");
        if (gained && dropped > 0) violated.add("both gained and dropped");
        if (o.effects(DropHearts.class).size() > 1) violated.add("dropped more than once");
        if (created > 0 && !victimChanged) violated.add("hearts given out without victim losing any");

        // Protection.
        boolean victimProtected = (victim.hasBypass() && !s.bypass().loseHearts())
                || (victim.inGracePeriod() && !s.gracePeriod().loseHearts());
        boolean killerBypass = pvp && killer.hasBypass() && !s.bypass().gainHearts();
        boolean altPrevented = pvp && ctx.sameAddress() && s.antiAlt().enabled() && s.antiAlt().preventKill();
        if ((victimProtected || killerBypass || altPrevented) && victimChanged) violated.add("protected victim lost hearts");
        if ((victimProtected || killerBypass || altPrevented) && dropped > 0) violated.add("protected death dropped hearts");

        boolean killerCannotGain = pvp && (killerBypass
                || (killer.inGracePeriod() && !s.gracePeriod().gainHearts())
                || (s.heartGainCooldown().enabled() && killer.lastHeartGain() != null
                    && killer.lastHeartGain().plus(s.heartGainCooldown().duration()).isAfter(ctx.now())));
        if (killerCannotGain && gained) violated.add("killer gained despite grace/bypass/cooldown");

        if (!pvp) {
            if (o.effects(DropHearts.class).stream().anyMatch(d -> d.site() == DropSite.KILLER)) violated.add("killer drop without killer");
            if (o.has(LogAltKill.class)) violated.add("alt check without killer");
        }

        // Every unprotected heart-costing death does cost the victim.
        if (costsHearts && !victimProtected && !killerBypass && !altPrevented && !victimChanged) {
            violated.add("unprotected death had no effect on victim");
        }

        return violated;
    }
}
