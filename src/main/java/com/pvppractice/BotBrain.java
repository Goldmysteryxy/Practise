package com.pvppractice;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The bot's fighting logic, run 20 times a second. */
public class BotBrain {
    private final Options.Style style;
    private final Options.Difficulty diff;
    private int attackTimer, strafeTimer, healTimer, maceTimer = 60;
    private int side = 1, heals, totems;
    private boolean diving;
    private int retreat;
    private double lastX, lastZ, velX, velZ;
    private boolean seen;

    BotBrain(Options.Style style, Options.Difficulty diff) {
        this.style = style;
        this.diff = diff;
        this.heals = diff.heals;
        this.totems = diff.totems - 1; // one is already in its hand
    }

    void tick(MinecraftServer server, Mob bot, ServerPlayer target) {
        attackTimer--; strafeTimer--; healTimer--; maceTimer--;

        // Track how you're moving so the bot can aim ahead of you
        if (seen) {
            velX = velX * 0.5 + (target.getX() - lastX) * 0.5;
            velZ = velZ * 0.5 + (target.getZ() - lastZ) * 0.5;
        }
        lastX = target.getX(); lastZ = target.getZ(); seen = true;
        double lead = diff.ordinal() * (diving ? 2.0 : 0.8);
        double dx = target.getX() + velX * lead - bot.getX();
        double dz = target.getZ() + velZ * lead - bot.getZ();
        retreat--;
        double flat = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        bot.setYRot(yaw);
        bot.setYHeadRot(yaw);
        bot.setYBodyRot(yaw);

        // Re-equip a totem after one pops
        if (totems > 0 && bot.getOffhandItem().isEmpty()) {
            totems--;
            Session.run(server, "item replace entity " + bot.getStringUUID() + " weapon.offhand with minecraft:totem_of_undying");
        }
        // Limited healing, like eating a golden apple
        if (bot.getHealth() < 9 && heals > 0 && healTimer <= 0) {
            heals--;
            healTimer = 100;
            bot.setHealth(Math.min(bot.getMaxHealth(), bot.getHealth() + 8));
        }

        if (strafeTimer <= 0) {
            side = -side;
            strafeTimer = 10 + ThreadLocalRandom.current().nextInt(20);
        }

        // Mace bot: leap up, then drop onto you
        if (bot.getMainHandItem().is(Items.MACE) && maceTimer <= 0 && bot.onGround() && flat < 9) {
            bot.setDeltaMovement(dx / flat * 0.25, 1.05 + diff.speed, dz / flat * 0.25);
            diving = true;
            maceTimer = 60 + diff.cooldown * 3;
            return;
        }

        Vec3 v = bot.getDeltaMovement();
        if (diving) {
            double pull = Math.min(diff.speed * 1.4, flat * 0.2);
            bot.setDeltaMovement(dx / flat * pull, v.y, dz / flat * pull);
            if (bot.onGround() && maceTimer < 50 + diff.cooldown * 3) diving = false;
        } else if (bot.hurtTime == 0) { // don't cancel knockback
            double forward = retreat > 0 ? -0.5 : flat > style.spacing ? 1 : flat < style.spacing - 0.8 ? -0.6 : 0;
            double strafe = flat < 6 ? style.strafe * side : 0;
            double mx = dx / flat * forward - dz / flat * strafe;
            double mz = dz / flat * forward + dx / flat * strafe;
            double len = Math.max(1, Math.sqrt(mx * mx + mz * mz));
            double speed = diff.speed * (bot.onGround() ? 1.0 : 0.8);
            double up = v.y;
            if (bot.onGround() && style.crits && attackTimer == 6 && flat < 4) up = 0.42;
            bot.setDeltaMovement(mx / len * speed, up, mz / len * speed);
        }

        boolean falling = !bot.onGround() && bot.getDeltaMovement().y < 0;
        double reach = diving ? diff.reach + 0.5 : diff.reach;
        if (attackTimer <= 0 && (!diving || falling)
                && target.getBoundingBox().distanceToSqr(bot.getEyePosition()) <= reach * reach && bot.hasLineOfSight(target)) {
            bot.swing(InteractionHand.MAIN_HAND);
            bot.doHurtTarget(bot.level() instanceof net.minecraft.server.level.ServerLevel s ? s : server.overworld(), target);
            attackTimer = diff.cooldown;
            // Sprint-reset: extra knockback, then a short step back to keep the combo
            if (diff.ordinal() >= 2) {
                target.knockback(diff == Options.Difficulty.INSANE ? 0.5 : 0.3,
                        bot.getX() - target.getX(), bot.getZ() - target.getZ());
                target.hurtMarked = true;
                retreat = 3;
            }
            // Axe bot knocks your shield down
            if (bot.getMainHandItem().is(Items.DIAMOND_AXE) && target.isBlocking()) {
                target.getCooldowns().addCooldown(target.getUseItem(), 100);
                target.stopUsingItem();
            }
            diving = false;
        }
    }
}
