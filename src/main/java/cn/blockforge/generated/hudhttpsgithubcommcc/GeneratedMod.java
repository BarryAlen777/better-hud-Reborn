package cn.blockforge.generated.hudhttpsgithubcommcc;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(GeneratedMod.MOD_ID)
public final class GeneratedMod {
    public static final String MOD_ID = "better_hud_reborn";

    public GeneratedMod(IEventBus modBus) {
        modBus.addListener(HudContainerNetwork::register);
        modBus.addListener(HudTps::register);
    }
}
