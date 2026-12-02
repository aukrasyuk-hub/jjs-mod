package com.jjs.mod.client;

import com.jjs.mod.Abilities;
import com.jjs.mod.JJSMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientModEvents {
    public static final String CATEGORY = "key.categories.jjs";
    public static final int[] DEFAULT_KEYS = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V};
    public static final KeyMapping[] KEYS = new KeyMapping[Abilities.NAMES.length];

    static {
        for (int i = 0; i < KEYS.length; i++) {
            KEYS[i] = new KeyMapping("key.jjs.ability" + (i + 1),
                    InputConstants.Type.KEYSYM, DEFAULT_KEYS[i], CATEGORY);
        }
    }

    @Mod.EventBusSubscriber(modid = JJSMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent e) {
            for (KeyMapping k : KEYS) e.register(k);
        }

        @SubscribeEvent
        public static void registerOverlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("jjs_hud", (gui, g, partialTick, w, h) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.options.hideGui) return;

                int x = 10, y = h - 70;
                int barW = 110;
                // Cursed energy bar
                g.fill(x - 1, y - 1, x + barW + 1, y + 9, 0xAA000000);
                int filled = (int) (barW * (ClientState.energy / Abilities.MAX_ENERGY));
                g.fill(x, y, x + filled, y + 8, 0xFF4A6BFF);
                g.drawString(gui.getFont(), "Cursed Energy " + (int) ClientState.energy, x, y - 11, 0xFFFFFF);

                // Ability list
                for (int i = 0; i < Abilities.NAMES.length; i++) {
                    int ly = y + 14 + i * 11;
                    int cd = ClientState.cooldowns[i];
                    boolean ready = cd <= 0 && ClientState.energy >= Abilities.COST[i];
                    String key = KEYS[i].getTranslatedKeyMessage().getString();
                    String text = "[" + key + "] " + Abilities.NAMES[i] + " (" + Abilities.COST[i] + ")"
                            + (cd > 0 ? "  " + String.format("%.1fs", cd / 20f) : "");
                    g.drawString(gui.getFont(), text, x, ly, ready ? 0x55FF55 : 0xAAAAAA);
                }
            });
        }
    }

    @Mod.EventBusSubscriber(modid = JJSMod.MODID, value = Dist.CLIENT)
    public static class ForgeBus {
        @SubscribeEvent
        public static void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
            if (e.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
            ClientState.tick();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;
            for (int i = 0; i < KEYS.length; i++) {
                while (KEYS[i].consumeClick()) {
                    com.jjs.mod.NetworkHandler.CHANNEL.sendToServer(new com.jjs.mod.NetworkHandler.UseAbilityPacket(i));
                }
            }
        }
    }
}
