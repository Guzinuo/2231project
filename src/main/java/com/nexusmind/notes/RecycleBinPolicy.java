package com.nexusmind.notes;

import java.time.Duration;
import java.time.Instant;

/** Absolute 30 x 24-hour retention, independent of time zone and DST. */
public final class RecycleBinPolicy {
    public static final Duration RETENTION = Duration.ofDays(30);
    private RecycleBinPolicy() {}
    public static Instant expiresAt(Instant deletedAt) {
        return deletedAt.plus(RETENTION);
    }
    public static boolean isExpired(Instant expiresAt, Instant now) {
        return !now.isBefore(expiresAt);
    }
    public static long daysRemaining(Instant expiresAt, Instant now) {
        if (isExpired(expiresAt, now)) return 0;
        Duration remaining = Duration.between(now, expiresAt);
        long days = remaining.toDays();
        return remaining.minusDays(days).isZero() ? days : days + 1;
    }
}
