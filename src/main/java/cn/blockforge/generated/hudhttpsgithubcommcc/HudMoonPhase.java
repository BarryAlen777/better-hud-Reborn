package cn.blockforge.generated.hudhttpsgithubcommcc;

final class HudMoonPhase {
    // Vanilla texture order, starting at the full moon on day zero.
    private static final String[] PHASES = {
            "full", "waning_gibbous", "last_quarter", "waning_crescent",
            "new", "waxing_crescent", "first_quarter", "waxing_gibbous"
    };

    private HudMoonPhase() {}

    static void render(HudCanvas hud) {
        var level = hud.mc.level;
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasFixedTime()) return;
        boolean bloodMoon = HudLunarCompatibility.isBloodMoon(level);
        int phase = level.getMoonPhase();
        String name = bloodMoon ? "blood" : PHASES[Math.floorMod(phase, PHASES.length)];
        hud.moonPhase(HudCanvas.text("moon." + name), bloodMoon);
    }
}
