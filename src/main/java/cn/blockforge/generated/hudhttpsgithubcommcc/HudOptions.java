package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeConfigSpec;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;

final class HudOptions {
    enum Required {
        NONE, INVENTORY, HAND;
        boolean matches(Player player, Item item) {
            return switch (this) {
                case NONE -> true;
                case INVENTORY -> HudInventory.of(player).contains(item);
                case HAND -> player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
            };
        }
    }
    enum DateOrder { YMD, DMY, MDY }
    enum Bars { NONE, SMALL, LARGE }
    enum Mode { VISUAL, TEXT }
    enum Attack { VANILLA, OFF, COOLDOWN, COOLDOWN_AND_READY }
    enum Align { AUTO, LEFT, CENTER, RIGHT }
    enum Side { AUTO, LEFT, RIGHT }
    enum TargetDisplay { HUD, WORLD }
    enum MenuOrder { DEFAULT, ALPHABETICAL, ENABLED, DRAW_ORDER }

    record Option(String key, ForgeConfigSpec.ConfigValue<?> value, int min, int max, int step) {
        // Present this as "keep XP" without changing the meaning of the saved hideMount value.
        private String labelKey() { return value == HIDE_MOUNT_XP ? "keepMountXp" : key; }
        Component label() { return Component.translatable("betterhud.option." + labelKey()); }
        Component hint() {
            String translation = "betterhud.option_hint." + labelKey();
            return I18n.exists(translation) ? Component.translatable(translation) : null;
        }
        Component display() {
            Object current = value.get();
            return current instanceof Boolean b ? Component.translatable((b ^ (value == HIDE_MOUNT_XP)) ? "options.on" : "options.off")
                    : current instanceof Enum<?> e ? Component.translatable("betterhud.choice." + e.name().toLowerCase(Locale.ROOT))
                    : Component.literal(current instanceof Integer color && key.equals("color") ? String.format("#%06X", color) : current.toString());
        }
        @SuppressWarnings({"rawtypes", "unchecked"})
        void change(int direction) {
            Object current = value.get();
            Object next;
            if (current instanceof Boolean b) next = !b;
            else if (current instanceof Enum<?> e) {
                Object[] choices = e.getDeclaringClass().getEnumConstants();
                next = choices[Math.floorMod(e.ordinal() + direction, choices.length)];
            } else next = (int)Math.max(min, Math.min(max, (long)(Integer)current + (long)step * direction));
            ((ForgeConfigSpec.ConfigValue)value).set(next);
        }
        @SuppressWarnings({"rawtypes", "unchecked"})
        void reset() { ((ForgeConfigSpec.ConfigValue)value).set(value.getDefault()); }
    }

    private static final Map<Widget,List<Option>> WIDGETS = new EnumMap<>(Widget.class);
    private static final List<Option> GLOBAL = new ArrayList<>();
    private static final Map<Widget,ForgeConfigSpec.IntValue> COLORS = new EnumMap<>(Widget.class);
    private static final Map<Widget,ForgeConfigSpec.IntValue> PRIORITIES = new EnumMap<>(Widget.class);
    private static final Map<Widget,ForgeConfigSpec.EnumValue<Align>> ALIGNMENTS = new EnumMap<>(Widget.class);
    private static final Map<Widget,ForgeConfigSpec.EnumValue<Side>> SIDES = new EnumMap<>(Widget.class);
    private static final Map<Widget,ForgeConfigSpec.EnumValue<Attachment>> PARENTS = new EnumMap<>(Widget.class);
    enum Attachment {
        NONE, HOTBAR, HEALTH, ARMOR, FOOD, AIR, EXPERIENCE, CROSSHAIR, COMPASS,
        COORDINATES, GAME_TIME, LOCAL_TIME, FPS, DURABILITY, ARROWS, BIOME, LIGHT, CPS,
        CONNECTION, LATENCY, SATURATION, HEAL, INVENTORY, BLOCK, DISTANCE, MOB, PLAYER, HORSE,
        SIGN, HELD, POTIONS, PICKUP, XP, MOUNT, JUMP, ITEM_NAME, SCOREBOARD, POTION_ICONS, OFFHAND,
        SPEED, MOON_PHASE, WEATHER, ELYTRA_FLIGHT, SEASON, SOLAR_TERM, TPS, MSPT;
        Widget widget() { return this == NONE ? null : Widget.valueOf(name()); }
    }
    private static final Map<Widget,ForgeConfigSpec.IntValue> CLASSIC_COLORS = new EnumMap<>(Widget.class);
    static final ForgeConfigSpec.BooleanValue CLASSIC = toggle(null,"classic",true);

