package org.corderun.cordeTNT.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.corderun.cordeTNT.CordeTNT;
import org.jetbrains.annotations.NotNull;

public class AdminCommand implements CommandExecutor {

    private final CordeTNT plugin;

    public AdminCommand(CordeTNT plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if(!sender.hasPermission("cordetnt.admin")) {
            sender.sendMessage("Нет прав");
            return true;
        }
        if(args.length == 0){
            sender.sendMessage("/cordetnt give");
            sender.sendMessage("/cordetnt reload");
            return true;
        }
        if(args[0].equalsIgnoreCase("reload")){
            plugin.reloadConfig();
            sender.sendMessage("Успешно перезагружен!");
            return true;
        }

        if(args.length < 3) {
            sender.sendMessage("Использование: /cordetnt give <Ник> <Название> <Количество>");
            return true;
        }

        if(!args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("Использование: /cordetnt give <Ник> <Название> <Количество>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if(target == null) {
            sender.sendMessage("Игрок не найден");
            return true;
        }

        String id = args[2];

        if(id.equalsIgnoreCase("cannon")){
            target.getInventory().addItem(plugin.createCannon());
            sender.sendMessage("Вы выдали TNT пушку игроку " + target.getName());
            return true;
        }
        if(!plugin.getConfig().contains("tnt-settings." + id)) {
            sender.sendMessage("TNT с таким названием не существует");
            return true;
        }

        int amount = 1;
        if(args.length >= 4) {
            try{
                amount = Integer.parseInt(args[3]);
            }catch (NumberFormatException ignored) {
                sender.sendMessage("Количество должно быть числом");
                return true;
            }
        }

        var item = plugin.createTNT(id);
        if(item == null) {
            sender.sendMessage("Ошибка создания TNT");
            return true;
        }

        item.setAmount(amount);
        target.getInventory().addItem(item);

        sender.sendMessage("Вы выдали " + amount + " TNT типа " + id + " игроку " + target.getName());
        return true;
    }
}