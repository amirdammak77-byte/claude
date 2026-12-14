package com.amir.trade;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Small helpers for sounds, particles and titles. */
public final class Fx {
    private Fx() {}

    public static void sound(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
        l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    public static void sound(ServerLevel l, Vec3 p, Holder<SoundEvent> s, float vol, float pitch) {
        l.playSound(null, p.x, p.y, p.z, s.value(), SoundSource.PLAYERS, vol, pitch);
    }

    public static void particles(ServerLevel l, ParticleOptions type, Vec3 p, int count, double spread, double speed) {
        l.sendParticles(type, p.x, p.y, p.z, count, spread, spread, spread, speed);
    }

    public static void title(ServerPlayer p, Component title, Component subtitle) {
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
