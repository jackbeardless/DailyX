package com.jack.dailyParkour.admin;

import com.jack.dailyParkour.core.Mode;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;

public class CourseEditorSession {
    public Integer parkourFailY = null;
    public Integer dropperFinishY = null;
    public final Mode mode;
    public final String id;

    public Location start;
    public Location finish;
    public Integer dropperAttempts;

    public final List<Location> checkpoints = new ArrayList<>();

    public CourseEditorSession(Mode mode, String id) {
        this.mode = mode;
        this.id = id;
    }
}
