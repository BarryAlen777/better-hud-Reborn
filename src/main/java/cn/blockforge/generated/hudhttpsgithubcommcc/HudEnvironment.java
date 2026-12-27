package cn.blockforge.generated.hudhttpsgithubcommcc;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;

final class HudEnvironment {
    private enum Weather {
        CLEAR("clear"), RAIN("rain"), SNOW("snow"), THUNDER("thunder"), THUNDER_SNOW("thunder_snow");

        final String key;
        Weather(String name) { key = "weather_" + name; }
    }

    private static Level sampledLevel;
    private static int cooldown;
    private static boolean sampledWeather, sampledSeason, sampledTerm;
    private static Weather weather;
    private static HudSeasonCompatibility.Calendar calendar = HudSeasonCompatibility.Calendar.NONE;

    private HudEnvironment() {}

    static void tick(LocalPlayer player) {
        if (player == null) {
            sampledLevel = null;
            weather = null;
            calendar = HudSeasonCompatibility.Calendar.NONE;
            return;
        }
        Level level = player.level();
        boolean showWeather = WEATHER.on(), showSeason = SEASON.on(), showTerm = SOLAR_TERM.on();
        boolean same = level == sampledLevel && showWeather == sampledWeather && showSeason == sampledSeason && showTerm == sampledTerm;
        if (same && cooldown-- > 0) return;
        sampledLevel = level;
        sampledWeather = showWeather;
        sampledSeason = showSeason;
        sampledTerm = showTerm;
        cooldown = 4;
        BlockPos pos = player.blockPosition();
        weather = showWeather ? weatherAt(level, pos) : null;
        calendar = showSeason || showTerm
                ? HudSeasonCompatibility.calendar(level, showSeason ? level.getBiome(pos) : null, showSeason)
                : HudSeasonCompatibility.Calendar.NONE;
    }

    private static Weather weatherAt(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight()) return null;
        // Describe the weather outdoors over this column, including while the player is under cover.
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
        BlockPos outdoors = pos.getY() < surface.getY() ? surface : pos;
        var local = HudSeasonCompatibility.precipitation(level, outdoors);
        if (local != null) return classify(local.type(), local.thunder());
        if (!level.isRaining()) return Weather.CLEAR;
        return classify(level.getBiome(outdoors).value().getPrecipitationAt(outdoors), level.isThundering());
    }

    private static Weather classify(Biome.Precipitation type, boolean thunder) {
        return switch (type) {
            case NONE -> Weather.CLEAR;
            case RAIN -> thunder ? Weather.THUNDER : Weather.RAIN;
            case SNOW -> thunder ? Weather.THUNDER_SNOW : Weather.SNOW;
        };
    }

    static void render(HudCanvas hud) {
        if (hud.mc.level != sampledLevel) return;
        if (WEATHER.on() && weather != null)
            hud.line(WEATHER, HudCanvas.text(weather.key), HudOptions.color(WEATHER, 0x90E9FF));
        if (SEASON.on() && calendar.season() != null)
            hud.line(SEASON, calendar.season().getString(), HudOptions.color(SEASON, 0xA6F596));
        if (SOLAR_TERM.on() && calendar.term() != null)
            hud.line(SOLAR_TERM, calendar.term().getString(), HudOptions.color(SOLAR_TERM, 0xFFD479));
    }
}
