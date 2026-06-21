package com.jack.dailyParkour.core;

import com.jack.dailyParkour.db.DailyDao;

import java.sql.SQLException;
import java.time.*;
import java.util.Random;

public class DailyManager {
    private final ZoneId zoneId;
    private final LocalTime resetTime;
    private final CourseManager courseManager;
    private final DailyDao dao;
    private final Random rng = new Random();


    public java.time.ZoneId getZoneId() {
        return this.zoneId;
    }

    public java.time.LocalTime getResetTime() {
        return this.resetTime;
    }

    public DailyManager(ZoneId zoneId, LocalTime resetTime, CourseManager courseManager, DailyDao dao) {
        this.zoneId = zoneId;
        this.resetTime = resetTime;
        this.courseManager = courseManager;
        this.dao = dao;
    }

    public String currentDateKey() {
        LocalDate d = DailyKey.currentKeyDate(zoneId, resetTime, Instant.now());
        return d.toString();
    }

    public java.time.Duration timeUntilNextReset() {
        java.time.ZonedDateTime now = java.time.ZonedDateTime.now(zoneId);

        java.time.ZonedDateTime next = now.with(resetTime);
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }

        return java.time.Duration.between(now, next);
    }


    public Course getOrAssignCourse(String dateKey, Mode mode, String uuid) throws SQLException {
        // If already assigned today, return it (stable across relogs/restarts)
        var existing = dao.getAssignedCourse(dateKey, mode, uuid);
        if (existing.isPresent()) {
            Course c = courseManager.get(existing.get());
            if (c != null) return c;
        }

        // All courses for this mode
        java.util.List<Course> all = courseManager.listCourses(mode);
        if (all.isEmpty()) return null;

        // Avoid repeating yesterday's assignment if possible
        String last = dao.getLastAssignedCourseBefore(dateKey, mode, uuid).orElse(null);

        java.util.List<Course> pool = new java.util.ArrayList<>();
        if (last != null) {
            for (Course c : all) {
                if (!c.id().equalsIgnoreCase(last)) pool.add(c);
            }
        }

        if (pool.isEmpty()) pool = all; // only 1 course exists or no history

        Course picked = pool.get(rng.nextInt(pool.size()));

        dao.setAssignedCourse(dateKey, mode, uuid, picked.id());
        return picked;
    }

}
