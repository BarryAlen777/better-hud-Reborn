package cn.blockforge.generated.hudhttpsgithubcommcc;

import net.minecraftforge.fml.common.Mod;

@Mod(GeneratedMod.MOD_ID)
public final class GeneratedMod {
    public static final String MOD_ID = "better_hud_reborn";
    public GeneratedMod() {
        HudContainerNetwork.register();
        HudTps.register();
    }
}
