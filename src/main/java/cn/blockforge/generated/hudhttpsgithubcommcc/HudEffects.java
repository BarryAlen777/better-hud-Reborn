package cn.blockforge.generated.hudhttpsgithubcommcc;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;

final class HudEffects {
    private static final ResourceLocation SPLAT = ResourceLocation.fromNamespaceAndPath("betterhud","textures/gui/damage_splat.png");
    private static final ResourceLocation DROP = ResourceLocation.fromNamespaceAndPath("betterhud","textures/gui/water_drop.png");

    static void render(HudCanvas hud) {
        float blood = BLOOD.on() ? HudActivity.hit() : 0;
        float water = WATER.on() ? HudActivity.wet() : 0;
        if (blood > 0) hud.fullscreen(BLOOD,() -> draw(hud,blood,false));
        if (water > 0) hud.fullscreen(WATER,() -> draw(hud,water,true));
    }
    private static void draw(HudCanvas hud,float opacity,boolean water) {
        var g = hud.g;
        int w = hud.width, h = hud.height;
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            if (water) {
                g.setColor(1,1,1,opacity * .60F);
                long now = Util.getMillis();
                for (int i = 0; i < HudOptions.WATER_DENSITY.get() * 7; i++) {
                    int size = 7 + i % 3 * 3;
                    int x = (int)((i * .61803399 % 1) * (w - size));
                    int y = (int)((now / (28 + i) + i * 73L) % (h + size)) - size;
                    if (Math.abs(x - w / 2) < 32 && Math.abs(y - h / 2) < 30) continue;
                    g.blit(DROP,x,y,size,size,0,0,16,16,16,16);
                }
            } else {
                g.setColor(1,1,1,opacity * .82F);
                int density = HudOptions.BLOOD_DENSITY.get();
                g.blit(SPLAT,-9,h / 3,46,46,0,0,32,32,32,32);
                g.blit(SPLAT,w - 31,h / 5,40,40,0,0,32,32,32,32);
                if (density >= 2) g.blit(SPLAT,w * 3 / 4,h - 28,34,34,0,0,32,32,32,32);
                for (int i = 2; i < density; i++) g.blit(SPLAT,w * i / 5,h * (i + 1) / 5,26,26,0,0,32,32,32,32);
            }
            g.flush();
        } finally {
            g.setColor(1,1,1,1);
            RenderSystem.disableBlend();
        }
    }
}
