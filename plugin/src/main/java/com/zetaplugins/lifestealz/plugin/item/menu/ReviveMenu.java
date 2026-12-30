package com.zetaplugins.lifestealz.plugin.item.menu;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.zetaplugins.lifestealz.core.player.PlayerRecord;
import com.zetaplugins.lifestealz.plugin.message.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Lets a player choose who to revive. */
public final class ReviveMenu extends Menu {
    private static final int PER_PAGE = 45;
    private static final int BACK_SLOT = 46;
    private static final int CLOSE_SLOT = 49;
    private static final int NEXT_SLOT = 52;

    private final Messages messages;
    private final List<PlayerRecord> eliminated;
    private final BiConsumer<Player, PlayerRecord> onSelect;
    private int page;

    public ReviveMenu(Messages messages, List<PlayerRecord> eliminated, BiConsumer<Player, PlayerRecord> onSelect) {
        super(6, messages.component("reviveTitle", Map.of()));
        this.messages = messages;
        this.eliminated = eliminated;
        this.onSelect = onSelect;
        render();
    }

    private void render() {
        getInventory().clear();
        int first = page * PER_PAGE;
        for (int i = first; i < Math.min(first + PER_PAGE, eliminated.size()); i++) {
            getInventory().setItem(i - first, head(eliminated.get(i)));
        }
        for (int slot = PER_PAGE; slot < getInventory().getSize(); slot++) getInventory().setItem(slot, filler());
        if (page > 0) {
            getInventory().setItem(BACK_SLOT, button(Material.ARROW, messages.component("backBtn", Map.of()), "back"));
        }
        if (hasNextPage()) {
            getInventory().setItem(NEXT_SLOT, button(Material.ARROW, messages.component("nextBtn", Map.of()), "next"));
        }
        getInventory().setItem(CLOSE_SLOT, button(Material.BARRIER, messages.component("closeBtn", Map.of()), "close"));
    }

    private boolean hasNextPage() {
        return (page + 1) * PER_PAGE < eliminated.size();
    }

    @Override
    protected void onClick(Player player, int slot) {
        if (slot < PER_PAGE) {
            int index = page * PER_PAGE + slot;
            if (index < eliminated.size()) onSelect.accept(player, eliminated.get(index));
        } else if (slot == CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == BACK_SLOT && page > 0) {
            page--;
            render();
        } else if (slot == NEXT_SLOT && hasNextPage()) {
            page++;
            render();
        }
    }

    private ItemStack head(PlayerRecord player) {
        boolean bedrock = isBedrock(player.id());
        List<Component> lore = new ArrayList<>();
        lore.add(messages.component("revivePlayerDesc", Map.of()));
        lore.add(plain(player.id().toString(), NamedTextColor.DARK_GRAY));
        if (bedrock) lore.add(plain("Bedrock Edition", NamedTextColor.DARK_GRAY));

        ItemStack head = new ItemStack(bedrock ? Material.SKELETON_SKULL : Material.PLAYER_HEAD);
        head.editMeta(meta -> {
            meta.displayName(plain(player.name(), NamedTextColor.LIGHT_PURPLE));
            meta.lore(lore);
            if (!bedrock) ((SkullMeta) meta).setPlayerProfile(profile(player));
        });
        return head;
    }

    private static PlayerProfile profile(PlayerRecord player) {
        boolean validName = player.name().matches("[A-Za-z0-9_]{1,16}");
        return validName ? Bukkit.createProfile(player.id(), player.name()) : Bukkit.createProfile(player.id());
    }

    /** Floodgate derives the ids of Bedrock players from their Xbox id, leaving the first half empty. */
    private static boolean isBedrock(UUID id) {
        return id.getMostSignificantBits() == 0;
    }

    private static Component plain(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }
}
