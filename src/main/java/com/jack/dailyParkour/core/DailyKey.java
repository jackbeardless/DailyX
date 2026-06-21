package com.jack.dailyParkour.core;

import java.time.*;

public final class DailyKey {
    private DailyKey() {}

    public static LocalDate currentKeyDate(ZoneId zone, LocalTime resetTime, Instant now) {
        ZonedDateTime zdt = now.atZone(zone);
        LocalDate today = zdt.toLocalDate();
        ZonedDateTime todayReset = ZonedDateTime.of(today, resetTime, zone);
        if (zdt.isBefore(todayReset)) return today.minusDays(1);
        return today;
    }
}
