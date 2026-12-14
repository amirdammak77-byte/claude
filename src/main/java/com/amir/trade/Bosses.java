package com.amir.trade;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** MEGA Warden boss, Goat Army, Brianna and the Cloud Pump cloud - everything that needs ticking. */
public final class Bosses {
    private Bosses() {}

    static final String MEGA_TAG = "tr_mega_warden";
    static final String GOAT_TAG = "tr_goat_army";
    static final String BRIANNA_TAG = "tr_brianna";

    private static final ServerBossEvent MEGA_BAR = new ServerBossEvent(UUID.randomUUID(),
            Component.literal("MEGA Warden").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private static final ServerBossEvent GOAT_BAR = new ServerBossEvent(UUID.randomUUID(),
            Component.literal("Goat Army").withStyle(ChatFormatting.WHITE),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);

    private static final int GOAT_TIME = 600;
    private static final Map<UUID, Long> goatExpiry = new HashMap<>();
    private static long goatEnd = 0;
    private static final Map<UUID, UUID> briannaOwner = new HashMap<>();
    private static final Map<UUID, Integer> clouds = new HashMap<>();
    private static long tick = 0;

    // ------------------------------------------------------------------ spawning

    private static void setAttr(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double v) {
        AttributeInstance a = e.getAttribute(attr);
        if (a != null) a.setBaseValue(v);
    }

    public static boolean spawnMegaWarden(ServerLevel l, ServerPlayer p) {
        for (Entity e : l.getAllEntities()) {
            if (e.entityTags().contains(MEGA_TAG) && e.isAlive()) {
                p.sendSystemMessage(Component.literal("The MEGA Warden is already alive!").withStyle(ChatFormatting.RED));
                return false;
            }
        }
        var w = EntityType.WARDEN.create(l, EntitySpawnReason.MOB_SUMMONED);
        if (w == null) return false;
        Vec3 pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(8));
        w.setPos(pos.x, p.getY(), pos.z);
        setAttr(w, Attributes.MAX_HEALTH, 1500);
        setAttr(w, Attributes.SCALE, 2.0);
        setAttr(w, Attributes.ATTACK_DAMAGE, 40);
        w.setHealth(1500f);
        w.setCustomName(Component.literal("MEGA Warden").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
        w.setCustomNameVisible(true);
        w.setPersistenceRequired();
        w.addTag(MEGA_TAG);
        l.addFreshEntity(w);
        MEGA_BAR.setProgress(1f);
        MEGA_BAR.setVisible(true);
        Fx.sound(l, pos, SoundEvents.WARDEN_EMERGE, 3f, 0.7f);
        for (ServerPlayer sp : l.players()) {
            Fx.title(sp, Component.literal("MEGA WARDEN").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD),
                    Component.literal("Kill it for 1,000,000 emeralds").withStyle(ChatFormatting.GREEN));
        }
        return true;
    }

    public static void spawnGoatArmy(ServerLevel l, ServerPlayer p) {
        int[][] offs = {{-2, 1}, {-1, 2}, {0, 2}, {1, 2}, {2, 1}, {-2, -1}, {2, -1}, {0, -2}, {-1, -2}, {1, -2}};
        for (int[] o : offs) {
            var g = EntityType.GOAT.create(l, EntitySpawnReason.MOB_SUMMONED);
            if (g == null) continue;
            g.setPos(p.getX() + o[0], p.getY(), p.getZ() + o[1]);
            g.setCustomName(Component.literal("Goat Army").withStyle(ChatFormatting.WHITE));
            setAttr(g, Attributes.MAX_HEALTH, 40);
            setAttr(g, Attributes.SCALE, 1.3);
            setAttr(g, Attributes.MOVEMENT_SPEED, 0.35);
            g.setHealth(40f);
            g.setPersistenceRequired();
            g.addTag(GOAT_TAG);
            l.addFreshEntity(g);
            goatExpiry.put(g.getUUID(), tick + GOAT_TIME);
        }
        goatEnd = tick + GOAT_TIME;
        GOAT_BAR.setProgress(1f);
        GOAT_BAR.setVisible(true);
        Fx.particles(l, ParticleTypes.POOF, p.position(), 60, 2, 0.05);
        Fx.sound(l, p.position(), SoundEvents.GOAT_SCREAMING_AMBIENT, 2f, 1f);
        Fx.title(p, Component.literal("GOAT ARMY!").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
                Component.literal("They attack every monster nearby").withStyle(ChatFormatting.GRAY));
    }

