package com.amir.trade;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/** "The Trader": an NPC you can right-click to open the Trade-A-Nator. */
public final class TraderNpc {
    private TraderNpc() {}

    static final String TAG = "tr_trader";

    public static void init() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!entity.entityTags().contains(TAG)) return InteractionResult.PASS;
            if (world instanceof ServerLevel && player instanceof ServerPlayer sp) TradeMenu.open(sp);
            return InteractionResult.SUCCESS;
        });
    }

    public static void summon(ServerLevel l, ServerPlayer p) {
        var v = EntityType.WANDERING_TRADER.create(l, EntitySpawnReason.COMMAND);
        if (v == null) return;
        v.setPos(p.getX(), p.getY(), p.getZ());
        v.setYRot(p.getYRot() + 180f);
        v.setCustomName(Component.literal("The Trader").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        v.setCustomNameVisible(true);
        v.setNoAi(true);
        v.setInvulnerable(true);
        v.setSilent(true);
        v.setPersistenceRequired();
        v.addTag(TAG);
        l.addFreshEntity(v);
    }
}
