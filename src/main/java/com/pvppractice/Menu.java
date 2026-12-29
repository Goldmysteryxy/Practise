package com.pvppractice;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A chest screen used as the lobby menu. Items can't be taken out. */
public class Menu extends ChestMenu {
    private final SimpleContainer box;

    private Menu(int id, Inventory inv, SimpleContainer box) {
        super(MenuType.GENERIC_9x4, id, inv, box, 4);
        this.box = box;
        draw();
    }

    public static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new Menu(id, inv, new SimpleContainer(36)),
                Component.literal("PvP Practice")));
    }

    private void put(int slot, Item item, String name, boolean selected) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal((selected ? "[SELECTED] " : "") + name));
        if (selected) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        box.setItem(slot, stack);
    }

    private void draw() {
        Options o = Session.options;
        for (Options.Kit k : Options.Kit.values())
            put(1 + k.ordinal() * 2, k.icon, "Kit: " + k.label, o.kit == k);
        for (Options.Style s : Options.Style.values())
            put(10 + s.ordinal() * 2, s.icon, "Bot: " + s.label, o.style == s);
        for (Options.Difficulty d : Options.Difficulty.values())
            put(19 + d.ordinal() * 2, d.icon, d.label, o.difficulty == d);
        put(28, Items.GOLDEN_APPLE, "Extra golden apples", o.extraGapples);
        put(30, Items.ENDER_PEARL, "Ender pearls", o.pearls);
        put(32, Items.COBWEB, "Cobwebs", o.cobwebs);
        put(34, Items.EMERALD_BLOCK, "START FIGHT", false);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        Options o = Session.options;
        for (Options.Kit k : Options.Kit.values())
            if (slot == 1 + k.ordinal() * 2) o.kit = k;
        for (Options.Style s : Options.Style.values())
            if (slot == 10 + s.ordinal() * 2) o.style = s;
        for (Options.Difficulty d : Options.Difficulty.values())
            if (slot == 19 + d.ordinal() * 2) o.difficulty = d;
        if (slot == 28) o.extraGapples = !o.extraGapples;
        if (slot == 30) o.pearls = !o.pearls;
        if (slot == 32) o.cobwebs = !o.cobwebs;
        draw();
        sendAllDataToRemote();
        if (slot == 34 && player instanceof ServerPlayer sp) {
            sp.closeContainer();
            Session.startFight(sp);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
