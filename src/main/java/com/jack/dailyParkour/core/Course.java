package com.jack.dailyParkour.core;

import org.bukkit.Location;
import java.util.List;

public record Course(
        String id,
        Mode mode,
        String worldName,
        Location start,
        List<Location> checkpoints,
        Location finish,
        Integer dropperAttempts,
        List<String> seasons,
        Integer parkourFailY,
        Integer dropperFinishY
) {}
