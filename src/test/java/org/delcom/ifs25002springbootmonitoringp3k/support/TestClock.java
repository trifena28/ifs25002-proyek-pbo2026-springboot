package org.delcom.ifs25002springbootmonitoringp3k.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public final class TestClock {

    public static final Instant INSTANT = Instant.parse("2026-06-01T10:00:00Z");

    private TestClock() {
    }

    public static Clock fixed() {
        return Clock.fixed(INSTANT, ZoneOffset.UTC);
    }
}
