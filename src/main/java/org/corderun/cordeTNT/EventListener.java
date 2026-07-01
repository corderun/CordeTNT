package org.corderun.cordeTNT;

import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.data.type.TNT;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.corderun.cordeTNT.events.CordeTntBreakEvent;
import org.corderun.cordeTNT.events.CordeTntExplodeEvent;
import org.corderun.cordeTNT.events.CordeTntPlaceEvent;
import org.corderun.cordeTNT.events.CordeTntPrimeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class EventListener implements Listener {

    private final CordeTNT plugin;

    public EventListener(CordeTNT plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlaceTNT(BlockPlaceEvent e) {
        if(e.isCancelled()) return;
        ItemStack item = e.getItemInHand();
        if(!item.hasItemMeta()) return;
        String id = item.getItemMeta().getPersistentDataContainer().get(plugin.getTntKey(), PersistentDataType.STRING);
        if (id == null) return;
        String path = "tnt-settings." + id;
        int limit = plugin.getConfig().getInt(path + ".limit", -1);
        if(limit <= 0) {
            e.getBlockPlaced().setMetadata("cordetnt_type",
                    new FixedMetadataValue(plugin, id));
            return;
        }

        Chunk chunk = e.getBlock().getChunk();
        int count = countTntInChunk(chunk, id);
        if(count >= limit) {
            e.getPlayer().sendMessage("Вы не можете больше ставить динамитов данного типа в этом чанке.");
            e.setCancelled(true);
            return;
        }

        e.getBlockPlaced().setMetadata("cordetnt_type",
                new FixedMetadataValue(plugin, id));

        plugin.getServer().getPluginManager().callEvent(new CordeTntPlaceEvent(e.getPlayer(), id, e.getBlock().getLocation()));
    }

    @EventHandler
    public void onBreakTNT(BlockBreakEvent e){
        Block block = e.getBlock();
        if(e.isCancelled()) return;

        if(!block.hasMetadata("cordetnt_type")) return;
        String id = block.getMetadata("cordetnt_type").get(0).asString();

        e.setDropItems(false);
        block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), plugin.createTNT(id));
        block.removeMetadata("cordetnt_type", plugin);

        plugin.getServer().getPluginManager().callEvent(new CordeTntBreakEvent(e.getPlayer(), id, block.getLocation()));
    }

    @EventHandler
    public void onPrime(TNTPrimeEvent e) {

        if(!e.getBlock().hasMetadata("cordetnt_type")) return;
        if(e.isCancelled()) return;

        String id = e.getBlock().getMetadata("cordetnt_type").get(0).asString();
        String path = "tnt-settings." + id;

        int radius = plugin.getConfig().getInt(path + ".radius");
        boolean breakObsidian = plugin.getConfig().getBoolean(path + ".obsidian");
        boolean breakLiquid = plugin.getConfig().getBoolean(path + ".liquid");
        int cooldown = plugin.getConfig().getInt(path + ".cooldown") * 20;

        e.setCancelled(true);
        e.getBlock().setType(Material.AIR);
        e.getBlock().removeMetadata("cordetnt_type", plugin);

        TNTPrimed tnt = (TNTPrimed) e.getBlock().getWorld().spawnEntity(
                e.getBlock().getLocation().add(0.5, 0, 0.5),
                EntityType.TNT
        );

        plugin.getServer().getPluginManager().callEvent(new CordeTntPrimeEvent(id, e.getBlock().getLocation(), cooldown));

        plugin.getHolograms().createHologram(tnt, plugin.getConfig().getString(path + ".name"), cooldown / 20);
        tnt.getWorld().playSound(tnt.getLocation(), Sound.ENTITY_TNT_PRIMED, 2.0f, 1.0f);

        tnt.setFuseTicks(cooldown);
        tnt.setYield(0);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            explodeSphere(tnt.getLocation(), radius, tnt, breakObsidian, breakLiquid, id);
            tnt.getWorld().playSound(tnt.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 1.0f);
            plugin.getHolograms().removeHologram(tnt.getUniqueId());
            tnt.remove();
        }, cooldown);
    }

    @EventHandler
    public void onDispense(BlockDispenseEvent e) {
        Block block = e.getBlock();
        if (block.getType() != Material.DISPENSER) return;
        if (plugin.cannons.contains(block.getLocation().toBlockLocation())) return;

        ItemStack item = e.getItem();
        String id = null;

        if (item.hasItemMeta()) {
            id = item.getItemMeta().getPersistentDataContainer()
                    .get(plugin.getTntKey(), PersistentDataType.STRING);
        }
        if (id == null) return;

        e.setItem(new ItemStack(Material.AIR));

        Block finalBlock = block;
        final String finalId = id;

        Bukkit.getScheduler().runTask(plugin, () -> {
            Dispenser dispenser = (Dispenser) finalBlock.getState();
            dispenser.getInventory().removeItem(item.asOne());

            Directional directional = (Directional) finalBlock.getBlockData();
            Vector direction = directional.getFacing().getDirection();

            Location spawnLoc = finalBlock.getLocation()
                    .add(0.5, 0.5, 0.5)
                    .add(direction.clone().multiply(1));

            TNTPrimed tnt = (TNTPrimed) finalBlock.getWorld().spawnEntity(
                    spawnLoc,
                    EntityType.TNT
            );

            tnt.setMetadata("cordetnt_type", new FixedMetadataValue(plugin, finalId));

            String path = "tnt-settings." + finalId;
            int radius = plugin.getConfig().getInt(path + ".radius");
            boolean breakObsidian = plugin.getConfig().getBoolean(path + ".obsidian");
            boolean breakLiquid = plugin.getConfig().getBoolean(path + ".liquid");
            int cooldown = plugin.getConfig().getInt(path + ".cooldown") * 20;

            plugin.getHolograms().createHologram(
                    tnt,
                    plugin.getConfig().getString(path + ".name"),
                    cooldown / 20
            );

            tnt.setFuseTicks(cooldown);
            tnt.setYield(0);
            tnt.getWorld().playSound(tnt.getLocation(), Sound.ENTITY_TNT_PRIMED, 2.0f, 1.0f);

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                explodeSphere(tnt.getLocation(), radius, tnt, breakObsidian, breakLiquid, finalId);
                tnt.getWorld().playSound(tnt.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 1.0f);
                plugin.getHolograms().removeHologram(tnt.getUniqueId());
                tnt.remove();
            }, cooldown);
        });
    }

    @EventHandler
    public void onPistonExtend(BlockPistonExtendEvent e) {
        List<Block> blocks = e.getBlocks();
        for(int i = blocks.size() - 1; i >= 0; i--) {
            Block block = blocks.get(i);
            if(!block.hasMetadata("cordetnt_type")) continue;
            String id = block.getMetadata("cordetnt_type").get(0).asString();
            Block newBlock = block.getRelative(e.getDirection());

            Bukkit.getScheduler().runTask(plugin, () ->
                    newBlock.setMetadata("cordetnt_type", new FixedMetadataValue(plugin, id)));
            block.removeMetadata("cordetnt_type", plugin);
        }
    }

    @EventHandler
    public void onPistonRetract(BlockPistonRetractEvent e) {
        if(!e.isSticky()) return;
        for(Block block : e.getBlocks()) {
            if(!block.hasMetadata("cordetnt_type")) continue;
            String id = block.getMetadata("cordetnt_type").get(0).asString();
            Block newBlock = block.getRelative(e.getDirection());

            Bukkit.getScheduler().runTask(plugin, () ->
                    newBlock.setMetadata("cordetnt_type", new FixedMetadataValue(plugin, id)));
            block.removeMetadata("cordetnt_type", plugin);
        }
    }

    private void explodeSphere(Location center, int radius, Entity tnt,
                               boolean breakObsidian, boolean breakLiquid, String id) {
        World world = center.getWorld();

        if(!breakLiquid &&
                (center.getBlock().isLiquid() || isWaterlogged(center.getBlock()))) {
            return;
        }

        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        List<Block> blocks = new ArrayList<>();

        for(int x = -radius; x <= radius; x++) {
            for(int y = -radius; y <= radius; y++) {
                for(int z = -radius; z <= radius; z++) {
                    if(x * x + y * y + z * z > radius * radius) continue;

                    Block block = world.getBlockAt(cx + x, cy + y, cz + z);
                    Material type = block.getType();
                    boolean isCustom = block.hasMetadata("cordetnt_type");

                    if(isCustom){
                        TNTPrimeEvent primeEvent = new TNTPrimeEvent(
                                block,
                                TNTPrimeEvent.PrimeCause.EXPLOSION,
                                tnt,
                                null
                        );
                        Bukkit.getPluginManager().callEvent(primeEvent);

                        if (!primeEvent.isCancelled()) {
                            block.setType(Material.AIR);
                        }
                        continue;
                    }
                    if(type == Material.TNT){
                        block.setType(Material.AIR);
                        block.getWorld().spawn(block.getLocation().add(0.5, 0.5, 0.5), TNTPrimed.class);
                        continue;
                    }

                    if(type == Material.WATER) continue;
                    if(type == Material.AIR) continue;
                    if(isHardUnbreakable(type)) continue;
                    if((!breakObsidian) && (isObsidianBlocks(type))) continue;
                    if(isBlocked(center, block.getLocation(), breakObsidian)) continue;

                    blocks.add(block);
                }
            }
        }

        for (Entity entity : world.getNearbyEntities(center, radius, radius, radius)) {

            if(entity.equals(tnt)) continue;
            double distance = entity.getLocation().distance(center);
            if(distance > radius) continue;
            if(isBlocked(center, entity.getLocation(), breakObsidian)) continue;

            double exposure = 1.0 - (distance / radius);
            double damage = exposure * exposure * 60.0;

            if(entity instanceof LivingEntity living) {
                living.damage(damage, tnt);
            }

            Vector knockback = entity.getLocation().toVector()
                    .subtract(center.toVector())
                    .normalize()
                    .multiply(exposure * 2);
            entity.setVelocity(entity.getVelocity().add(knockback));
        }

        EntityExplodeEvent event = new EntityExplodeEvent(
                tnt,
                center,
                blocks,
                4.0F,
                ExplosionResult.DESTROY
        );

        Bukkit.getPluginManager().callEvent(event);

        for(Block block : event.blockList()) {
            for(ItemStack drop : block.getDrops()) {
                world.dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), drop);
            }
            if(block.getState() instanceof org.bukkit.block.Container container) {
                if(block.getState() instanceof ShulkerBox) {
                    block.setType(Material.AIR);
                    continue;
                }
                container.getInventory().forEach(item -> {
                    if(item != null) {
                        world.dropItemNaturally(block.getLocation(), item.clone());
                    }
                });
                container.getInventory().clear();
            }
            block.setType(Material.AIR);
        }

        plugin.getServer().getPluginManager().callEvent(new CordeTntExplodeEvent(id, center, radius, blocks, breakObsidian));
    }

    private boolean isWaterlogged(Block block) {
        if(block.getBlockData() instanceof Waterlogged waterlogged) {
            return waterlogged.isWaterlogged();
        }
        return false;
    }

    private boolean isHardUnbreakable(Material type) {
        return type == Material.BEDROCK ||
                type == Material.END_PORTAL_FRAME ||
                type == Material.END_PORTAL ||
                type == Material.REINFORCED_DEEPSLATE;
    }

    private boolean isObsidianBlocks(Material type){
        return type == Material.OBSIDIAN ||
                type == Material.CRYING_OBSIDIAN ||
                type == Material.ANCIENT_DEBRIS ||
                type == Material.NETHERITE_BLOCK ||
                type == Material.ENDER_CHEST ||
                type == Material.RESPAWN_ANCHOR;
    }

    private boolean isBlocked(Location from, Location to,
                              boolean breakObsidian) {
        Vector dir = to.toVector().subtract(from.toVector()).normalize();
        double distance = from.distance(to);
        for(double d = 1.0; d < distance; d += 0.5) {
            Location check = from.clone().add(dir.clone().multiply(d));
            Block block = check.getBlock();
            Material type = block.getType();
            if(block.getLocation().equals(from.getBlock().getLocation())) continue;
            if(isHardUnbreakable(type)) return true;
            if(!breakObsidian && (isObsidianBlocks(type))) return true;
        }

        return false;
    }

    private int countTntInChunk(Chunk chunk, String id) {
        int count = 0;
        for(BlockState state : chunk.getTileEntities()) {
            if(state.getBlock().hasMetadata("cordetnt_type")) {
                String storedId = state.getBlock().getMetadata("cordetnt_type").get(0).asString();
                if (storedId.equals(id)) {
                    count++;
                }
            }
        }
        int minX = chunk.getX() << 4;
        int minZ = chunk.getZ() << 4;
        World world = chunk.getWorld();
        for(int x = 0; x < 16; x++) {
            for(int z = 0; z < 16; z++) {
                for(int y = world.getMinHeight(); y < world.getMaxHeight(); y++) {
                    Block block = world.getBlockAt(minX + x, y, minZ + z);
                    if(!block.hasMetadata("cordetnt_type")) continue;
                    String storedId = block.getMetadata("cordetnt_type").get(0).asString();
                    if(storedId.equals(id)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    // Тнт пушка
    @EventHandler
    public void onPlaceCannon(BlockPlaceEvent e) {
        ItemStack item = e.getItemInHand();
        if(!item.hasItemMeta()) return;
        String id = item.getItemMeta().getPersistentDataContainer()
                .get(new NamespacedKey(plugin, "cannon"), PersistentDataType.STRING);

        if(id == null) return;
        e.getBlockPlaced().setMetadata("tnt_cannon",
                new FixedMetadataValue(plugin, id));
        plugin.cannons.add(e.getBlockPlaced().getLocation().toBlockLocation());
    }

    @EventHandler
    public void onBreakCannon(BlockBreakEvent e){
        Block block = e.getBlock();
        if(block.getType() != Material.DISPENSER) return;
        if (!plugin.cannons.contains(block.getLocation().toBlockLocation())) return;

        e.setDropItems(false);
        Dispenser dispenser = (Dispenser) block.getState();
        Inventory inv = dispenser.getInventory();
        for(ItemStack item : inv){
            if(item == null) continue;
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), item);
        }
        block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), plugin.createCannon());
        plugin.cannons.remove(block.getLocation().toBlockLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityExplode(EntityExplodeEvent e) {
        if(e.getEntity().getType() == EntityType.WIND_CHARGE || e.getEntity().getType() == EntityType.BREEZE_WIND_CHARGE) return;
        if (e.blockList().isEmpty()) return;

        Iterator<Block> iterator = e.blockList().iterator();

        while (iterator.hasNext()) {
            Block block = iterator.next();

            if(plugin.cannons.contains(block.getLocation().toBlockLocation())){
                iterator.remove();
                block.setType(Material.AIR);
                block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), plugin.createCannon());
                plugin.cannons.remove(block.getLocation().toBlockLocation());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockExplode(BlockExplodeEvent e) {
        if (e.blockList().isEmpty()) return;

        Iterator<Block> iterator = e.blockList().iterator();

        while (iterator.hasNext()) {
            Block block = iterator.next();

            if(plugin.cannons.contains(block.getLocation().toBlockLocation())){
                iterator.remove();
                block.setType(Material.AIR);
                block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), plugin.createCannon());
                plugin.cannons.remove(block.getLocation().toBlockLocation());
            }
        }
    }

    @EventHandler
    public void onCannonUse(BlockDispenseEvent e) {
        Block block = e.getBlock();
        if (block.getType() != Material.DISPENSER) return;
        if (!plugin.cannons.contains(block.getLocation().toBlockLocation())) return;

        ItemStack item = e.getItem();

        String id = null;

        if (item.hasItemMeta()) {
            id = item.getItemMeta().getPersistentDataContainer()
                    .get(plugin.getTntKey(), PersistentDataType.STRING);
        }

        if (item.getType() == Material.TNT && id == null) {
            id = "vanilla";
        }

        if (id == null) return;

        e.setItem(new ItemStack(Material.AIR));

        Block finalBlock = block;
        String finalId = id;

        Bukkit.getScheduler().runTask(plugin, () -> {
            Dispenser dispenser = (Dispenser) finalBlock.getState();
            dispenser.getInventory().removeItem(item.asOne());

            shootTNT(finalBlock, finalId);
        });
    }

    private void shootTNT(Block block, String id) {
        Directional directional = (Directional) block.getBlockData();
        Vector direction = directional.getFacing().getDirection().normalize();
        Location spawnLoc = block.getLocation().add(0.5, 0.5, 0.5)
                .add(direction.clone().multiply(0.7));
        TNTPrimed tnt = (TNTPrimed) block.getWorld()
                .spawnEntity(spawnLoc, EntityType.TNT);

        tnt.setFuseTicks(Integer.MAX_VALUE);
        tnt.setVelocity(new Vector(0, 0, 0));
        tnt.setGravity(false);
        tnt.setMetadata("cordetnt_type",
                new FixedMetadataValue(plugin, id));

        if (!id.equals("vanilla")) {
            String path = "tnt-settings." + id;
            int radius = plugin.getConfig().getInt(path + ".radius");
            boolean obsidian = plugin.getConfig().getBoolean(path + ".obsidian");
            boolean liquid = plugin.getConfig().getBoolean(path + ".liquid");

            plugin.getHolograms().createHologram(
                    tnt,
                    plugin.getConfig().getString(path + ".name"),
                    5
            );
            startMovingTNT(tnt, direction, () -> {
                explodeCustom(tnt, id, radius, obsidian, liquid);
            });

            return;
        }
        startMovingTNT(tnt, direction, () -> {
            tnt.getWorld().createExplosion(tnt.getLocation(), 4F);
            tnt.remove();
        });
    }

    private void startMovingTNT(TNTPrimed tnt, Vector direction, Runnable onExplode) {
        double speed = 1.0;
        int maxDistance = 100;

        new BukkitRunnable() {
            double traveled = 0;
            @Override
            public void run() {
                if (tnt.isDead() || !tnt.isValid()) {
                    cancel();
                    return;
                }

                Location next = tnt.getLocation()
                        .add(direction.clone().multiply(speed));

                if (next.getBlock().getType() != Material.AIR && next.getBlock().getType() != Material.WATER) {
                    onExplode.run();
                    cancel();
                    return;
                }
                traveled += speed;
                if (traveled >= maxDistance) {
                    onExplode.run();
                    cancel();
                    return;
                }
                tnt.teleport(next);
            }

        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void explodeCustom(TNTPrimed tnt,
                               String id,
                               int radius,
                               boolean breakObsidian,
                               boolean breakLiquid) {

        explodeSphere(
                tnt.getLocation(),
                radius,
                tnt,
                breakObsidian,
                breakLiquid,
                id
        );
        tnt.getWorld().playSound(
                tnt.getLocation(),
                Sound.ENTITY_GENERIC_EXPLODE,
                2.0f,
                1.0f
        );
        plugin.getHolograms().removeHologram(tnt.getUniqueId());
        tnt.remove();
    }

}