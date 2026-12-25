package cn.blockforge.generated.hudhttpsgithubcommcc;

import net.minecraftforge.fml.ModList;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;

final class HudJadeCompatibility {
    // First queried by client screens/rendering, after Forge has loaded the mod list.
    private static final boolean JADE_LOADED = ModList.get().isLoaded("jade");

    static boolean enabled() { return JADE_LOADED && HudOptions.PREFER_JADE.get(); }

    static boolean hides(Widget widget, boolean preferJade) {
        return preferJade && (widget == Widget.BLOCK || widget == Widget.DISTANCE || widget == Widget.MOB);
    }

    private HudJadeCompatibility() {}
}
