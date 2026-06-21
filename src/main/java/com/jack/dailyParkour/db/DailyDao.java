package com.jack.dailyParkour.db;

import com.jack.dailyParkour.core.Mode;
import com.jack.dailyParkour.core.LeaderboardEntry;

import java.sql.*;
import java.util.Optional;

public class DailyDao {
    private final Database db;

    public DailyDao(Database db) {
        this.db = db;
    }

    public Optional<String> getAssignedCourse(String dateKey, Mode mode, String uuid) throws SQLException {
        String sql = "SELECT course_id FROM daily_assignment WHERE date_key=? AND mode=? AND uuid=?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, dateKey);
            ps.setString(2, mode.name());
            ps.setString(3, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        }
    }



    public void setAssignedCourse(String dateKey, Mode mode, String uuid, String courseId) throws SQLException {
        String sql = "INSERT OR REPLACE INTO daily_assignment(date_key, mode, uuid, course_id) VALUES(?,?,?,?)";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, dateKey);
            ps.setString(2, mode.name());
            ps.setString(3, uuid);
            ps.setString(4, courseId);
            ps.executeUpdate();
        }
    }

    public java.util.Optional<String> getLastAssignedCourseBefore(String dateKey, Mode mode, String uuid) throws SQLException {
        String sql = """
        SELECT date_key, course_id
        FROM daily_assignment
        WHERE uuid = ?
          AND mode = ?
        ORDER BY date_key DESC
        LIMIT 10
    """;

        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid);
            ps.setString(2, mode.name());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String dk = rs.getString("date_key");  // works even if column is INTEGER
                    String courseId = rs.getString("course_id");

                    if (dk == null) continue;
                    if (!dk.equals(dateKey)) {
                        return java.util.Optional.ofNullable(courseId);
                    }
                }
            }
        }

        return java.util.Optional.empty();
    }


    public int clearToday(String dateKey, String uuid) throws SQLException {
        int total = 0;

        String sql1 = "DELETE FROM daily_completion WHERE date_key=? AND uuid=?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql1)) {
            ps.setString(1, dateKey);
            ps.setString(2, uuid);
            total += ps.executeUpdate();
        }

        String sql2 = "DELETE FROM daily_assignment WHERE date_key=? AND uuid=?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql2)) {
            ps.setString(1, dateKey);
            ps.setString(2, uuid);
            total += ps.executeUpdate();
        }

        return total;
    }

    /** Clear today's completion + assignment for one mode only. */
    public int clearTodayMode(String dateKey, Mode mode, String uuid) throws SQLException {
        int total = 0;

        String sql1 = "DELETE FROM daily_completion WHERE date_key=? AND mode=? AND uuid=?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql1)) {
            ps.setString(1, dateKey);
            ps.setString(2, mode.name());
            ps.setString(3, uuid);
            total += ps.executeUpdate();
        }

        String sql2 = "DELETE FROM daily_assignment WHERE date_key=? AND mode=? AND uuid=?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql2)) {
            ps.setString(1, dateKey);
            ps.setString(2, mode.name());
            ps.setString(3, uuid);
            total += ps.executeUpdate();
        }

        return total;
    }



    public boolean hasCompleted(String dateKey, Mode mode, String uuid) throws SQLException {
        String sql = "SELECT 1 FROM daily_completion WHERE date_key=? AND mode=? AND uuid=?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, dateKey);
            ps.setString(2, mode.name());
            ps.setString(3, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void upsertCompletion(String dateKey, Mode mode, String uuid, String courseId, long bestTimeMs, Integer attemptsUsed) throws SQLException {
        String sql = """
      INSERT OR REPLACE INTO daily_completion
      (date_key, mode, uuid, course_id, best_time_ms, attempts_used, completed_at_epoch_ms)
      VALUES(?,?,?,?,?,?,?)
    """;
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, dateKey);
            ps.setString(2, mode.name());
            ps.setString(3, uuid);
            ps.setString(4, courseId);
            ps.setLong(5, bestTimeMs);
            if (attemptsUsed == null) ps.setNull(6, Types.INTEGER); else ps.setInt(6, attemptsUsed);
            ps.setLong(7, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }
    public java.util.List<LeaderboardEntry> getTop(String dateKey, Mode mode, int limit) throws SQLException {

        String sql = """
        SELECT uuid, course_id, best_time_ms, attempts_used
        FROM daily_completion
        WHERE date_key = ?
          AND mode = ?
        ORDER BY best_time_ms ASC
        LIMIT ?
    """;

        java.util.List<LeaderboardEntry> list = new java.util.ArrayList<>();

        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, dateKey);
            ps.setString(2, mode.name());
            ps.setInt(3, limit);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new LeaderboardEntry(
                            rs.getString("uuid"),
                            rs.getString("course_id"),
                            rs.getLong("best_time_ms"),
                            (Integer) rs.getObject("attempts_used")
                    ));
                }
            }
        }
        return list;
    }

}
