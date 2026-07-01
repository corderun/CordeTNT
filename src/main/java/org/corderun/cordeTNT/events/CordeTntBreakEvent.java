package org.corderun.cordeTNT.events;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class CordeTntBreakEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final String type;
    private final Location location;

    public CordeTntBreakEvent(Player player, String type, Location location) {
        this.player = player;
        this.type = type;
        this.location = location;
    }

    public Player getPlayer() {
        return player;
    }

    public String getType() {
        return type;
    }

    public Location getLocation() {
        return location;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList(){
        return handlers;
    }

}
