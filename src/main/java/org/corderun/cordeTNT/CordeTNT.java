package org.corderun.cordeTNT;

import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.corderun.cordeTNT.commands.AdminCommand;
import org.corderun.cordeTNT.utils.HexColors;
import org.corderun.cordeTNT.utils.Holograms;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public final class CordeTNT extends JavaPlugin {

    private NamespacedKey tntKey;
    private Holograms holograms;

    private File cannonsFile;
    private FileConfiguration cannonsConfig;
    public final Set<Location> cannons = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        createCannonsFile();
        loadCannons();

        tntKey = new NamespacedKey(this, "cordetnt_type");
        this.holograms = new Holograms(this);

        getCommand("cordetnt").setExecutor(new AdminCommand(this));
        getServer().getPluginManager().registerEvents(new EventListener(this), this);

        unregisterRecipes();
        registerRecipes();
    }

    @Override
    public void onDisable(){
        saveCannons();
        unregisterRecipes();
    }

    public NamespacedKey getTntKey() {
        return tntKey;
    }

    public Holograms getHolograms(){
        return holograms;
    }

    public ItemStack createTNT(String id) {

        if(!getConfig().contains("tnt-settings." + id)) return null;

        String path = "tnt-settings." + id;

        Material material = Material.valueOf(getConfig().getString(path + ".material"));
        String name = getConfig().getString(path + ".name");

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(HexColors.translate(name));

        if(getConfig().contains(path + ".lore")) {
            List<String> lore = getConfig().getStringList(path + ".lore");
            meta.setLore(lore.stream()
                    .map(this::color)
                    .collect(Collectors.toList()));
        }

        meta.getPersistentDataContainer().set(tntKey, PersistentDataType.STRING, id);

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createCannon() {
        String path = "tnt-cannon";
        Material material = Material.valueOf(getConfig().getString(path + ".material"));
        String name = getConfig().getString(path + ".name");

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(HexColors.translate(name));

        if (getConfig().contains(path + ".lore")) {
            meta.setLore(getConfig().getStringList(path + ".lore")
                    .stream().map(this::color).toList());
        }

        meta.getPersistentDataContainer().set(
                new NamespacedKey(this, "cannon"),
                PersistentDataType.STRING,
                "tnt-cannon"
        );

        item.setItemMeta(meta);
        return item;
    }

    private void createCannonsFile() {
        cannonsFile = new File(getDataFolder(), "cannons.yml");

        if (!cannonsFile.exists()) {
            try {
                getDataFolder().mkdirs();
                cannonsFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        cannonsConfig = YamlConfiguration.loadConfiguration(cannonsFile);
    }

    public void loadCannons() {
        cannons.clear();

        List<String> list = cannonsConfig.getStringList("cannons");

        for (String s : list) {
            Location loc = deserializeLocation(s);
            if (loc != null) {
                cannons.add(loc);
            }
        }
    }

    public void saveCannons() {
        List<String> list = new ArrayList<>();

        for (Location loc : cannons) {
            list.add(serializeLocation(loc));
        }
        cannonsConfig.set("cannons", list);

        try {
            cannonsConfig.save(cannonsFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private String serializeLocation(Location loc) {
        return loc.getWorld().getName() + ";" +
                loc.getBlockX() + ";" +
                loc.getBlockY() + ";" +
                loc.getBlockZ();
    }

    private Location deserializeLocation(String s) {
        try {
            String[] parts = s.split(";");

            World world = Bukkit.getWorld(parts[0]);
            if (world == null) return null;

            int x = Integer.parseInt(parts[1]);
            int y = Integer.parseInt(parts[2]);
            int z = Integer.parseInt(parts[3]);

            return new Location(world, x, y, z);
        } catch (Exception e) {
            return null;
        }
    }

    public void registerRecipes() {
        ConfigurationSection section = getConfig().getConfigurationSection("tnt-settings");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            String path = "tnt-settings." + id + ".craft";
            if (!getConfig().getBoolean(path + ".enabled")) continue;
            List<String> shape = getConfig().getStringList(path + ".shape");
            ConfigurationSection ing = getConfig().getConfigurationSection(path + ".ingredients");
            ShapedRecipe recipe = new ShapedRecipe(
                    new NamespacedKey(this, "tnt_" + id),
                    createTNT(id)
            );
            recipe.shape(shape.toArray(new String[0]));
            for (String key : ing.getKeys(false)) {
                char c = key.charAt(0);
                String value = ing.getString(key);

                recipe.setIngredient(c, parseChoice(value));
            }
            getServer().addRecipe(recipe);
        }
    }

    public void unregisterRecipes() {
        ConfigurationSection section = getConfig().getConfigurationSection("tnt-settings");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            NamespacedKey key = new NamespacedKey(this, "tnt_" + id);
            getServer().removeRecipe(key);
        }
    }

    private RecipeChoice parseChoice(String input) {
        if (input.startsWith("CUSTOM-")) {
            String id = input.replace("CUSTOM-", "");
            ItemStack item = createTNT(id);
            return new RecipeChoice.ExactChoice(item);
        }

        Material mat = Material.valueOf(input);
        return new RecipeChoice.MaterialChoice(mat);
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}