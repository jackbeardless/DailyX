package com.jack.dailyParkour.core;
import org.bukkit.Location;

public class Session {
    public final Mode mode;
    public final Course course;
    public final long startEpochMs;

    public int checkpointIndex = -1;
    public int attemptsUsed = 0;

    public Session(Mode mode, Course course) {
        this.mode = mode;
        this.course = course;
        this.startEpochMs = System.currentTimeMillis();
    }

    public int maxDropperAttempts(int defaultAttempts) {
        if (mode != Mode.DROPPER) return Integer.MAX_VALUE;
        return (course.dropperAttempts() != null) ? course.dropperAttempts() : defaultAttempts;
    }

    public Location respawnLocation() {
        if (mode == Mode.PARKOUR && checkpointIndex >= 0 && checkpointIndex < course.checkpoints().size()) {
            return course.checkpoints().get(checkpointIndex);
        }
        return course.start();
    }
}
