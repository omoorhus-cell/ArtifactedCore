package org.tekkabyte.artifactedCore.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextStyles {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern HEX_PATTERN = Pattern.compile("(?i)&\\#([0-9a-f]{6})");
    private static final Map<Character, String> COLOR_TAGS = Map.ofEntries(
            Map.entry('0', "<black>"),
            Map.entry('1', "<dark_blue>"),
            Map.entry('2', "<dark_green>"),
            Map.entry('3', "<dark_aqua>"),
            Map.entry('4', "<dark_red>"),
            Map.entry('5', "<dark_purple>"),
            Map.entry('6', "<gold>"),
            Map.entry('7', "<gray>"),
            Map.entry('8', "<dark_gray>"),
            Map.entry('9', "<blue>"),
            Map.entry('a', "<green>"),
            Map.entry('b', "<aqua>"),
            Map.entry('c', "<red>"),
            Map.entry('d', "<light_purple>"),
            Map.entry('e', "<yellow>"),
            Map.entry('f', "<white>"),
            Map.entry('k', "<obfuscated>"),
            Map.entry('l', "<bold>"),
            Map.entry('m', "<strikethrough>"),
            Map.entry('n', "<underlined>"),
            Map.entry('o', "<italic>"),
            Map.entry('r', "<reset>")
    );

    private TextStyles() {}

    public static Component component(String input) {
        return MM.deserialize(toMiniMessage(input)).decoration(TextDecoration.ITALIC, false);
    }

    public static String plainText(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return PlainTextComponentSerializer.plainText().serialize(component(input));
    }

    public static String toMiniMessage(String input) {
        if (input == null || input.isEmpty()) return "";

        Matcher matcher = HEX_PATTERN.matcher(input);
        String withHex = matcher.replaceAll("<#$1>");

        StringBuilder out = new StringBuilder(withHex.length() + 16);
        for (int i = 0; i < withHex.length(); i++) {
            char c = withHex.charAt(i);
            if (c == '&' && i + 1 < withHex.length()) {
                char code = Character.toLowerCase(withHex.charAt(i + 1));
                String tag = COLOR_TAGS.get(code);
                if (tag != null) {
                    out.append(tag);
                    i++;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }
}
