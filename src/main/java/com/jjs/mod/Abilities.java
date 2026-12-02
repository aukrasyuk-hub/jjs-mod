package com.jjs.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;

/** Cursed-energy ability system. State lives in the player's persistent NBT. */
public class Abilities {
    public static final float MAX_ENERGY = 100f;
    public static final String[] NAMES = {"Cursed Blast", "Dash Slash", "Domain Burst", "Reverse Technique"};
    public static final int[] COST = {20, 25, 50, 40};
    /** Cooldowns in ticks (20 ticks = 1 second). */
    public static final int[] COOLDOWN = {60, 80, 200, 160};

    private static final String ENERGY_KEY = "jjs_energy";
    private static final String CD_KEY = "jjs_cd";

    public static float getEnergy(Player p) {
        CompoundTag t = p.getPersistentData();
        return t.contains(ENERGY_KEY) ? t.getFloat(ENERGY_KEY) : MAX_ENERGY;
    }

    public static void setEnergy(Player p, float v) {
        p.getPersistentData().putFloat(ENERGY_KEY, Mth.clamp(v, 0f, MAX_ENERGY));
    }

    public static int cooldownRemaining(Player p, int slot) {
        long end = p.getPersistentData().getLong(CD_KEY + slot);
        return (int) Math.max(0, end - p.level().getGameTime());
    }

    public static void sync(ServerPlayer p) {
        int[] cds = new int[NAMES.length];
        for (int i = 0; i < cds.length; i++) cds[i] = cooldownRemaining(p, i);
        NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new NetworkHandler.SyncPacket(getEnergy(p), cds));
    }

    private static void msg(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    public static void use(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= NAMES.length) return;
        if (!p.isAlive() || p.isSpectator()) return;
        if (cooldownRemaining(p, slot) > 0) {
            msg(p, NAMES[slot] + " is on cooldown");
            return;
        }
        if (getEnergy(p) < COST[slot]) {
            msg(p, "Not enough cursed energy");
            return;
        }
        boolean ok = switch (slot) {
            case 0 -> cursedBlast(p);
            case 1 -> dashSlash(p);
            case 2 -> domainBurst(p);
            default -> reverseTechnique(p);
        };
        if (!ok) return;
        setEnergy(p, getEnergy(p) - COST[slot]);
        p.getPersistentData().putLong(CD_KEY + slot, p.level().getGameTime() + COOLDOWN[slot]);
        sync(p);
    }

    private static DamageSource src(ServerPlayer p) {
        // Magic-type source so abilities don't roll Black Flash (which is melee only).
        return p.serverLevel().damageSources().indirectMagic(p, p);
    }

    private static void particles(ServerLevel l, ParticleOptions type, Vec3 pos, int count, double spread, double speed) {
        l.sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
    }

    /** 1: piercing beam, 8 damage, 24 blocks. */
    private static boolean cursedBlast(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Set<LivingEntity> hit = new HashSet<>();
        for (int step = 1; step <= 24; step++) {
            Vec3 pos = eye.add(look.scale(step));
            BlockPos bp = BlockPos.containing(pos);
            if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) break;
            particles(level, ParticleTypes.SOUL_FIRE_FLAME, pos, 3, 0.1, 0.01);
            AABB box = new AABB(pos, pos).inflate(1.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive())) {
                if (hit.add(e)) e.hurt(src(p), 8f);
            }
        }
        level.playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.7f);
        return true;
    }

    /** 2: lunge forward and damage everything in the path. */
    private static boolean dashSlash(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 1.8, Math.max(look.y, 0.1) + 0.1, look.z * 1.8);
        p.hurtMarked = true;
        p.fallDistance = 0;
        AABB box = p.getBoundingBox().expandTowards(look.scale(5)).inflate(1.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive())) {
            e.hurt(src(p), 6f);
            e.push(look.x * 0.8, 0.3, look.z * 0.8);
            e.hurtMarked = true;
        }
        particles(level, ParticleTypes.SWEEP_ATTACK, p.position().add(0, 1, 0).add(look), 4, 0.5, 0);
        particles(level, ParticleTypes.CLOUD, p.position().add(0, 0.5, 0), 15, 0.3, 0.05);
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 0.8f);
        return true;
    }

    /** 3: area burst, 10 damage, knockback, brief slowness. */
    private static boolean domainBurst(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        AABB box = p.getBoundingBox().inflate(7.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive())) {
            e.hurt(src(p), 10f);
            Vec3 dir = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            e.push(dir.x * 1.2, 0.5, dir.z * 1.2);
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
        for (int i = 0; i < 48; i++) {
            double a = i * (Math.PI * 2 / 48);
            Vec3 pos = p.position().add(Math.cos(a) * 6, 0.2, Math.sin(a) * 6);
            particles(level, ParticleTypes.SOUL_FIRE_FLAME, pos, 2, 0.1, 0.02);
        }
        particles(level, ParticleTypes.EXPLOSION_EMITTER, p.position().add(0, 1, 0), 1, 0, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1f, 1f);
        return true;
    }

    /** 4: heal 8 HP (4 hearts). */
    private static boolean reverseTechnique(ServerPlayer p) {
        if (p.getHealth() >= p.getMaxHealth()) {
            msg(p, "Already at full health");
            return false;
        }
        p.heal(8f);
        particles(p.serverLevel(), ParticleTypes.HEART, p.position().add(0, 1.5, 0), 8, 0.4, 0.02);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.5f);
        return true;
    }
}
