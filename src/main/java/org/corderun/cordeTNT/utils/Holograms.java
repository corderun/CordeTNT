package org.corderun.cordeTNT.utils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.scheduler.BukkitTask;
import org.corderun.cordeTNT.CordeTNT;

import java.util.*;

public class Holograms {
    CordeTNT plugin;

    private final Map<UUID, List<ArmorStand>> holograms = new HashMap<>();
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();

    public Holograms(CordeTNT plugin) {
        this.plugin = plugin;
    }

    public void createHologram(Entity tnt, String name, int seconds) {
        Location base = tnt.getLocation().clone().add(0, 1.5, 0);
        ArmorStand title = spawnLine(base.clone(), HexColors.translate(name));
        ArmorStand timer = spawnLine(base.clone().subtract(0, 0.3, 0), "§fВзрыв через: §a" + seconds);
        holograms.put(tnt.getUniqueId(), Arrays.asList(title, timer));
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            int ticks = 0;
            int timeLeft = seconds;
            Location lastLoc = null;
            @Override
            public void run() {
                if (!tnt.isValid() || tnt.isDead()) {
                    removeHologram(tnt.getUniqueId());
                    return;
                }
                Location newLoc = tnt.getLocation().clone().add(0, 1.5, 0);
                if (lastLoc == null || lastLoc.distanceSquared(newLoc) > 0.001) {
                    title.teleport(newLoc);
                    timer.teleport(newLoc.clone().subtract(0, 0.3, 0));
                    lastLoc = newLoc;
                }

                if (ticks % 20 == 0) {
                    if (timeLeft <= 0) {
                        removeHologram(tnt.getUniqueId());
                        return;
                    }
                    timer.setCustomName("§fВзрыв через: §a" + timeLeft);
                    timeLeft--;
                }
                ticks++;
            }
        }, 0L, 1L);
        tasks.put(tnt.getUniqueId(), task);
    }

    private ArmorStand spawnLine(Location loc, String text) {
        ArmorStand stand = (ArmorStand) loc.getWorld()
                .spawnEntity(loc, EntityType.ARMOR_STAND);

        stand.setCustomName(text);
        stand.setCustomNameVisible(true);
        stand.setGravity(false);
        stand.setVisible(false);
        stand.setInvulnerable(true);
        stand.setCollidable(false);
        stand.setSilent(true);
        stand.setMarker(true);
        stand.setAI(false);
        stand.setCanPickupItems(false);

        return stand;
    }

    public void removeHologram(UUID uuid) {

        if (holograms.containsKey(uuid)) {
            holograms.get(uuid).forEach(Entity::remove);
            holograms.remove(uuid);
        }

        if (tasks.containsKey(uuid)) {
            tasks.get(uuid).cancel();
            tasks.remove(uuid);
        }
    }
}