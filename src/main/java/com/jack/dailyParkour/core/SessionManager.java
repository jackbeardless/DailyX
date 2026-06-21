package com.jack.dailyParkour.core;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SessionManager {
    private final Map<UUID, Session> sessions = new HashMap<>();

    public Session get(Player p) {
        return sessions.get(p.getUniqueId());
    }

    public boolean has(Player p) {
        return sessions.containsKey(p.getUniqueId());
    }

    public void start(Player p, Session s) {
        sessions.put(p.getUniqueId(), s);
    }

    public void end(Player p) {
        sessions.remove(p.getUniqueId());
    }
}
