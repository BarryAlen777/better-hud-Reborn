package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.ForgeConfigSpec;

final class HudSettings {
    static final int DEFAULT_SCALE = 100, MIN_SCALE = 50, MAX_SCALE = 150, SCALE_STEP = 5;

    enum Anchor { AUTO, TOP_LEFT, TOP, TOP_RIGHT, LEFT, CENTER, RIGHT, BOTTOM_LEFT, BOTTOM, BOTTOM_RIGHT, FREE, RELATIVE, ABSOLUTE;

        boolean grid() { return ordinal() >= TOP_LEFT.ordinal() && ordinal() <= BOTTOM_RIGHT.ordinal(); }
        int column() { return (ordinal() - 1) % 3; }
        int row() { return (ordinal() - 1) / 3; }
    }
    enum Group { READOUT, GEAR, TARGET, PICKUP, XP, EFFECT, VANILLA, EXTRA }

    static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    static final Map<ResourceLocation, Widget> VANILLA = new LinkedHashMap<>();

    enum Widget {
        COORDINATES("coordinates", Group.READOUT, true), GAME_TIME("gameTime", Group.READOUT, true),
        LOCAL_TIME("localTime", Group.READOUT, false), FPS("fps", Group.READOUT, true),
        DURABILITY("equipmentDurability", Group.GEAR, true), ARROWS("arrowCount", Group.GEAR, true),
        BIOME("biome", Group.READOUT, true), LIGHT("light", Group.READOUT, true),
        CPS("cps", Group.READOUT, true), CONNECTION("connection", Group.READOUT, true),
        LATENCY("latency", Group.READOUT, true), TPS("tps", Group.READOUT, true), MSPT("mspt", Group.READOUT, true),
        SATURATION("saturation", Group.READOUT, true), HEAL("heal", Group.READOUT, true),
        INVENTORY("inventory", Group.READOUT, true),
        COMPASS("compass", Group.TARGET, true), BLOCK("block", Group.TARGET, true),
        DISTANCE("distance", Group.TARGET, true), MOB("mob", Group.TARGET, true),
        PLAYER("player", Group.TARGET, true), HORSE("horse", Group.TARGET, true),
        SIGN("sign", Group.TARGET, true), HELD("held", Group.GEAR, true),
        POTIONS("potions", Group.EFFECT, true), PICKUP("pickup", Group.PICKUP, true),
        XP("xp", Group.XP, true), BLOOD("blood", Group.EFFECT, true), WATER("water", Group.EFFECT, true),
        HOTBAR(VanillaGuiOverlay.HOTBAR, true), HEALTH(VanillaGuiOverlay.PLAYER_HEALTH, true),
        CROSSHAIR(VanillaGuiOverlay.CROSSHAIR, true),
        ARMOR(VanillaGuiOverlay.ARMOR_LEVEL, true), FOOD(VanillaGuiOverlay.FOOD_LEVEL, true),
        AIR(VanillaGuiOverlay.AIR_LEVEL, true), MOUNT(VanillaGuiOverlay.MOUNT_HEALTH, true),
        JUMP(VanillaGuiOverlay.JUMP_BAR, true), EXPERIENCE(VanillaGuiOverlay.EXPERIENCE_BAR, true),
        ITEM_NAME(VanillaGuiOverlay.ITEM_NAME, true), SCOREBOARD(VanillaGuiOverlay.SCOREBOARD, true),
        POTION_ICONS(VanillaGuiOverlay.POTION_ICONS, true), OFFHAND("offhand", Group.VANILLA, true),
        VIGNETTE(VanillaGuiOverlay.VIGNETTE, false), PORTAL(VanillaGuiOverlay.PORTAL, false),
        HELMET(VanillaGuiOverlay.HELMET, false),
        CLOCK_REQUIRED("clockRequired", Group.EXTRA, false), DATE("showDates", Group.EXTRA, false),
        EXTENDED_SIGN("extendedSign", Group.EXTRA, true), BACKGROUND("background", Group.EXTRA, true),
        SPEED("speed", Group.READOUT, true), MOON_PHASE("moonPhase", Group.READOUT, true),
        WEATHER("weather", Group.READOUT, true), ELYTRA_FLIGHT("elytraFlight", Group.READOUT, true),
        SEASON("season", Group.READOUT, true), SOLAR_TERM("solarTerm", Group.READOUT, true);

        final String key;
        final Group group;
        final ForgeConfigSpec.BooleanValue enabled;
        final ForgeConfigSpec.EnumValue<Anchor> anchor, point, pivot;
        static final int LIMIT = 32767;
        final ForgeConfigSpec.IntValue x, y, scale, placementOrder;

        Widget(String key, Group group, boolean defaultValue) {
            this(key, group, defaultValue, null, (group != Group.VANILLA && group != Group.EXTRA) || key.equals("offhand"));
        }

        Widget(VanillaGuiOverlay overlay, boolean movable) {
            this(overlay.id().getPath(), Group.VANILLA, true, overlay, movable);
        }

        Widget(String key, Group group, boolean defaultValue, VanillaGuiOverlay overlay, boolean movable) {
            this.key = key;
            this.group = group;
            // Keep the old latency preference and saved profiles when moving it out of Connection.
            String enabledPath = key.equals("latency") ? "options.connection.ping"
                    : group == Group.VANILLA ? "vanilla." + key : key;
            enabled = BUILDER.define(enabledPath, defaultValue);
            x = movable && !key.equals("blood") && !key.equals("water") ? BUILDER.defineInRange("layout." + key + ".x", 0, -LIMIT, LIMIT) : null;
            y = x != null ? BUILDER.defineInRange("layout." + key + ".y", 0, -LIMIT, LIMIT) : null;
            anchor = x != null ? BUILDER.defineEnum("layout." + key + ".anchor", Anchor.AUTO) : null;
            point = x != null ? BUILDER.defineEnum("layout." + key + ".point", Anchor.TOP_LEFT) : null;
            pivot = x != null ? BUILDER.defineEnum("layout." + key + ".pivot", Anchor.AUTO) : null;
            scale = x != null ? BUILDER.defineInRange("layout." + key + ".scale", DEFAULT_SCALE, MIN_SCALE, MAX_SCALE) : null;
            placementOrder = x != null && group != Group.VANILLA
                    ? BUILDER.defineInRange("layout." + key + ".placementOrder", 0, 0, Integer.MAX_VALUE) : null;
            if (overlay != null) VANILLA.put(overlay.id(), this);
        }

        boolean on() { return enabled.get(); }
        Anchor anchor() { return anchor == null ? Anchor.AUTO : anchor.get(); }
        int dx() { return x == null ? 0 : x.get(); }
        int dy() { return y == null ? 0 : y.get(); }
        int scalePercent() { return scale == null ? DEFAULT_SCALE : scale.get(); }
        float zoom() { return scalePercent() / (float) DEFAULT_SCALE; }
        Component label() { return Component.translatable("betterhud.setting." + key); }
    }

    static ForgeConfigSpec spec() { return SpecHolder.SPEC; }

    private static final class SpecHolder {
        static final ForgeConfigSpec SPEC;
        static {
            Widget.values();
            HudOptions.init();
            SPEC = BUILDER.build();
        }
    }

    private HudSettings() {}
}
