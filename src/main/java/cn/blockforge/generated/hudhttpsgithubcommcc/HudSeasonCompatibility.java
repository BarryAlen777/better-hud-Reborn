package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.fml.ModList;
import net.minecraft.resources.ResourceLocation;

/** Optional, read-only hooks. Keep the HUD usable without either seasons mod. */
final class HudSeasonCompatibility {
    private static final String ECLIPTIC_ID = "eclipticseasons", SERENE_ID = "sereneseasons";
    private static final ResourceLocation ECLIPTIC_SYNC = ResourceLocation.fromNamespaceAndPath(ECLIPTIC_ID, "solar_terms");
    private static final ResourceLocation SERENE_SYNC = ResourceLocation.fromNamespaceAndPath(SERENE_ID, "sync_season_cycle");

    record Calendar(Component season, Component term) {
        static final Calendar NONE = new Calendar(null, null);
    }

    record Precipitation(Biome.Precipitation type, boolean thunder) {}

    private HudSeasonCompatibility() {}

    static Calendar calendar(Level level, Holder<Biome> biome, boolean needSeason) {
        Ecliptic ecliptic = Sources.ECLIPTIC;
        if (ecliptic != null && serverHas(ECLIPTIC_SYNC)) {
            Calendar current = ecliptic.calendar(level);
            if (current.term() != null) return current;
        }
        Serene serene = needSeason ? Sources.SERENE : null;
        return serene != null && serverHas(SERENE_SYNC) ? new Calendar(serene.season(level, biome), null) : Calendar.NONE;
    }

    static Precipitation precipitation(Level level, BlockPos pos) {
        Ecliptic ecliptic = Sources.ECLIPTIC;
        return ecliptic != null && serverHas(ECLIPTIC_SYNC) ? ecliptic.precipitation(level, pos) : null;
    }

    private static boolean serverHas(ResourceLocation channel) {
        var listener = Minecraft.getInstance().getConnection();
        // A client-side calendar estimate alone isn't proof that the world has seasons.
        return listener != null && (listener.getConnection().isMemoryConnection() || listener.hasChannel(channel));
    }

    private record Ecliptic(Method instance, Method enabled, Method solarTerm, Method seasonOfTerm,
                            Method termText, Method seasonText, Method precipitationAt, Method thundering) {
        boolean isEnabled(Object api, Level level) throws ReflectiveOperationException {
            return enabled == null || Boolean.TRUE.equals(enabled.invoke(api, level));
        }

        Calendar calendar(Level level) {
            try {
                Object api = instance.invoke(null);
                if (api == null || !isEnabled(api, level)) return Calendar.NONE;
                Object term = solarTerm.invoke(api, level);
                if (term instanceof Enum<?> key && !key.name().equals("NONE")) {
                    Component termName = (Component) termText.invoke(term);
                    Object season = seasonOfTerm.invoke(term);
                    Component seasonName = season == null ? null : (Component) seasonText.invoke(season);
                    return new Calendar(seasonName, termName);
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // A different mod release or a world not ready to provide calendar data.
            }
            return Calendar.NONE;
        }

        Precipitation precipitation(Level level, BlockPos pos) {
            if (precipitationAt == null) return null;
            try {
                Object api = instance.invoke(null);
                if (api != null && isEnabled(api, level)
                        && precipitationAt.invoke(api, level, pos) instanceof Biome.Precipitation type) {
                    boolean thunder = type != Biome.Precipitation.NONE && (thundering == null
                            ? level.isThundering() : Boolean.TRUE.equals(thundering.invoke(api, level, pos)));
                    return new Precipitation(type, thunder);
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // Use vanilla weather if the optional hook is unavailable.
            }
            return null;
        }
    }

    private record Serene(Field config, Method dimensionEnabled, Method seasonState, Method usesTropical,
                          Method subSeason, Method tropicalSeason) {
        Component season(Level level, Holder<Biome> biome) {
            try {
                Object settings = config.get(null);
                if (settings == null || !Boolean.TRUE.equals(dimensionEnabled.invoke(settings, level.dimension()))) return null;
                Object state = seasonState.invoke(null, level);
                if (state == null) return null;
                boolean tropical = usesTropical != null && tropicalSeason != null
                        && Boolean.TRUE.equals(usesTropical.invoke(null, biome));
                Object season = (tropical ? tropicalSeason : subSeason).invoke(state);
                if (season instanceof Enum<?> key) {
                    // Serene's bundled Chinese language file lacks the phase names.
                    String name = key.name().toLowerCase(Locale.ROOT);
                    String translation = "betterhud.serene." + name;
                    return net.minecraft.client.resources.language.I18n.exists(translation)
                            ? Component.translatable(translation) : Component.translatable("desc.sereneseasons." + name);
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // No season to show if the optional API is not ready or has changed.
            }
            return null;
        }
    }

    private static Ecliptic connectEcliptic() {
        if (!ModList.get().isLoaded(ECLIPTIC_ID)) return null;
        try {
            Class<?> api = apiClass("com.teamtea.eclipticseasons.api.EclipticSeasonsApi");
            Method solarTerm = api.getMethod("getSolarTerm", Level.class);
            Method seasonOfTerm = solarTerm.getReturnType().getMethod("getSeason");
            return new Ecliptic(api.getMethod("getInstance"), optional(api, "isSeasonEnabled", Level.class),
                    solarTerm, seasonOfTerm, solarTerm.getReturnType().getMethod("getTranslation"),
                    seasonOfTerm.getReturnType().getMethod("getTranslation"),
                    optional(api, "getCurrentPrecipitationAt", Level.class, BlockPos.class),
                    optional(api, "isThundering", Level.class, BlockPos.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static Serene connectSerene() {
        if (!ModList.get().isLoaded(SERENE_ID)) return null;
        try {
            Class<?> helper = apiClass("sereneseasons.api.season.SeasonHelper");
            Field config = apiClass("sereneseasons.init.ModConfig").getField("seasons");
            Method state = helper.getMethod("getSeasonState", Level.class);
            Class<?> stateType = state.getReturnType();
            return new Serene(config, config.getType().getMethod("isDimensionWhitelisted", ResourceKey.class), state,
                    optional(helper, "usesTropicalSeasons", Holder.class), stateType.getMethod("getSubSeason"),
                    optional(stateType, "getTropicalSeason"));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static Class<?> apiClass(String name) throws ClassNotFoundException {
        return Class.forName(name, false, HudSeasonCompatibility.class.getClassLoader());
    }

    private static Method optional(Class<?> owner, String name, Class<?>... arguments) {
        try {
            return owner.getMethod(name, arguments);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private static final class Sources {
        static final Ecliptic ECLIPTIC = connectEcliptic();
        static final Serene SERENE = connectSerene();
    }
}
