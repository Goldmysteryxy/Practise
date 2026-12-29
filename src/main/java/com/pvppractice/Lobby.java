package com.pvppractice;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Builds the lobby and arena. In the lobby you choose things by walking onto pads. */
public final class Lobby {
    private record Pad(int dx, int dz, String block, String label, Runnable action) {}
    private static final List<Pad> PADS = new ArrayList<>();
    private static Pad last;

    static {
        Options o = Session.options;
        String[] kitBlocks = {"white_concrete", "light_blue_concrete", "black_concrete", "purple_concrete"};
        for (Options.Kit k : Options.Kit.values())
            PADS.add(new Pad(-6 + k.ordinal() * 4, 3, kitBlocks[k.ordinal()], "Kit: " + k.label, () -> o.kit = k));
        for (Options.Style s : Options.Style.values())
            PADS.add(new Pad(-6 + s.ordinal() * 4, 6, "polished_blackstone", s.label, () -> o.style = s));
        String[] diffBlocks = {"lime_concrete", "yellow_concrete", "orange_concrete", "red_concrete"};
        for (Options.Difficulty d : Options.Difficulty.values())
            PADS.add(new Pad(-6 + d.ordinal() * 4, -3, diffBlocks[d.ordinal()], d.label, () -> o.difficulty = d));
        PADS.add(new Pad(-4, -6, "gold_block", "Toggle extra gapples", () -> o.extraGapples = !o.extraGapples));
        PADS.add(new Pad(0, -6, "prismarine", "Toggle ender pearls", () -> o.pearls = !o.pearls));
        PADS.add(new Pad(4, -6, "iron_block", "Toggle cobwebs", () -> o.cobwebs = !o.cobwebs));
        PADS.add(new Pad(0, 9, "emerald_block", "START FIGHT", null));
    }

    private static void fill(MinecraftServer s, int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        Session.run(s, String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:%s", x1, y1, z1, x2, y2, z2, block));
    }

    /** Floor, low stone wall, invisible barrier above, lanterns in the corners and middle. */
    private static void room(MinecraftServer s, int cx, int cz, int r, int height, String floor) {
        int y = Session.Y;
        fill(s, cx - r, y, cz - r, cx + r, y, cz + r, floor);
        for (int side : new int[] {-r, r}) {
            fill(s, cx + side, y, cz - r, cx + side, y + 3, cz + r, "stone_bricks");
            fill(s, cx - r, y, cz + side, cx + r, y + 3, cz + side, "stone_bricks");
            fill(s, cx + side, y + 4, cz - r, cx + side, y + height, cz + r, "barrier");
            fill(s, cx - r, y + 4, cz + side, cx + r, y + height, cz + side, "barrier");
        }
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++)
                fill(s, cx + a * (r - 1), y, cz + b * (r - 1), cx + a * (r - 1), y, cz + b * (r - 1), "sea_lantern");
    }

    static void build(MinecraftServer s) {
        int x = Session.X, y = Session.Y, z = Session.Z, lz = Session.LOBBY_Z;
        room(s, x, z, Session.R, 20, "polished_andesite_slab");
        room(s, x, lz, 11, 8, "smooth_stone_slab");
        Session.run(s, "kill @e[type=minecraft:armor_stand,tag=pvplabel]");
        for (Pad p : PADS) {
            fill(s, x + p.dx, y, lz + p.dz, x + p.dx, y, lz + p.dz, p.block);
            Session.run(s, String.format(Locale.ROOT,
                    "summon minecraft:armor_stand %.1f %d %.1f {Tags:[\"pvplabel\"],Invisible:1b,Marker:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"%s\"}",
                    x + p.dx + 0.5, y + 2, lz + p.dz + 0.5, p.label));
        }
    }

    static void arrived() {
        last = null;
    }

    /** Called every tick while the player is not fighting. */
    static void tick(ServerPlayer player) {
        Pad on = null;
        var below = player.blockPosition().below();
        for (Pad p : PADS)
            if (below.getX() == Session.X + p.dx && below.getY() == Session.Y && below.getZ() == Session.LOBBY_Z + p.dz)
                on = p;
        if (on == last) return;
        last = on;
        if (on == null) return;
        if (on.action == null) {
            Session.startFight(player);
            return;
        }
        on.action.run();
        Options o = Session.options;
        player.displayClientMessage(Component.literal(o.kit.label + " | " + o.style.label + " | " + o.difficulty.label
                + (o.extraGapples ? " | +gapples" : "") + (o.pearls ? " | pearls" : "") + (o.cobwebs ? " | cobwebs" : "")), true);
    }
}
