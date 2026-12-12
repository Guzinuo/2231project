package com.nexusmind.notes;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class RecycleBinPolicyTest {
    private final Instant start = Instant.parse("2026-12-10T12:00:00Z");
    private final Instant expiry = RecycleBinPolicy.expiresAt(start);

    @Test void exactlyThirtyDays() { assertEquals(start.plus(Duration.ofDays(30)), expiry); }
    @Test void oneNanosecondBeforeExpiry() { assertFalse(RecycleBinPolicy.isExpired(expiry, expiry.minusNanos(1))); }
    @Test void atExpiry() { assertTrue(RecycleBinPolicy.isExpired(expiry, expiry)); }
    @Test void afterExpiry() { assertTrue(RecycleBinPolicy.isExpired(expiry, expiry.plusSeconds(1))); }
    @Test void remainingDaysRoundUp() {
        assertEquals(30, RecycleBinPolicy.daysRemaining(expiry, start));
        assertEquals(29, RecycleBinPolicy.daysRemaining(expiry, start.plus(Duration.ofDays(1))));
        assertEquals(1, RecycleBinPolicy.daysRemaining(expiry, expiry.minusSeconds(1)));
        assertEquals(0, RecycleBinPolicy.daysRemaining(expiry, expiry));
    }
}
