package com.jjs.mod.client;

import com.jjs.mod.Abilities;

public class ClientState {
    public static float energy = Abilities.MAX_ENERGY;
    public static final int[] cooldowns = new int[Abilities.NAMES.length];

    public static void set(float e, int[] cd) {
        energy = e;
        System.arraycopy(cd, 0, cooldowns, 0, cooldowns.length);
    }

    /** Called every client tick so the HUD counts down smoothly between syncs. */
    public static void tick() {
        for (int i = 0; i < cooldowns.length; i++) if (cooldowns[i] > 0) cooldowns[i]--;
        if (energy < Abilities.MAX_ENERGY) energy = Math.min(Abilities.MAX_ENERGY, energy + 0.1f);
    }
}
