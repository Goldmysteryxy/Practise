package com.pvppractice;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;

public class PvpPractice implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
            dispatcher.register(Commands.literal("pvp")
                .executes(ctx -> {
                    Session.enter(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("lobby").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (p.getUUID().equals(Session.playerId)) Session.toLobby(p);
                    return 1;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    Session.leave(ctx.getSource().getPlayerOrException());
                    return 1;
                }))));

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayer p && p.getUUID().equals(Session.playerId)
                    && p.getItemInHand(hand).is(Items.NETHER_STAR)) {
                Menu.open(p);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // Losing a round sends you to the lobby instead of the death screen
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer p) || !p.getUUID().equals(Session.playerId)) return true;
            if (p.getMainHandItem().is(Items.TOTEM_OF_UNDYING) || p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return true;
            p.setHealth(p.getMaxHealth());
            Session.say(p, "You lost. Try again!");
            Session.toLobby(p);
            return false;
        });

        ServerTickEvents.END_SERVER_TICK.register(Session::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Session.reset());
    }
}
