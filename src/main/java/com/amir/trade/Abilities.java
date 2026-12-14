package com.amir.trade;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What every special item does when you right-click it. */
public final class Abilities {
    private Abilities() {}

    /** Result of a look ray: where it stopped, and the entity or block it hit (if any). */
    public record Hit(Vec3 pos, LivingEntity entity, BlockPos block) {}

    public static Hit ray(ServerLevel l, ServerPlayer p, double max, ParticleOptions trail) {
        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getLookAngle();
        int i = 0;
        for (double d = 0.5; d <= max; d += 0.5, i++) {
            Vec3 pos = eye.add(dir.scale(d));
            if (trail != null && i % 2 == 0) l.sendParticles(trail, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            AABB box = new AABB(pos.subtract(0.4, 0.4, 0.4), pos.add(0.4, 0.4, 0.4));
            List<LivingEntity> hits = l.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive());
            if (!hits.isEmpty()) return new Hit(pos, hits.get(0), null);
            BlockPos bp = BlockPos.containing(pos);
            BlockState st = l.getBlockState(bp);
            if (!st.getCollisionShape(l, bp).isEmpty()) return new Hit(pos.subtract(dir.scale(0.5)), null, bp);
        }
        return new Hit(eye.add(dir.scale(max)), null, null);
    }

    private static void damageAround(ServerLevel l, ServerPlayer p, Vec3 c, double r, float dmg) {
        AABB box = new AABB(c.subtract(r, r, r), c.add(r, r, r));
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
            e.hurtServer(l, l.damageSources().playerAttack(p), dmg);
        }
    }

    public static boolean run(Ability a, ServerLevel l, ServerPlayer p, ItemStack stack, InteractionHand hand) {
        switch (a) {
            case TRADE_A_NATOR -> {
                TradeMenu.open(p);
                return true;
            }
            case CHAT_TIME -> {
                ChatTime.startListening(p);
                return true;
            }
            case GOLDEN_GUN -> {
                Fx.sound(l, p.position(), SoundEvents.FIREWORK_ROCKET_BLAST, 1f, 1.4f);
                Hit h = ray(l, p, 60, ParticleTypes.CRIT);
                if (h.entity() != null) h.entity().hurtServer(l, l.damageSources().playerAttack(p), 12f);
                Fx.particles(l, ParticleTypes.CRIT, h.pos(), 15, 0.2, 0.3);
                return true;
            }
            case BAZOOKA -> {
                Fx.sound(l, p.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 1f, 0.6f);
                Hit h = ray(l, p, 80, ParticleTypes.LARGE_SMOKE);
                l.explode(p, h.pos().x, h.pos().y, h.pos().z, 4.0f, Level.ExplosionInteraction.TNT);
                return true;
            }
            case WATER_BALLOON -> {
                Fx.sound(l, p.position(), SoundEvents.SNOWBALL_THROW, 1f, 0.8f);
                Hit h = ray(l, p, 30, ParticleTypes.SPLASH);
                Vec3 c = h.pos();
                Fx.particles(l, ParticleTypes.SPLASH, c, 150, 1.2, 0);
                Fx.particles(l, ParticleTypes.BUBBLE_POP, c, 40, 1.0, 0.05);
                Fx.sound(l, c, SoundEvents.GENERIC_SPLASH, 1f, 1f);
                damageAround(l, p, c, 2.5, 4f);
                for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c.subtract(2.5, 2.5, 2.5), c.add(2.5, 2.5, 2.5)), e -> e != p)) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3));
                    e.clearFire();
                }
                BlockPos center = BlockPos.containing(c);
                for (BlockPos bp : BlockPos.betweenClosed(center.offset(-3, -2, -3), center.offset(3, 3, 3))) {
                    if (l.getBlockState(bp).is(Blocks.FIRE)) l.removeBlock(bp, false);
                }
                if (l.getBlockState(center).canBeReplaced()) l.setBlockAndUpdate(center, Blocks.WATER.defaultBlockState());
                return true;
            }
            case CLOUD_PUMP -> {
                p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 4, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0, false, false));
                Fx.particles(l, ParticleTypes.CLOUD, p.position(), 120, 0.9, 0.05);
                Fx.sound(l, p.position(), SoundEvents.PHANTOM_FLAP, 1.5f, 0.6f);
                Bosses.startCloud(p);
                return true;
            }
            case ENDER_PARTICLE -> {
                Hit h = ray(l, p, 70, ParticleTypes.PORTAL);
                Vec3 from = p.position();
                Vec3 to = h.pos().subtract(p.getLookAngle().scale(0.6));
                Fx.particles(l, ParticleTypes.PORTAL, from.add(0, 1, 0), 80, 0.5, 0.4);
                p.teleportTo(to.x, to.y, to.z);
                p.resetFallDistance();
                Fx.particles(l, ParticleTypes.REVERSE_PORTAL, to.add(0, 1, 0), 80, 0.5, 0.1);
                Fx.sound(l, to, SoundEvents.ENDERMAN_TELEPORT, 1f, 1f);
                return true;
            }
            case FLYING_HAMMER -> {
                Fx.sound(l, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.5f);
                Hit h = ray(l, p, 60, ParticleTypes.ELECTRIC_SPARK);
                var boltType = EntityType.byString("lightning_bolt").orElse(null);
                var bolt = boltType == null ? null : boltType.create(l, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.setPos(h.pos());
                    l.addFreshEntity(bolt);
                }
                damageAround(l, p, h.pos(), 3, 15f);
                Fx.particles(l, ParticleTypes.EXPLOSION, h.pos(), 5, 0.5, 0);
                return true;
            }
            case TREE_FALLER -> {
                Hit h = ray(l, p, 6, null);
                if (h.block() == null || !l.getBlockState(h.block()).is(BlockTags.LOGS)) {
                    p.sendSystemMessage(Component.literal("Look at a tree log!").withStyle(ChatFormatting.RED));
                    return false;
                }
                int count = fellTree(l, p, h.block());
                Fx.sound(l, h.pos(), SoundEvents.WOOD_BREAK, 1f, 0.6f);
                EmeraldPoints.give(p, count * 5L);
                return true;
            }
            case DESERT_INFI_BOTTLE -> {
                p.getFoodData().eat(20, 1.0f);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2));
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
                p.clearFire();
                Fx.sound(l, p.position(), SoundEvents.GENERIC_DRINK, 1f, 1f);
                Fx.particles(l, ParticleTypes.SPLASH, p.position().add(0, 1.6, 0), 20, 0.3, 0);
                return true;
            }
            case GOAT_ARMY -> {
                Bosses.spawnGoatArmy(l, p);
                return true;
            }
            case MEGA_WARDEN -> {
                if (Bosses.spawnMegaWarden(l, p)) {
                    stack.shrink(1);
                    return true;
                }
                return false;
            }
            case BRIANNA -> {
                Bosses.spawnBrianna(l, p);
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Breaks every connected log (up to 256) and drops them, like the Tree Faller in the video. */
    private static int fellTree(ServerLevel l, ServerPlayer p, BlockPos start) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        int broken = 0;
        while (!queue.isEmpty() && broken < 256) {
            BlockPos pos = queue.poll();
            if (!l.getBlockState(pos).is(BlockTags.LOGS)) continue;
            l.destroyBlock(pos, true, p);
            broken++;
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = 0; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = pos.offset(dx, dy, dz);
                        if (seen.add(n.immutable())) queue.add(n.immutable());
                    }
        }
        return broken;
    }
}
