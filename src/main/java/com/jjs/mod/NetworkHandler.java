package com.jjs.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class NetworkHandler {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(JJSMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, UseAbilityPacket.class, UseAbilityPacket::encode,
                UseAbilityPacket::decode, UseAbilityPacket::handle);
        CHANNEL.registerMessage(id++, SyncPacket.class, SyncPacket::encode,
                SyncPacket::decode, SyncPacket::handle);
    }

    /** Client -> server: player pressed an ability key. */
    public static class UseAbilityPacket {
        public final int slot;

        public UseAbilityPacket(int slot) {
            this.slot = slot;
        }

        public static void encode(UseAbilityPacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.slot);
        }

        public static UseAbilityPacket decode(FriendlyByteBuf b) {
            return new UseAbilityPacket(b.readVarInt());
        }

        public static void handle(UseAbilityPacket m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer p = c.getSender();
                if (p != null) Abilities.use(p, m.slot);
            });
            c.setPacketHandled(true);
        }
    }

    /** Server -> client: energy and cooldown state for the HUD. */
    public static class SyncPacket {
        public final float energy;
        public final int[] cooldowns;

        public SyncPacket(float energy, int[] cooldowns) {
            this.energy = energy;
            this.cooldowns = cooldowns;
        }

        public static void encode(SyncPacket m, FriendlyByteBuf b) {
            b.writeFloat(m.energy);
            for (int i = 0; i < Abilities.NAMES.length; i++) b.writeVarInt(m.cooldowns[i]);
        }

        public static SyncPacket decode(FriendlyByteBuf b) {
            float e = b.readFloat();
            int[] cd = new int[Abilities.NAMES.length];
            for (int i = 0; i < cd.length; i++) cd[i] = b.readVarInt();
            return new SyncPacket(e, cd);
        }

        public static void handle(SyncPacket m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.jjs.mod.client.ClientState.set(m.energy, m.cooldowns)));
            c.setPacketHandled(true);
        }
    }
}
