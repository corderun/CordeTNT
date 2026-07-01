package org.corderun.cordeTNT.events;

import org.bukkit.Location;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class CordeTntPrimeEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final String type;
    private final Location location;
    private final int timer;

    public CordeTntPrimeEvent(String type, Location location, int timer) {
        this.type = type;
        this.location = location;
        this.timer = timer;
    }

    public String getType() {
        return type;
    }

    public Location getLocation() {
        return location;
    }

    public Integer getTimer() {
        return timer;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList(){
        return handlers;
    }

}
