package com.jack.dailyParkour.db;

public final class Tables {
    private Tables() {}

    public static final String SQL_ASSIGNMENTS = """
    CREATE TABLE IF NOT EXISTS daily_assignment (
      date_key TEXT NOT NULL,
      mode TEXT NOT NULL,
      uuid TEXT NOT NULL,
      course_id TEXT NOT NULL,
      PRIMARY KEY (date_key, mode, uuid)
    );
  """;

    public static final String SQL_COMPLETIONS = """
    CREATE TABLE IF NOT EXISTS daily_completion (
      date_key TEXT NOT NULL,
      mode TEXT NOT NULL,
      uuid TEXT NOT NULL,
      course_id TEXT NOT NULL,
      best_time_ms INTEGER,
      attempts_used INTEGER,
      completed_at_epoch_ms INTEGER NOT NULL,
      PRIMARY KEY (date_key, mode, uuid)
    );
  """;
}