    public static void spawnBrianna(ServerLevel l, ServerPlayer p) {
        var v = EntityType.VILLAGER.create(l, EntitySpawnReason.MOB_SUMMONED);
        if (v == null) return;
        Vec3 pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
        v.setPos(pos.x, p.getY(), pos.z);
        v.setCustomName(Component.literal("Brianna").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        v.setCustomNameVisible(true);
        v.setInvulnerable(true);
        v.setPersistenceRequired();
        v.addTag(BRIANNA_TAG);
        l.addFreshEntity(v);
        briannaOwner.put(v.getUUID(), p.getUUID());
        Fx.particles(l, ParticleTypes.HEART, pos.add(0, 1.5, 0), 25, 0.6, 0);
        Fx.sound(l, pos, SoundEvents.PLAYER_LEVELUP, 1f, 1f);
        Fx.title(p, Component.literal("WIFE SAVED!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                Component.literal("Operation Save My Wife: complete").withStyle(ChatFormatting.GRAY));
    }

    public static void startCloud(ServerPlayer p) {
        clouds.put(p.getUUID(), 240);
    }

    // ------------------------------------------------------------------ ticking

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Bosses::tickServer);

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!entity.entityTags().contains(MEGA_TAG)) return;
            MEGA_BAR.removeAllPlayers();
            MEGA_BAR.setVisible(false);
            if (source.getEntity() instanceof ServerPlayer killer) {
                EmeraldPoints.give(killer, 1_000_000);
                for (ServerPlayer sp : killer.level().players()) {
                    Fx.title(sp, Component.literal("MEGA WARDEN DEFEATED").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                            Component.literal(killer.getName().getString() + " got +1,000,000 emeralds!").withStyle(ChatFormatting.GREEN));
                }
                Fx.sound(killer.level(), killer.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            }
        });
    }

    private static void tickServer(MinecraftServer server) {
        tick++;
        boolean megaAlive = false;
        boolean goatsAlive = false;
        for (ServerLevel l : server.getAllLevels()) {
            List<Entity> list = new ArrayList<>();
            for (Entity e : l.getAllEntities()) list.add(e);
            for (Entity e : list) {
                if (!e.isAlive()) continue;
                if (e.entityTags().contains(MEGA_TAG) && e instanceof LivingEntity w) {
                    megaAlive = true;
                    MEGA_BAR.setProgress(Math.max(0f, Math.min(1f, w.getHealth() / w.getMaxHealth())));
                } else if (e.entityTags().contains(GOAT_TAG) && e instanceof Mob g) {
                    goatsAlive |= tickGoat(l, g);
                } else if (e.entityTags().contains(BRIANNA_TAG) && e instanceof Mob b) {
                    tickBrianna(l, b);
                }
            }
            // show bars to the players in that level
            for (ServerPlayer sp : l.players()) {
                if (megaAlive) MEGA_BAR.addPlayer(sp);
                if (goatsAlive) GOAT_BAR.addPlayer(sp);
            }
        }
        if (!megaAlive) MEGA_BAR.removeAllPlayers();
        if (!goatsAlive) GOAT_BAR.removeAllPlayers();
        else GOAT_BAR.setProgress(Math.max(0f, (goatEnd - tick) / (float) GOAT_TIME));

        // Cloud Pump: a cloud under your feet while you float
        clouds.replaceAll((id, t) -> t - 1);
        clouds.entrySet().removeIf(en -> en.getValue() <= 0);
        for (UUID id : clouds.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            Fx.particles(p.level(), ParticleTypes.CLOUD, p.position().add(0, -0.2, 0), 8, 0.5, 0.01);
        }
    }

    /** Goats run at the closest monster and ram it. Returns false once the goat is gone. */
    private static boolean tickGoat(ServerLevel l, Mob g) {
        Long end = goatExpiry.get(g.getUUID());
        if (end == null || tick >= end) {
            Fx.particles(l, ParticleTypes.POOF, g.position().add(0, 0.8, 0), 15, 0.3, 0.02);
            goatExpiry.remove(g.getUUID());
            g.discard();
            return false;
        }
        AABB area = g.getBoundingBox().inflate(24);
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && e.getType().getCategory() == MobCategory.MONSTER && !e.entityTags().contains(MEGA_TAG))) {
            double d = e.distanceToSqr(g);
            if (d < best) { best = d; target = e; }
        }
        if (target == null) return true;
        if (tick % 10 == 0) g.getNavigation().moveTo(target, 1.6);
        if (best < 2.6 * 2.6 && (tick + g.getId()) % 15 == 0) {
            target.hurtServer(l, l.damageSources().mobAttack(g), 8f);
            Vec3 push = new Vec3(target.getX() - g.getX(), 0, target.getZ() - g.getZ()).normalize().scale(0.9);
            target.setDeltaMovement(target.getDeltaMovement().add(push.x, 0.35, push.z));
            Fx.sound(l, g.position(), SoundEvents.GOAT_RAM_IMPACT, 1f, 1f);
        }
        return true;
    }

    /** Brianna follows the player who saved her. */
    private static void tickBrianna(ServerLevel l, Mob b) {
        UUID ownerId = briannaOwner.get(b.getUUID());
        ServerPlayer owner = ownerId == null ? null : l.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null) owner = (ServerPlayer) l.getNearestPlayer(b, 48);
        if (owner == null || owner.level() != l) return;
        double d = b.distanceToSqr(owner);
        if (tick % 10 == 0 && d > 9) b.getNavigation().moveTo(owner, 0.8);
        if (d > 40 * 40) b.teleportTo(owner.getX(), owner.getY(), owner.getZ());
        if (tick % 40 == 0) Fx.particles(l, ParticleTypes.HEART, b.position().add(0, 2.3, 0), 1, 0.2, 0);
    }
}
