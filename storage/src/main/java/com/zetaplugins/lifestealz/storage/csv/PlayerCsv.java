package com.zetaplugins.lifestealz.storage.csv;

import com.zetaplugins.lifestealz.core.Health;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The CSV format of v2: uuid, name, max health, times revived, three unused counters (crafted hearts, crafted revives
 * and kills, always 0) and the first join. Eliminated players have a ninth column that v2 doesn't know: when they
 * were eliminated.
 */
public final class PlayerCsv {
    private static final String UNUSED_COUNTERS = "0,0,0";

    private PlayerCsv() {}

    public record ParseResult(List<PlayerRecord> records, List<String> errors) {}

    public static String format(PlayerRecord r) {
        String line = String.join(",",
                r.id().toString(),
                r.name(),
                (double) r.maxHealth().points() + "",
                Integer.toString(r.timesRevived()),
                UNUSED_COUNTERS,
                Long.toString(r.firstJoin().toEpochMilli()));
        return r.isEliminationTimeKnown() ? line + "," + r.eliminatedAt().toEpochMilli() : line;
    }

    public static void write(Writer writer, PlayerRecord record) throws IOException {
        writer.write(format(record));
        writer.write('\n');
    }

    public static PlayerRecord parse(String line) {
        String[] f = line.trim().split(",", -1);
        if (f.length != 8 && f.length != 9) throw new IllegalArgumentException("expected 8 or 9 columns, got " + f.length);
        long points = Math.round(Double.parseDouble(f[2]));
        if (points < 0 || points > Integer.MAX_VALUE) throw new IllegalArgumentException("invalid maxhp " + f[2]);
        return new PlayerRecord(
                UUID.fromString(f[0]),
                f[1],
                Health.ofPoints((int) points),
                Integer.parseInt(f[3]),
                Instant.ofEpochMilli(Long.parseLong(f[7])),
                f.length == 9 ? Instant.ofEpochMilli(Long.parseLong(f[8])) : Instant.EPOCH);
    }

    /** Parses every line, collecting errors (with line numbers) instead of stopping at the first. */
    public static ParseResult readAll(BufferedReader reader) throws IOException {
        List<PlayerRecord> records = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        String line;
        int lineNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.isBlank()) continue;
            try {
                records.add(parse(line));
            } catch (RuntimeException e) {
                errors.add("line " + lineNumber + ": " + e.getMessage());
            }
        }
        return new ParseResult(records, errors);
    }
}
