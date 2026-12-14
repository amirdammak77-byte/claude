package com.amir.trade;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chat Time: right-click it, then type a word in chat ("diamonds", "My Wife"...).
 * The word becomes a "<Chat>" item you can put in the Trade-A-Nator.
 */
public final class ChatTime {
    private ChatTime() {}

    private static final Set<UUID> LISTENING = ConcurrentHashMap.newKeySet();

    public static void startListening(ServerPlayer p) {
        LISTENING.add(p.getUUID());
        Fx.title(p, Component.literal("CHAT TIME").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                Component.literal("Type a word in chat!").withStyle(ChatFormatting.WHITE));
        Fx.sound(p.level(), p.position(), SoundEvents.PLAYER_LEVELUP, 0.6f, 1.8f);
    }

    public static void init() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            if (!LISTENING.remove(sender.getUUID())) return;
            String word = message.signedContent().trim();
            if (word.isEmpty()) return;
            sender.level().getServer().execute(() -> {
                var stack = Trades.makeChatItem(word);
                if (!sender.getInventory().add(stack)) sender.drop(stack, false);
                Fx.sound(sender.level(), sender.position(), SoundEvents.ITEM_PICKUP, 1f, 1f);
                sender.sendSystemMessage(Component.literal("You got ").withStyle(ChatFormatting.GREEN)
                        .append(Component.literal("<Chat> " + word).withStyle(ChatFormatting.WHITE))
                        .append(Component.literal(" - trade it in the Trade-A-Nator!").withStyle(ChatFormatting.GREEN)));
            });
        });
    }
}
