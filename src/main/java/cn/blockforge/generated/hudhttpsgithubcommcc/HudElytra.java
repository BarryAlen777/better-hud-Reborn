package cn.blockforge.generated.hudhttpsgithubcommcc;

import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.ELYTRA_FLIGHT;

final class HudElytra {
    private HudElytra() {}

    static void render(HudCanvas hud) {
        var player = hud.mc.player;
        if (!player.isFallFlying()) return;
        var velocity = player.getDeltaMovement();
        double horizontal = velocity.horizontalDistance() * 20;
        double vertical = velocity.y * 20;
        int altitude = player.blockPosition().getY();
        long tenths = Math.round(vertical * 10);
        String signed = (tenths > 0 ? "+" : "") + ClientHud.decimal(tenths / 10.0);
        int color = HudOptions.color(ELYTRA_FLIGHT, 0x90E9FF);
        hud.line(ELYTRA_FLIGHT, HudCanvas.text("speed_value", ClientHud.decimal(horizontal)), color);
        hud.badge(ELYTRA_FLIGHT, HudCanvas.text("elytra_altitude", altitude, HudCanvas.text("speed_value", signed)), color);
        if (HudOptions.SHOW_ROCKETS.get()) {
            int rockets = HudInventory.of(player).rockets();
            int rocketColor = rockets == 0 ? 0xFF6969 : rockets <= 5 ? 0xFFD479 : color;
            hud.badge(ELYTRA_FLIGHT, HudCanvas.text("elytra_rockets", rockets), rocketColor);
        }
    }
}
