package com.zetaplugins.lifestealz.plugin.webhook;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Map;

/** The message sent to Discord. */
record DiscordEmbed(String title, String description, String color) {
    /**
     * @param template may use Discord markdown
     * @param names    placeholder to player name
     */
    static DiscordEmbed of(String title, String template, String color, Map<String, String> names) {
        String description = template;
        for (Map.Entry<String, String> name : names.entrySet()) {
            description = description.replace(name.getKey(), escapeMarkdown(name.getValue()));
        }
        return new DiscordEmbed(title, description, color);
    }

    String toJson() {
        JsonObject embed = new JsonObject();
        embed.addProperty("title", title);
        embed.addProperty("description", description);
        try {
            embed.addProperty("color", Integer.parseInt(color.replace("#", ""), 16));
        } catch (NumberFormatException ignored) {
            // Discord uses its default color
        }
        JsonArray embeds = new JsonArray();
        embeds.add(embed);
        JsonObject body = new JsonObject();
        body.add("embeds", embeds);
        return body.toString();
    }

    /** Player names often contain underscores, which would make them italic. */
    private static String escapeMarkdown(String text) {
        return text.replaceAll("([\\\\*_~`|])", "\\\\$1");
    }
}