    static final ForgeConfigSpec.BooleanValue MASTER = toggle(null,"master",true);
    static final ForgeConfigSpec.BooleanValue PREFER_JADE = toggle(null,"preferJade",true);
    static final ForgeConfigSpec.EnumValue<MenuOrder> MENU_ORDER = choice(null,"menuOrder",MenuOrder.DEFAULT);
    static final ForgeConfigSpec.BooleanValue HIDE_DEBUG = toggle(null,"hideDebug",true);
    static final ForgeConfigSpec.BooleanValue DEBUG = toggle(null,"debugBounds",false);
    static final ForgeConfigSpec.IntValue RAY_DISTANCE = number(null,"rayDistance",48,4,128,4);
    static final ForgeConfigSpec.IntValue WORLD_SCALE = number(null,"worldScale",100,25,250,5);
    static final ForgeConfigSpec.EnumValue<TargetDisplay> TARGET_DISPLAY = choice(null,"targetDisplay",TargetDisplay.WORLD);
    static final ForgeConfigSpec.BooleanValue SPACED = toggle(COORDINATES,"spaced",false);
    static final ForgeConfigSpec.IntValue PRECISION = number(COORDINATES,"precision",0,0,5,1);
    static final ForgeConfigSpec.BooleanValue GAME_24 = toggle(GAME_TIME,"hour24",false), GAME_SECONDS = toggle(GAME_TIME,"seconds",false),
            DAYS = toggle(GAME_TIME,"days",true), SLEEP = toggle(GAME_TIME,"sleep",false);
    static final ForgeConfigSpec.EnumValue<Required> GAME_REQUIRE = choice(GAME_TIME,"requireItem",Required.NONE);
    static final ForgeConfigSpec.BooleanValue LOCAL_24 = toggle(LOCAL_TIME,"hour24",false), LOCAL_SECONDS = toggle(LOCAL_TIME,"seconds",false),
            LOCAL_DATE = toggle(LOCAL_TIME,"date",true), FULL_YEAR = toggle(LOCAL_TIME,"fullYear",true);
    static final ForgeConfigSpec.EnumValue<DateOrder> DATE_ORDER = choice(LOCAL_TIME,"dateOrder",DateOrder.MDY);
    static final ForgeConfigSpec.BooleanValue FPS_NUMBER = toggle(FPS,"numberOnly",false);
    static final ForgeConfigSpec.BooleanValue SHOW_ADDRESS = toggle(CONNECTION,"address",true),
            SHOW_COUNT = toggle(CONNECTION,"playerCount",true);
    static final ForgeConfigSpec.BooleanValue SHOW_ROCKETS = toggle(ELYTRA_FLIGHT,"showRockets",true);
    static final ForgeConfigSpec.IntValue CPS_TIMEOUT = number(CPS,"timeout",3,1,30,1);
    static final ForgeConfigSpec.BooleanValue CPS_BURST = toggle(CPS,"burst",true), CPS_REMEMBER = toggle(CPS,"remember",false);
    static final ForgeConfigSpec.EnumValue<Mode> HEAL_MODE = choice(HEAL,"mode",Mode.VISUAL), DISTANCE_MODE = choice(DISTANCE,"mode",Mode.VISUAL);
    static final ForgeConfigSpec.BooleanValue INV_OFFHAND = toggle(INVENTORY,"offhand",false);
    static final ForgeConfigSpec.EnumValue<Mode> COMPASS_MODE = choice(COMPASS,"mode",Mode.VISUAL);
    static final ForgeConfigSpec.BooleanValue NOTCHES = toggle(COMPASS,"notches",true);
    static final ForgeConfigSpec.IntValue PERSPECTIVE = number(COMPASS,"perspective",50,0,100,5);
    static final ForgeConfigSpec.EnumValue<Required> COMPASS_REQUIRE = choice(COMPASS,"requireItem",Required.NONE);
    static final ForgeConfigSpec.BooleanValue BLOCK_ITEM = toggle(BLOCK,"showItem",true), BLOCK_IDS = toggle(BLOCK,"showIds",false),
            BLOCK_NAMES = toggle(BLOCK,"inventoryNames",true);
    static final ForgeConfigSpec.BooleanValue HORSE_SPEED = toggle(HORSE,"speed",true), HORSE_JUMP = toggle(HORSE,"jump",true);
    static final ForgeConfigSpec.IntValue MOB_COMPRESS = number(MOB,"compress",40,0,200,5), PLAYER_LINES = number(PLAYER,"tooltipLines",-1,-1,30,1);
    static final ForgeConfigSpec.BooleanValue MOB_PLAYERS = toggle(MOB,"players",true), MOB_MOBS = toggle(MOB,"mobs",true);
    static final ForgeConfigSpec.BooleanValue ARROW_OVERLAY = toggle(ARROWS,"overlay",true);
    static final ForgeConfigSpec.BooleanValue ARMOR_ALWAYS = toggle(DURABILITY,"alwaysVisible",false), ARMOR_HANDS = toggle(DURABILITY,"includeHands",false);
    static final Gear ARMOR_GEAR = gear(DURABILITY, false), HAND_GEAR = gear(HELD, true);
    // Keep r16 preferences intact when switching back to the panel style.
    static final ForgeConfigSpec.BooleanValue CLASSIC_HANDS = toggle(DURABILITY,"classicHands",false);
    static final Gear CLASSIC_GEAR = new Gear(ARMOR_GEAR.icon(),toggle(DURABILITY,"classicName",true),
            ARMOR_GEAR.durability(),ARMOR_GEAR.undamaged(),ARMOR_GEAR.percentage(),choice(DURABILITY,"classicBars",Bars.LARGE),
            ARMOR_GEAR.warn1(),ARMOR_GEAR.warn2(),ARMOR_GEAR.warn3());
    static final ForgeConfigSpec.BooleanValue HAND_OFFHAND = toggle(HELD,"offhand",false), HAND_NONTOOLS = toggle(HELD,"allItems",false);
    static final ForgeConfigSpec.IntValue PICKUP_TIME = number(PICKUP,"fadeAfter",4,1,60,1), PICKUP_COUNT = number(PICKUP,"maxStacks",11,1,25,1);
    static final ForgeConfigSpec.BooleanValue XP_TOTAL = toggle(XP,"totalXp",false), XP_LIFE = toggle(XP,"lifeXp",false);
    static final ForgeConfigSpec.BooleanValue EFFECT_TIME = toggle(POTIONS,"duration",false), EFFECT_HIDE_VANILLA = toggle(POTIONS,"hideDefault",true);
    static final ForgeConfigSpec.IntValue BLOOD_DENSITY = number(BLOOD,"density",2,1,4,1), WATER_DENSITY = number(WATER,"density",2,1,4,1);
    static final ForgeConfigSpec.BooleanValue HIDE_MOUNT_FOOD = toggle(FOOD,"hideMount",true), HIDE_MOUNT_XP = toggle(EXPERIENCE,"hideMount",true),
            BORDER_WARNING = toggle(VIGNETTE,"borderWarning",true);
   static final ForgeConfigSpec.BooleanValue PORTAL_PARTICLES = toggle(PORTAL,"portalParticles",true);
    static final ForgeConfigSpec.EnumValue<Attack> CROSSHAIR_ATTACK = choice(CROSSHAIR,"attack",Attack.VANILLA);

