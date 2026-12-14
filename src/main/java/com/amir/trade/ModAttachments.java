package com.amir.trade;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;

/** Per-player data: emerald points (synced to the owner for the HUD) and sold body parts. */
public final class ModAttachments {
    private ModAttachments() {}

    public static final AttachmentType<Integer> EP = AttachmentRegistry.create(TradeMod.id("ep"), b -> b
            .initializer(() -> 0)
            .persistent(Codec.INT)
            .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
            .copyOnDeath());

    public static final AttachmentType<Integer> ARMS_SOLD = AttachmentRegistry.create(TradeMod.id("arms_sold"), b -> b
            .initializer(() -> 0)
            .persistent(Codec.INT)
            .copyOnDeath());

    public static final AttachmentType<Boolean> GOT_KIT = AttachmentRegistry.create(TradeMod.id("got_kit"), b -> b
            .initializer(() -> false)
            .persistent(Codec.BOOL)
            .copyOnDeath());

    public static void init() {}

    public static int getEp(Player p) {
        Integer v = p.getAttached(EP);
        return v == null ? 0 : v;
    }

    public static void setEp(Player p, int value) {
        p.setAttached(EP, Math.max(0, value));
    }

    /** Adds EP without overflowing. */
    public static void addEp(Player p, long amount) {
        long v = (long) getEp(p) + amount;
        if (v > Integer.MAX_VALUE) v = Integer.MAX_VALUE;
        if (v < 0) v = 0;
        p.setAttached(EP, (int) v);
    }

    public static int getArms(Player p) {
        Integer v = p.getAttached(ARMS_SOLD);
        return v == null ? 0 : v;
    }

    public static void setArms(Player p, int v) {
        p.setAttached(ARMS_SOLD, v);
    }
}
