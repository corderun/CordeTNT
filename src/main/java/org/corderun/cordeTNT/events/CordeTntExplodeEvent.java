package org.corderun.cordeTNT.events;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class CordeTntExplodeEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final String type;
    private final Location center;
    private final int radius;
    private final List<Block> blockList;
    private final boolean breakObsidian;

    public CordeTntExplodeEvent(String type, Location center, int radius, List<Block> blockList, boolean breakObsidian) {
        this.type = type;
        this.center = center;
        this.radius = radius;
        this.blockList = blockList;
        this.breakObsidian = breakObsidian;
    }

    public String getType() {
        return type;
    }

    public boolean canBreakObsidian() {
        return breakObsidian;
    }

    public Location getCenter() {
        return center;
    }

    public Integer getRadius() {
        return radius;
    }

    public List<Block> getBlockList() {
        return blockList;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList(){
        return handlers;
    }

}
