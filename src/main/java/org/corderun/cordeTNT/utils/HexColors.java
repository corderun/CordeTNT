package org.corderun.cordeTNT.utils;

import org.bukkit.ChatColor;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class HexColors {

    private static final Pattern HEX_PATTERN = Pattern.compile("&?#[a-fA-F\\d]{6}");

    public static String translate(String message) {
        if (message == null) {
            return "";
        }

        Matcher matcher = HEX_PATTERN.matcher(message);
        while (matcher.find()) {
            final String hexCode = message.substring(matcher.start(), matcher.end());
            String cleanHexCode = hexCode;

            if (hexCode.startsWith("&#")) {
                cleanHexCode = hexCode.substring(1);
            }

            final String replaceSharp = cleanHexCode.replace('#', 'x');
            final char[] ch = replaceSharp.toCharArray();
            final StringBuilder builder = new StringBuilder();
            for (final char c : ch) {
                builder.append("&").append(c);
            }
            message = message.replace(hexCode, builder.toString());
            matcher = HEX_PATTERN.matcher(message);
        }

        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public static List<String> translate(List<String> messages) {
        return messages == null ? List.of() : messages.stream().map(HexColors::translate).collect(Collectors.toList());
    }
}