    record Gear(ForgeConfigSpec.BooleanValue icon, ForgeConfigSpec.BooleanValue name, ForgeConfigSpec.BooleanValue durability,
                ForgeConfigSpec.BooleanValue undamaged, ForgeConfigSpec.BooleanValue percentage, ForgeConfigSpec.EnumValue<Bars> bars,
                ForgeConfigSpec.IntValue warn1, ForgeConfigSpec.IntValue warn2, ForgeConfigSpec.IntValue warn3) {}
    private static Gear gear(Widget w, boolean hand) {
        return new Gear(toggle(w,"showItem",true), toggle(w,"showName",hand), toggle(w,"durability",true),
                toggle(w,"undamaged",true), toggle(w,"percentage",false), choice(w,"bars",hand ? Bars.LARGE : Bars.NONE),
                number(w,"warning1",45,0,100,5), number(w,"warning2",25,0,100,5), number(w,"warning3",10,0,100,5));
    }

    static {
        // Legacy priorities, with equal-priority elements in registration order.
        List<Widget> defaults = List.of(COMPASS, COORDINATES, BIOME, GAME_TIME, MOB, LOCAL_TIME,
                DURABILITY, BLOCK, BLOOD, CONNECTION, DISTANCE, FPS, INVENTORY, HEAL, HORSE, LIGHT,
                PICKUP, PLAYER, SATURATION, SIGN, WATER, POTIONS, ARROWS, CPS, XP, HELD);
        Map<Widget,Integer> colors = new LinkedHashMap<>();
        for (Widget w : new Widget[]{COORDINATES, CPS, CONNECTION, LATENCY, TPS, MSPT, BLOCK, COMPASS, PLAYER, SPEED, WEATHER, ELYTRA_FLIGHT}) colors.put(w, 0x90E9FF);
        for (Widget w : new Widget[]{GAME_TIME, LIGHT, SATURATION, DISTANCE, HORSE, SIGN, SOLAR_TERM}) colors.put(w, 0xFFD479);
        for (Widget w : new Widget[]{BIOME, FPS, HEAL, XP, MOB, SEASON}) colors.put(w, 0xA6F596);
        colors.put(LOCAL_TIME, 0xCEB9FF); colors.put(INVENTORY, 0xFF6969); colors.put(MOON_PHASE, 0xFFFFFF);
        colors.forEach((w, color) -> COLORS.put(w, number(w,"color",color,0,0xFFFFFF,1)));
        for (Widget w : Widget.values()) {
            if (w.group != HudSettings.Group.VANILLA && w.group != HudSettings.Group.EXTRA) {
                int priority = switch (w) {
                    case SPEED, ELYTRA_FLIGHT -> defaults.indexOf(COORDINATES);
                    case MOON_PHASE, WEATHER, SEASON, SOLAR_TERM -> defaults.indexOf(GAME_TIME);
                    case LATENCY, TPS, MSPT -> defaults.indexOf(CONNECTION);
                    default -> defaults.indexOf(w);
                };
                PRIORITIES.put(w, HudSettings.BUILDER.defineInRange(path(w,"drawOrder"),priority,0,Widget.values().length + 2));
            }
            if (w.x != null) {
                if (w.group != HudSettings.Group.VANILLA) {
                    CLASSIC_COLORS.put(w,number(w,"classicColor",0xFFFFFF,0,0xFFFFFF,1));
                    if (!COLORS.containsKey(w)) COLORS.put(w,number(w,"color",w == ARROWS ? 0x90E9FF : 0xA6F596,0,0xFFFFFF,1));
                }
                ALIGNMENTS.put(w, choice(w,"contentAlign",Align.AUTO));
                PARENTS.put(w, choice(w,"attachTo",Attachment.NONE));
            }
        }
        for (Widget w : new Widget[]{HEALTH, ARMOR, FOOD, AIR, MOUNT}) SIDES.put(w, choice(w,"barSide",Side.AUTO));
    }

