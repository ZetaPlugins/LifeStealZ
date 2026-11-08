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

public final class PlayerCsv {
    private PlayerCsv() {}

    public record ParseResult(List<PlayerRecord> records, List<String> errors) {}

    public static String format(PlayerRecord r) {
        return String.join(",",
                r.id().toString(),
                r.name(),
                (double) r.maxHealth().points() + "",
                Integer.toString(r.timesRevived()),
                Integer.toString(r.craftedHearts()),
                Integer.toString(r.craftedRevives()),
                Integer.toString(r.kills()),
                Long.toString(r.firstJoin().toEpochMilli()));
    }

    public static void write(Writer writer, PlayerRecord record) throws IOException {
        writer.write(format(record));
        writer.write('\n');
    }

    public static PlayerRecord parse(String line) {
        String[] f = line.trim().split(",", -1);
        if (f.length != 8) throw new IllegalArgumentException("expected 8 columns, got " + f.length);
        long points = Math.round(Double.parseDouble(f[2]));
        if (points < 0 || points > Integer.MAX_VALUE) throw new IllegalArgumentException("invalid maxhp " + f[2]);
        return new PlayerRecord(
                UUID.fromString(f[0]),
                f[1],
                Health.ofPoints((int) points),
                Integer.parseInt(f[3]),
                Integer.parseInt(f[4]),
                Integer.parseInt(f[5]),
                Integer.parseInt(f[6]),
                Instant.ofEpochMilli(Long.parseLong(f[7])));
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
