package com.amir.trade;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * /trade gui | trader | all | give <item> | resetbody
 * /ep get | add <n> | set <n>
 */
public final class TradeCommands {
    private TradeCommands() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("trade")
                    .then(Commands.literal("gui").executes(c -> {
                        TradeMenu.open(c.getSource().getPlayerOrException());
                        return 1;
                    }))
                    .then(Commands.literal("trader").executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        TraderNpc.summon(p.level(), p);
                        return 1;
                    }))
                    .then(Commands.literal("all").executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        for (Item i : ModItems.ALL) if (i != ModItems.CHAT_MESSAGE) p.getInventory().add(new ItemStack(i));
                        return 1;
                    }))
                    .then(Commands.literal("resetbody").executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        ModAttachments.setArms(p, 0);
                        Trades.applyArms(p);
                        p.setHealth(p.getMaxHealth());
                        return 1;
                    }))
                    .then(Commands.literal("give").then(Commands.argument("item", StringArgumentType.word()).executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        String name = StringArgumentType.getString(c, "item");
                        for (Item i : ModItems.ALL) {
                            if (BuiltInRegistries.ITEM.getKey(i).getPath().equals(name)) {
                                p.getInventory().add(new ItemStack(i));
                                return 1;
                            }
                        }
                        p.sendSystemMessage(Component.literal("Unknown item: " + name).withStyle(ChatFormatting.RED));
                        return 0;
                    }))));

            dispatcher.register(Commands.literal("ep")
                    .then(Commands.literal("get").executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        p.sendSystemMessage(Component.literal("Emeralds: " + ModAttachments.getEp(p)).withStyle(ChatFormatting.GREEN));
                        return 1;
                    }))
                    .then(Commands.literal("add").then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(c -> {
                        EmeraldPoints.give(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "amount"));
                        return 1;
                    })))
                    .then(Commands.literal("set").then(Commands.argument("amount", IntegerArgumentType.integer(0)).executes(c -> {
                        ModAttachments.setEp(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "amount"));
                        return 1;
                    }))));
        });
    }
}
