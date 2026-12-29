package com.pvppractice;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Everything you can pick in the menu. Edit names and numbers here. */
public final class Options {
    public enum Kit {
        SWORD("Sword", Items.IRON_SWORD),
        DIAMOND("Diamond SMP", Items.DIAMOND_CHESTPLATE),
        NETHERITE("Netherite SMP", Items.NETHERITE_CHESTPLATE),
        MACE("Mace", Items.MACE);

        final String label;
        final Item icon;
        Kit(String label, Item icon) { this.label = label; this.icon = icon; }
    }

    public enum Style {
        // label, icon, weapon, preferred distance, strafe strength, jump crits, mace jumps
        WEMMBU("Wemmbu-style (mace)", Items.MACE, "mace", 2.6, 0.5, false, true),
        FLAMEFRAGS("FlameFrags-style (sword)", Items.DIAMOND_SWORD, "diamond_sword", 2.8, 0.9, true, false),
        MARLOW("Marlowww-style (pressure)", Items.NETHERITE_SWORD, "netherite_sword", 2.2, 0.6, true, false),
        DREAM("Dream-style (axe)", Items.DIAMOND_AXE, "diamond_axe", 2.9, 0.7, true, false);

        final String label;
        final Item icon;
        final String weapon;
        final double spacing, strafe;
        final boolean crits, mace;
        Style(String label, Item icon, String weapon, double spacing, double strafe, boolean crits, boolean mace) {
            this.label = label; this.icon = icon; this.weapon = weapon;
            this.spacing = spacing; this.strafe = strafe; this.crits = crits; this.mace = mace;
        }
    }

    public enum Difficulty {
        // label, icon, speed, reach, ticks between hits, heals, totems, base damage, knockback resistance
        EASY("Easy", Items.LIME_WOOL, 0.20, 2.7, 17, 1, 0, 1, 0.0),
        MEDIUM("Medium", Items.YELLOW_WOOL, 0.26, 2.9, 13, 3, 1, 1, 0.1),
        HARD("Hard", Items.ORANGE_WOOL, 0.30, 3.0, 11, 6, 3, 2, 0.2),
        INSANE("Insane", Items.RED_WOOL, 0.34, 3.0, 10, 10, 6, 3, 0.35);

        final String label;
        final Item icon;
        final double speed, reach;
        final int cooldown, heals, totems, damage;
        final double resist;
        Difficulty(String label, Item icon, double speed, double reach, int cooldown, int heals, int totems, int damage, double resist) {
            this.label = label; this.icon = icon; this.speed = speed; this.reach = reach;
            this.cooldown = cooldown; this.heals = heals; this.totems = totems;
            this.damage = damage; this.resist = resist;
        }
    }

    public Kit kit = Kit.DIAMOND;
    public Style style = Style.FLAMEFRAGS;
    public Difficulty difficulty = Difficulty.EASY;
    public boolean extraGapples, pearls, cobwebs;
}
