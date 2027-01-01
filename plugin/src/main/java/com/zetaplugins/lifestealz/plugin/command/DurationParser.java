package com.zetaplugins.lifestealz.plugin.command;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads durations such as {@code 1d12h}, {@code 90m} or {@code 300} (seconds). */
public final class DurationParser {
    /** The limited length rules out overflows. */
    private static final Pattern FORMAT = Pattern.compile(
            "(?:(\\d{1,6})d)?(?:(\\d{1,6})h)?(?:(\\d{1,6})m)?(?:(\\d{1,9})s?)?");

    private DurationParser() {}

    /** @return empty if it is invalid or zero */
    public static Optional<Duration> parse(String text) {
        Matcher matcher = FORMAT.matcher(text.toLowerCase(Locale.ROOT));
        if (!matcher.matches()) return Optional.empty();
        Duration duration = Duration.ofDays(number(matcher, 1)).plusHours(number(matcher, 2))
                .plusMinutes(number(matcher, 3)).plusSeconds(number(matcher, 4));
        return duration.isZero() ? Optional.empty() : Optional.of(duration);
    }

    private static long number(Matcher matcher, int group) {
        return matcher.group(group) == null ? 0 : Long.parseLong(matcher.group(group));
    }
}