    // Keep the original enum order for ties. Read the priorities once per frame so
    // profile changes and live config reloads also invalidate the sorted list.
    private static final Widget[] ORDERED_WIDGETS = PRIORITIES.keySet().toArray(Widget[]::new);
    private static final int[] LAST_PRIORITY = new int[Widget.values().length];
    private static List<Widget> paintOrder;

    static List<Widget> paintOrder() {
        boolean changed = paintOrder == null;
        for (Widget widget : ORDERED_WIDGETS) {
            int priority = PRIORITIES.get(widget).get();
            if (LAST_PRIORITY[widget.ordinal()] != priority) {
                LAST_PRIORITY[widget.ordinal()] = priority;
                changed = true;
            }
        }
        if (changed) {
            var order = new ArrayList<>(List.of(ORDERED_WIDGETS));
            order.sort(java.util.Comparator.comparingInt(w -> LAST_PRIORITY[w.ordinal()]));
            paintOrder = List.copyOf(order);
        }
        return paintOrder;
    }

    static void init() {}
    static boolean vanillaEffectIconsReplaced() { return POTIONS.on() && EFFECT_HIDE_VANILLA.get(); }
    static List<Option> options(Widget w) { return w == null ? GLOBAL : WIDGETS.getOrDefault(w,List.of()); }
    static ForgeConfigSpec.IntValue palette(Widget w) { return (CLASSIC.get() ? CLASSIC_COLORS : COLORS).get(w); }
    static int color(Widget w, int fallback) { var v = palette(w); return v == null ? fallback : v.get(); }
    static void setAlign(Widget w, Align align) { ALIGNMENTS.get(w).set(align); }
    static void setParent(Widget w, Attachment parent) { PARENTS.get(w).set(parent); }
    static boolean validParent(Widget child, Attachment candidate) {
        Widget p = candidate.widget();
        if (p == null) return true;
        if (child.group == HudSettings.Group.VANILLA && p.group != HudSettings.Group.VANILLA) return false;
        for (int depth = 0; p != null; depth++) {
            if (p == child || depth >= PARENTS.size()) return false;
            p = attachment(p).widget();
        }
        return true;
    }
    static ForgeConfigSpec.IntValue priority(Widget w) { return PRIORITIES.get(w); }
    static Align align(Widget w) { var v = ALIGNMENTS.get(w); return v == null ? Align.AUTO : v.get(); }
    static Side side(Widget w) { var v = SIDES.get(w); return v == null ? Side.AUTO : v.get(); }
    static Attachment attachment(Widget w) { var v = PARENTS.get(w); return v == null ? Attachment.NONE : v.get(); }
    static void detach(Widget w) { var v = PARENTS.get(w); if (v != null) v.set(Attachment.NONE); }
    private static String path(Widget w, String key) { return "options." + (w == null ? "global" : w.key) + "." + key; }
    private static void add(Widget w, Option option) { (w == null ? GLOBAL : WIDGETS.computeIfAbsent(w,k -> new ArrayList<>())).add(option); }
    private static ForgeConfigSpec.BooleanValue toggle(Widget w,String key,boolean def) {
        var v = HudSettings.BUILDER.define(path(w,key),def); add(w,new Option(key,v,0,0,0)); return v;
    }
    private static ForgeConfigSpec.IntValue number(Widget w,String key,int def,int min,int max,int step) {
        var v = HudSettings.BUILDER.defineInRange(path(w,key),def,min,max); add(w,new Option(key,v,min,max,step)); return v;
    }
    private static <E extends Enum<E>> ForgeConfigSpec.EnumValue<E> choice(Widget w,String key,E def) {
        var v = HudSettings.BUILDER.defineEnum(path(w,key),def); add(w,new Option(key,v,0,0,0)); return v;
    }
    private HudOptions() {}
}
