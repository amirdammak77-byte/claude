package com.amir.trade;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.MobCategory;

import java.util.HashMap;
import java.util.Map;

/** Earning emerald points: every block you break and every mob you kill gives EP. */
public final class EmeraldPoints {
    private EmeraldPoints() {}

    static final Map<String, Integer> BLOCKS = new HashMap<>();
    static final Map<String, Integer> MOBS = new HashMap<>();

    static {
        BLOCKS.put("coal_ore", 25); BLOCKS.put("deepslate_coal_ore", 25);
        BLOCKS.put("copper_ore", 20); BLOCKS.put("deepslate_copper_ore", 20);
        BLOCKS.put("iron_ore", 50); BLOCKS.put("deepslate_iron_ore", 50);
        BLOCKS.put("gold_ore", 100); BLOCKS.put("deepslate_gold_ore", 100); BLOCKS.put("nether_gold_ore", 60);
        BLOCKS.put("redstone_ore", 40); BLOCKS.put("deepslate_redstone_ore", 40);
        BLOCKS.put("lapis_ore", 60); BLOCKS.put("deepslate_lapis_ore", 60);
        BLOCKS.put("diamond_ore", 500); BLOCKS.put("deepslate_diamond_ore", 500);
        BLOCKS.put("emerald_ore", 1000); BLOCKS.put("deepslate_emerald_ore", 1000);
        BLOCKS.put("nether_quartz_ore", 30); BLOCKS.put("ancient_debris", 2500);
        BLOCKS.put("obsidian", 50); BLOCKS.put("deepslate", 2); BLOCKS.put("end_stone", 2);

        MOBS.put("cow", 2000); MOBS.put("pig", 100); MOBS.put("sheep", 100); MOBS.put("chicken", 100);
        MOBS.put("goat", 5000); MOBS.put("zombie", 150); MOBS.put("skeleton", 150); MOBS.put("creeper", 200);
        MOBS.put("spider", 120); MOBS.put("enderman", 1754); MOBS.put("witch", 400); MOBS.put("blaze", 500);
        MOBS.put("wither_skeleton", 800); MOBS.put("piglin_brute", 1000); MOBS.put("ravager", 2000);
        MOBS.put("evoker", 2000); MOBS.put("elder_guardian", 20000); MOBS.put("warden", 50000);
        MOBS.put("wither", 250000); MOBS.put("ender_dragon", 1000000);
    }

    /** Adds EP and plays the little "cha-ching". The HUD shows the "+N" popup by itself. */
    public static void give(ServerPlayer p, long amount) {
        if (amount <= 0) return;
        ModAttachments.addEp(p, amount);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35f, 1.6f);
    }

    public static void init() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayer sp)) return;
            String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            int v = BLOCKS.getOrDefault(path, state.is(BlockTags.LOGS) ? 5 : 1);
            give(sp, v);
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getEntity() instanceof ServerPlayer sp && entity != sp) {
                String path = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
                int def = entity.getType().getCategory() == MobCategory.MONSTER ? 150 : 50;
                give(sp, MOBS.getOrDefault(path, def));
            }
        });

        // Sold body parts stay sold after you respawn.
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> Trades.applyArms(newPlayer));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer sp = handler.player;
            Trades.applyArms(sp);
            Trades.starterKit(sp);
        });
    }
}
