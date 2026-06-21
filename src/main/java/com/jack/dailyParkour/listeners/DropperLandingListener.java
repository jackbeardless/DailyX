package com.jack.dailyParkour.listeners;

import com.jack.dailyParkour.core.Mode;
import com.jack.dailyParkour.core.Session;
import com.jack.dailyParkour.core.SessionManager;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DropperLandingListener implements Listener {

    private final SessionManager sessionManager;
    private final PlateListener plateListener;
    private final FailListener failListener;

    // Block-position key of the last fail per player.
    // Cleared when the player returns to/above startY so the next genuine
    // landing at the same block is always detected.
    private final Map<UUID, String> lastFailPos = new HashMap<>();

    public DropperLandingListener(SessionManager sessionManager, PlateListener plateListener, FailListener failListener) {
        this.sessionManager = sessionManager;
        this.plateListener = plateListener;
        this.failListener = failListener;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (e.getTo() == null) return;

        Player p = e.getPlayer();
        Session s = sessionManager.get(p);
        if (s == null || s.mode != Mode.DROPPER) return;

        Location to = e.getTo();
        Block feet = to.getBlock();
        Block head = to.clone().add(0, 1, 0).getBlock();

        // ── WIN: player is inside water ──────────────────────────────────────
        // If finishY is set on the course, only count water at or below that Y.
        // Without finishY the old behaviour is preserved (any water = win).
        if (feet.isLiquid() || head.isLiquid()) {
            Integer finishY = s.course.dropperFinishY();
            if (finishY == null || to.getBlockY() <= finishY) {
                lastFailPos.remove(p.getUniqueId());
                plateListener.forceComplete(p);
            }
            return;
        }

        // Use block-Y with a 1-block buffer so that walking on parts of the
        // start structure that sit one block lower than the exact spawn point
        // doesn't immediately count as a fail.  The player must drop at least
        // 2 full blocks below the start block before the fail zone is active.
        int startBlockY = s.course.start().getBlockY();

        if (to.getBlockY() >= startBlockY - 1) {
            lastFailPos.remove(p.getUniqueId());
            return;
        }

        // Skip micro-movements that haven't left the current block
        if (e.getFrom().getBlockX() == to.getBlockX()
                && e.getFrom().getBlockY() == to.getBlockY()
                && e.getFrom().getBlockZ() == to.getBlockZ()) return;

        // ── FAIL: solid block contact below startY ───────────────────────────
        Block below = to.clone().add(0, -0.5, 0).getBlock();
        boolean hitSolid = (!feet.isPassable() && !feet.isLiquid())
                || (!below.isPassable() && !below.isLiquid());

        if (!hitSolid) return;

        // Position-based dedup: prevents the same landing event from firing
        // multiple times while the player is still at that block.
        // The entry is cleared above when they return to startY, so a second
        // fall that lands at the same block is always counted correctly.
        String posKey = to.getBlockX() + "," + to.getBlockY() + "," + to.getBlockZ();
        if (posKey.equals(lastFailPos.get(p.getUniqueId()))) return;
        lastFailPos.put(p.getUniqueId(), posKey);

        failListener.forceFail(p, "§cMissed the water!");
    }

    public void removePlayer(Player p) {
        lastFailPos.remove(p.getUniqueId());
    }
}
