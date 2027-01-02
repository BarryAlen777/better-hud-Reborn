package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/** Read-only access to optional mods; the HUD can still load with none of them installed. */
final class HudLunarCompatibility {
    private static final String ENHANCED = "enhancedcelestials";
    private static final String CORE = "enhancedcelestials2core";
    private static final String DEFAULT_EVENTS = "enhancedcelestials2defaultlunarevents";
    private static final int HORDE_WARNING_DISTANCE = 999_999_999;
    private static Level sampledLevel;
    private static boolean bloodMoon;

    private HudLunarCompatibility() {}

    static void tick(Level level) {
        sampledLevel = level;
        bloodMoon = level != null && (hordeNights(level)
                || hasBloodEvent(Providers.ENHANCED, level) || hasBloodEvent(Providers.CORE, level));
    }

    static boolean isBloodMoon(Level level) {
        return sampledLevel == level && bloodMoon;
    }

    private static boolean hordeNights(Level level) {
        // Horde Nights is a datapack. Its private scoreboard is usually not sent to clients.
        // Both 1.20.1 pack layouts send this exact warning distance during the event and reset it at dawn.
        return level.dimension().equals(Level.OVERWORLD)
                && Math.floorMod(level.getDayTime(), 24000L) >= 12542
                && level.getWorldBorder().getWarningBlocks() == HORDE_WARNING_DISTANCE;
    }

    private static boolean hasBloodEvent(Source source, Level level) {
        if (source == null) return false;
        try {
            return source.reader.read(level) instanceof Holder<?> event && isBloodEvent(event, source.eventNamespace);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // The installed version can differ, or the level may not have synced its forecast yet.
            return false;
        }
    }

    private static <T> boolean isBloodEvent(Holder<T> event, String namespace) {
        ResourceKey<T> key = event.unwrapKey().orElse(null);
        if (key == null) return false;
        ResourceLocation id = key.location();
        if (id.getNamespace().equals(namespace)
                && (id.getPath().equals("blood_moon") || id.getPath().equals("super_blood_moon"))) return true;
        ResourceKey<Registry<T>> registry = ResourceKey.createRegistryKey(key.registry());
        return event.is(TagKey.create(registry, ResourceLocation.fromNamespaceAndPath(namespace, "blood_moon")));
    }

    @FunctionalInterface
    private interface EventReader {
        Object read(Level level) throws ReflectiveOperationException;
    }

    private record Source(EventReader reader, String eventNamespace) {}

    private static Class<?> apiClass(String name) throws ClassNotFoundException {
        return Class.forName(name, false, HudLunarCompatibility.class.getClassLoader());
    }

    private static Source connect(String modId, String forecastType, String eventNamespace) {
        if (!ModList.get().isLoaded(modId)) return null;
        String pkg = "dev.corgitaco." + modId;
        try {
            Method forecast = apiClass(pkg + ".EnhancedCelestials").getMethod("lunarForecastWorldData", Level.class);
            Method current = apiClass(pkg + forecastType).getMethod("currentLunarEventHolder");
            return new Source(level -> forecast.invoke(null, level) instanceof Optional<?> state && state.isPresent()
                    ? current.invoke(state.get()) : null, eventNamespace);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return modId.equals(ENHANCED) ? connectLegacy() : null;
        }
    }

    private static Source connectLegacy() {
        // Enhanced Celestials 5.0.2 obtains the client forecast via an interface added to Level.
        String pkg = "corgitaco.enhancedcelestials";
        try {
            Method context = apiClass(pkg + ".EnhancedCelestialsWorldData").getMethod("getLunarContext");
            Method forecast = apiClass(pkg + ".core.EnhancedCelestialsContext").getMethod("getLunarForecast");
            Method current = apiClass(pkg + ".lunarevent.LunarForecast").getMethod("currentLunarEvent");
            return new Source(level -> {
                if (!context.getDeclaringClass().isInstance(level)) return null;
                Object data = context.invoke(level);
                Object state = data == null ? null : forecast.invoke(data);
                return state == null ? null : current.invoke(state);
            }, ENHANCED);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static final class Providers {
        static final Source ENHANCED = connect(HudLunarCompatibility.ENHANCED,
                ".lunarevent.EnhancedCelestialsLunarForecastWorldData", HudLunarCompatibility.ENHANCED);
        static final Source CORE = connect(HudLunarCompatibility.CORE, ".api.lunarevent.LunarForecast", DEFAULT_EVENTS);
    }
}
