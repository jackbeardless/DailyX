package com.jack.dailyParkour.core;

import org.bukkit.GameMode;
import org.bukkit.inventory.ItemStack;

public class InventoryState {
    public final ItemStack[] contents;
    public final ItemStack[] armor;
    public final ItemStack offhand;
    public final int heldSlot;
    public final GameMode gamemode;

    public InventoryState(ItemStack[] contents, ItemStack[] armor, ItemStack offhand, int heldSlot, GameMode gamemode) {
        this.contents = contents;
        this.armor = armor;
        this.offhand = offhand;
        this.heldSlot = heldSlot;
        this.gamemode = gamemode;
    }
}
