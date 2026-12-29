package com.pvppractice;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/** One practice session: lobby, arena, kits and the current fight. */
public final class Session {
    static final int X = 10000, Y = 150, Z = 10000, R = 16, LOBBY_Z = Z + 60;

    public static final Options options = new Options();
    static UUID playerId;
    static Mob bot;
    static BotBrain brain;
    private static int buildDelay, countdown;
    private static boolean fighting;
    private static double backX, backY, backZ;
    private static String backMode;

    static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static void run(ServerPlayer p, String command) {
        run(p.level().getServer(), command.replace("@p", p.getScoreboardName()));
    }

    static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), false);
    }

    public static void enter(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        if (p.level() != server.overworld()) {
            say(p, "Run /pvp from the Overworld.");
            return;
        }
        if (playerId != null) {
            if (playerId.equals(p.getUUID())) Menu.open(p);
            else say(p, "Someone else is practising.");
            return;
        }
        playerId = p.getUUID();
        backX = p.getX(); backY = p.getY(); backZ = p.getZ();
        backMode = p.gameMode.getGameModeForPlayer().getName();
        run(server, "difficulty normal");
        run(server, "forceload add " + (X - R) + " " + (Z - R) + " " + (X + R) + " " + (LOBBY_Z + 11));
        buildDelay = 40; // give the chunks time to load
        say(p, "Building the lobby...");
    }

    public static void toLobby(ServerPlayer p) {
        removeBot(p.level().getServer());
        heal(p);
        run(p, "clear @p");
        run(p, "gamemode adventure @p");
        run(p, "tp @p " + X + ".5 " + (Y + 1) + " " + LOBBY_Z + ".5 0 0");
        Lobby.arrived();
        run(p, "give @p minecraft:nether_star[custom_name=\"Practice Menu\"]");
        say(p, "Walk onto pads to choose, then stand on START FIGHT. The star opens a menu too.");
    }

    private static void heal(ServerPlayer p) {
        run(p, "effect clear @p");
        run(p, "effect give @p minecraft:instant_health 1 10 true");
        run(p, "effect give @p minecraft:saturation 1 10 true");
        p.clearFire();
    }

    private static void clearArena(MinecraftServer server) {
        run(server, "fill " + (X - R + 1) + " " + (Y + 1) + " " + (Z - R + 1) + " " + (X + R - 1) + " " + (Y + 20) + " " + (Z + R - 1) + " minecraft:air");
    }

    public static void startFight(ServerPlayer p) {
        if (!p.getUUID().equals(playerId)) return;
        MinecraftServer server = p.level().getServer();
        removeBot(server);
        clearArena(server);
        heal(p);
        run(p, "gamemode survival @p");
        giveKit(p);
        run(p, "tp @p " + X + " " + (Y + 1) + " " + (Z - 8) + " 0 0");
        spawnBot(server);
        if (bot == null) {
            say(p, "The bot failed to spawn. Check the game log.");
            return;
        }
        brain = new BotBrain(options.style, options.difficulty);
        countdown = 60;
        fighting = true;
        say(p, "Fight! " + options.style.label + " on " + options.difficulty.label);
    }

    private static void slot(ServerPlayer p, String slot, String item) {
        run(p, "item replace entity @p " + slot + " with minecraft:" + item);
    }

    private static void give(ServerPlayer p, String item) {
        run(p, "give @p minecraft:" + item);
    }

    private static void giveKit(ServerPlayer p) {
        run(p, "clear @p");
        Options.Kit kit = options.kit;
        String mat = (kit == Options.Kit.NETHERITE || kit == Options.Kit.MACE) ? "netherite"
                : kit == Options.Kit.DIAMOND ? "diamond" : "iron";
        String prot = kit == Options.Kit.SWORD ? "" : "[enchantments={protection:4,unbreaking:3}]";
        slot(p, "armor.head", mat + "_helmet" + prot);
        slot(p, "armor.chest", mat + "_chestplate" + prot);
        slot(p, "armor.legs", mat + "_leggings" + prot);
        slot(p, "armor.feet", mat + "_boots" + prot);

        if (kit == Options.Kit.SWORD) {
            give(p, "iron_sword");
            return;
        }
        give(p, mat + "_sword[enchantments={sharpness:5,unbreaking:3}]");
        give(p, mat + "_axe[enchantments={sharpness:5,unbreaking:3}]");
        if (kit == Options.Kit.MACE) {
            give(p, "mace[enchantments={density:5,wind_burst:1}]");
            give(p, "mace[enchantments={breach:4}]");
            give(p, "wind_charge 64");
        }
        slot(p, "weapon.offhand", "shield");
        give(p, "golden_apple " + (options.extraGapples ? 64 : 16));
        for (int i = 0; i < 6; i++)
            give(p, "splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}]");
        if (kit != Options.Kit.DIAMOND) give(p, "totem_of_undying");
        if (options.pearls) give(p, "ender_pearl 16");
        if (options.cobwebs) give(p, "cobweb 32");
    }

    private static String worn(String item) {
        return "{id:\"minecraft:" + item + "\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:protection\":4}}}";
    }

    private static void spawnBot(MinecraftServer server) {
        String mat = options.kit == Options.Kit.SWORD ? "iron"
                : options.kit == Options.Kit.DIAMOND ? "diamond" : "netherite";
        String weapon = options.kit == Options.Kit.SWORD ? "iron_sword" : options.style.weapon;
        String offhand = options.difficulty.totems > 0
                ? ",offhand:{id:\"minecraft:totem_of_undying\",count:1}" : "";
        run(server, String.format(Locale.ROOT,
                "summon minecraft:husk %d %d %d {Tags:[\"pvpbot\"],CustomName:\"%s\",CustomNameVisible:1b,PersistenceRequired:1b,"
                + "IsBaby:0b,CanPickUpLoot:0b,"
                + "equipment:{mainhand:{id:\"minecraft:%s\",count:1},head:%s,chest:%s,legs:%s,feet:%s%s},"
                + "drop_chances:{mainhand:0f,offhand:0f,head:0f,chest:0f,legs:0f,feet:0f},"
                + "attributes:[{id:\"minecraft:max_health\",base:20},{id:\"minecraft:attack_damage\",base:%d},{id:\"minecraft:knockback_resistance\",base:%s},"
                + "{id:\"minecraft:fall_damage_multiplier\",base:0},{id:\"minecraft:spawn_reinforcements\",base:0}],Health:20f}",
                X, Y + 1, Z + 8, options.style.label, weapon,
                worn(mat + "_helmet"), worn(mat + "_chestplate"), worn(mat + "_leggings"), worn(mat + "_boots"), offhand,
                options.difficulty.damage, options.difficulty.resist));
        for (Entity e : server.overworld().getAllEntities()) {
            if (e instanceof Mob m && e.getTags().contains("pvpbot") && m.isAlive()) {
                bot = m;
                bot.removeAllGoals(goal -> true); // BotBrain controls it instead
                return;
            }
        }
    }

    private static void removeBot(MinecraftServer server) {
        fighting = false;
        if (bot != null) bot.discard();
        run(server, "kill @e[type=minecraft:husk,tag=pvpbot]");
        bot = null;
        brain = null;
    }

    public static void leave(ServerPlayer p) {
        if (!p.getUUID().equals(playerId)) return;
        MinecraftServer server = p.level().getServer();
        removeBot(server);
        run(p, "clear @p");
        run(p, "gamemode " + backMode + " @p");
        run(p, String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f", backX, backY, backZ));
        run(server, "forceload remove " + (X - R) + " " + (Z - R) + " " + (X + R) + " " + (LOBBY_Z + 11));
        reset();
    }

    static void reset() {
        playerId = null;
        bot = null;
        brain = null;
        buildDelay = 0;
        fighting = false;
    }

    public static void tick(MinecraftServer server) {
        if (playerId == null) return;
        ServerPlayer p = server.getPlayerList().getPlayer(playerId);
        if (p == null) { // player disconnected
            removeBot(server);
            reset();
            return;
        }
        if (buildDelay > 0) {
            if (--buildDelay == 0) {
                Lobby.build(server);
                toLobby(p);
            }
            return;
        }
        if (!fighting || bot == null) {
            Lobby.tick(p);
            return;
        }
        if (!bot.isAlive()) {
            say(p, "You won!");
            bot = null;
            toLobby(p);
            return;
        }
        if (countdown > 0) {
            if (countdown % 20 == 0) p.displayClientMessage(Component.literal("Starting in " + countdown / 20), true);
            countdown--;
            return;
        }
        brain.tick(server, bot, p);
    }
}
