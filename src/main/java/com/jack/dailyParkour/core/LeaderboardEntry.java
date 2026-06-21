package com.jack.dailyParkour.core;

public class LeaderboardEntry {
    public final String uuid;
    public final String courseId;
    public final long timeMs;
    public final Integer attempts;

    public LeaderboardEntry(String uuid, String courseId, long timeMs, Integer attempts) {
        this.uuid = uuid;
        this.courseId = courseId;
        this.timeMs = timeMs;
        this.attempts = attempts;
    }
}
