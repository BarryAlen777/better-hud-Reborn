package cn.blockforge.generated.hudhttpsgithubcommcc;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Tick-based horizontal displacement; render frame rate does not affect the reading. */
final class HudSpeed {
    private static final double TICKS_PER_SECOND = 20.0;
    private static final double MAX_STEP = 8.0;
    private static Level lastLevel;
    private static Entity lastSource;
    private static double lastX, lastY, lastZ, blocksPerSecond;

    private HudSpeed() {}

    static void tick(Entity source) {
        if (source == null) {
            lastSource = null;
            lastLevel = null;
            blocksPerSecond = 0;
            return;
        }
        Level level = source.level();
        double x = source.getX(), y = source.getY(), z = source.getZ();
        double horizontal = Math.hypot(x - lastX, z - lastZ);
        if (source != lastSource || level != lastLevel || horizontal > MAX_STEP || Math.abs(y - lastY) > MAX_STEP) {
            blocksPerSecond = 0;
        } else if (horizontal < 0.001) {
            blocksPerSecond = 0;
        } else {
            double speed = horizontal * TICKS_PER_SECOND;
            blocksPerSecond = blocksPerSecond == 0 ? speed : blocksPerSecond + (speed - blocksPerSecond) * 0.45;
        }
        lastSource = source;
        lastLevel = level;
        lastX = x;
        lastY = y;
        lastZ = z;
    }

    static String text() {
        long tenths = Math.round(blocksPerSecond * 10);
        return HudCanvas.text("speed_value", tenths / 10 + "." + tenths % 10);
    }
}
