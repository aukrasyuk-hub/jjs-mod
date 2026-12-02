package com.jjs.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = JJSMod.MODID)
public class ServerEvents {
    private static final float REGEN_PER_TICK = 0.1f; // 2 energy per second
    private static final float BLACK_FLASH_CHANCE = 0.10f;
    private static final float BLACK_FLASH_MULTIPLIER = 2.5f;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) return;
        float energy = Abilities.getEnergy(sp);
        if (energy < Abilities.MAX_ENERGY) Abilities.setEnergy(sp, energy + REGEN_PER_TICK);
        if (sp.tickCount % 10 == 0) Abilities.sync(sp);
    }

    /** Black Flash: 10% chance on a melee hit to deal 2.5x damage and refund energy. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!e.getSource().is(DamageTypes.PLAYER_ATTACK)) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer sp)) return;
        if (sp.getRandom().nextFloat() >= BLACK_FLASH_CHANCE) return;

        e.setAmount(e.getAmount() * BLACK_FLASH_MULTIPLIER);
        Abilities.setEnergy(sp, Abilities.getEnergy(sp) + 15f);
        LivingEntity target = e.getEntity();
        sp.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK,
                target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                30, 0.4, 0.4, 0.4, 0.3);
        sp.serverLevel().playSound(null, target.blockPosition(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8f, 1.4f);
        sp.displayClientMessage(Component.literal("BLACK FLASH!"), true);
        Abilities.sync(sp);
    }
}
