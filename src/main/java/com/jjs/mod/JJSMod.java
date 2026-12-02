package com.jjs.mod;

import net.minecraftforge.fml.common.Mod;

@Mod(JJSMod.MODID)
public class JJSMod {
    public static final String MODID = "jjs";

    public JJSMod() {
        NetworkHandler.register();
    }
}
