package com.jack.dailyParkour.gui;

import com.jack.dailyParkour.DailyParkourPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class DailyMenuListener implements Listener {

    private final DailyParkourPlugin plugin;

    public DailyMenuListener(DailyParkourPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean isDailyMenu(String title) {
        return title != null && title.equals(DailyMenu.title(plugin));
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getView() == null) return;

        if (!isDailyMenu(e.getView().getTitle())) return;

        e.setCancelled(true);

        if (e.getCurrentItem() == null) return;

        int slot = e.getRawSlot();

        // only handle top inventory slots
        if (slot < 0 || slot >= DailyMenu.SIZE) return;

        switch (slot) {

            case DailyMenu.SLOT_PARKOUR -> {
                p.closeInventory();

                try {
                    boolean completed = plugin.getDailyDao().hasCompleted(
                            plugin.getDailyManager().currentDateKey(),
                            com.jack.dailyParkour.core.Mode.PARKOUR,
                            p.getUniqueId().toString()
                    );

                    if (completed) {
                        p.performCommand("daily top parkour");
                    } else {
                        p.performCommand("dailyparkour join");
                    }
                } catch (Exception ex) {
                    // fallback: if DB fails for some reason, just try to join
                    p.performCommand("dailyparkour join");
                }
            }

            case DailyMenu.SLOT_DROPPER -> {
                p.closeInventory();

                try {
                    boolean completed = plugin.getDailyDao().hasCompleted(
                            plugin.getDailyManager().currentDateKey(),
                            com.jack.dailyParkour.core.Mode.DROPPER,
                            p.getUniqueId().toString()
                    );

                    if (completed) {
                        p.performCommand("daily top dropper");
                    } else {
                        p.performCommand("dailydropper join");
                    }
                } catch (Exception ex) {
                    // fallback: if DB fails for some reason, just try to join
                    p.performCommand("dailydropper join");
                }
            }

            case DailyMenu.SLOT_LEAVE -> {
                p.closeInventory();
                p.performCommand("daily leave");
            }

            case DailyMenu.SLOT_TOP_PARKOUR -> {
                p.performCommand("daily top parkour");
            }

            case DailyMenu.SLOT_TOP_DROPPER -> {
                p.performCommand("daily top dropper");
            }
        }


    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView() == null) return;
        if (!isDailyMenu(e.getView().getTitle())) return;
        e.setCancelled(true);
    }
}
