package cn.blockforge.generated.hudhttpsgithubcommcc;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.*;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientHud {
    static final KeyMapping SETTINGS = new KeyMapping("key.betterhud.settings", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, "Better HUD-Reborn");
    static final KeyMapping TOGGLE = new KeyMapping("key.betterhud.toggle",KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN,"Better HUD-Reborn");
    static boolean active() { return MASTER.get(); }
    private static final EquipmentSlot[] BOTTOM_UP = {
        EquipmentSlot.OFFHAND, EquipmentSlot.MAINHAND, EquipmentSlot.FEET,
        EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };
    private static final EquipmentSlot[] TOP_DOWN = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND };
    private static final HudClock GAME_CLOCK = new HudClock(false), LOCAL_CLOCK = new HudClock(true);
    private static final ItemStack ARROW_ICON = new ItemStack(Items.ARROW), BED_ICON = new ItemStack(Items.RED_BED);
    private static final Matrix4f READOUT_DEPTH = new Matrix4f().translation(0, 0, 12).scale(1, 1, 0.1F);

    @SubscribeEvent public static void configure(FMLConstructModEvent event) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, HudSettings.spec(), "betterhud-client.toml");
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(HudScreen::new));
    }
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(SETTINGS); event.register(TOGGLE); }
    @SubscribeEvent public static void register(RegisterGuiOverlaysEvent event) {
        event.registerBelow(VanillaGuiOverlay.CHAT_PANEL.id(), "readouts",
                (gui, graphics, partialTick, width, height) -> draw(gui, graphics, width, height));
    }
    private static void draw(ForgeGui gui, GuiGraphics graphics, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen instanceof HudLayoutScreen
                || !active() || mc.options.hideGui || (HIDE_DEBUG.get() && mc.options.renderDebug)) return;
        graphics.flush();
        gui.setupOverlayRenderState(true, true);
        try {
            drawReadouts(graphics, width, height, null);
        } finally {
            gui.setupOverlayRenderState(true, true);
        }
    }

    static void drawPreview(GuiGraphics graphics, int width, int height, HudLayoutScreen editor) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        drawReadouts(graphics, width, height, editor);
    }

    private static void drawReadouts(GuiGraphics graphics, int width, int height, HudLayoutScreen editor) {
        var pose = graphics.pose();
        pose.pushPose();
        try {
            // Gameplay readouts stay below chat. The workspace has no chat and owns both preview layers.
            if (editor != null) pose.translate(0, 0, 40);
            // Compress only the depth range, without changing lighting normals on item icons.
            pose.mulPoseMatrix(READOUT_DEPTH);
            HudCanvas hud = new HudCanvas(graphics, width, height, editor);
            if (editor == null) HudEffects.render(hud);
            readouts(hud);
            if (!(hud.preview == null ? hud.mc.player.isSpectator() : hud.preview.spectator)) {
                gear(hud);
                experience(hud);
                pickups(hud);
            }
            potions(hud);
            HudTarget.render(hud);
            hud.finish();
            graphics.flush();
        } finally {
            pose.popPose();
        }
    }
    private static void readouts(HudCanvas hud) {
        var mc = hud.mc;
        var p = mc.player;
        BlockPos pos = p.blockPosition();
        if (COORDINATES.on()) {
            int precision = PRECISION.get();
            String x = precision == 0 ? "" + pos.getX() : decimal(p.getX(),precision);
            String y = precision == 0 ? "" + pos.getY() : decimal(p.getY(),precision);
            String z = precision == 0 ? "" + pos.getZ() : decimal(p.getZ(),precision);
            int c = color(COORDINATES,0x90E9FF);
            if (SPACED.get()) for (String axis : new String[]{"X: " + x,"Y: " + y,"Z: " + z}) hud.badge(COORDINATES,axis,c);
            else if (CLASSIC.get()) {
                int size = Math.min(150,(int)((hud.width - 10) / COORDINATES.zoom()));
                String coords = "X: " + x + "    Y: " + y + "    Z: " + z;
                if (hud.font.width(coords) > size) hud.badge(COORDINATES,coords,c);
                else hud.row(COORDINATES,size,10,box -> {
                    hud.g.drawString(hud.font,"X: " + x,box.x(),box.y(),c);
                    hud.g.drawCenteredString(hud.font,"Y: " + y,box.x() + size / 2,box.y(),c);
                    hud.g.drawString(hud.font,"Z: " + z,box.x() + size - hud.font.width("Z: " + z),box.y(),c);
                });
            } else hud.line(COORDINATES,x + "  " + y + "  " + z,c);
        }
        if (SPEED.on()) hud.speedometer(HudSpeed.text(),color(SPEED,0x90E9FF));
        if (ELYTRA_FLIGHT.on()) HudElytra.render(hud);
        Required requirement = GAME_REQUIRE.get();
        if (requirement == Required.NONE && CLOCK_REQUIRED.on()) requirement = Required.INVENTORY;
        if (GAME_TIME.on() && requirement.matches(p,Items.CLOCK)) {
            long dayTime = mc.level.getDayTime();
            int tick = (int)Math.floorMod(dayTime,24000L);
            int seconds = (tick * 86400 / 24000 + 21600) % 86400;
            String time = GAME_CLOCK.format(seconds,GAME_24.get(),GAME_SECONDS.get(),"");
            String day = DATE.on() || DAYS.get() ? HudCanvas.text("day",Math.floorDiv(dayTime,24000L) + 1) : "";
            if (!CLASSIC.get() && !day.isEmpty()) time = day + "  " + time;
            boolean sleep = SLEEP.get() && mc.level.dimensionType().bedWorks() && p.isAlive() && !p.isSleeping()
                    && !p.isSpectator() && (mc.level.isThundering() || (tick >= 12542 && tick < 23460));
            if (CLASSIC.get()) hud.clock(GAME_TIME,time,day,sleep ? BED_ICON : ItemStack.EMPTY,color(GAME_TIME,0xFFFFFF));
            else if (sleep) hud.item(GAME_TIME,BED_ICON,time,color(GAME_TIME,0xFFD479));
            else hud.line(GAME_TIME,time,color(GAME_TIME,0xFFD479));
        }
        if (MOON_PHASE.on()) HudMoonPhase.render(hud);
        HudEnvironment.render(hud);
        if (LOCAL_TIME.on()) {
            String date = "";
            if (DATE.on() || LOCAL_DATE.get()) {
                boolean full = FULL_YEAR.get();
                date = switch (DATE_ORDER.get()) {
                    case YMD -> full ? "yyyy-MM-dd" : "yy-MM-dd";
                    case MDY -> full ? "MM/dd/yyyy" : "MM/dd/yy";
                    case DMY -> full ? "dd/MM/yyyy" : "dd/MM/yy";
                };
            }
            String text = LOCAL_CLOCK.format(System.currentTimeMillis() / 1000L,LOCAL_24.get(),LOCAL_SECONDS.get(),date);
            if (CLASSIC.get()) {
                int split = text.indexOf("  ");
                hud.clock(LOCAL_TIME,split < 0 ? text : text.substring(split + 2),split < 0 ? "" : text.substring(0,split),
                        ItemStack.EMPTY,color(LOCAL_TIME,0xFFFFFF));
            } else hud.line(LOCAL_TIME,text,color(LOCAL_TIME,0xCEB9FF));
        }
        if (FPS.on()) {
            String fps = Integer.toString(mc.getFps());
            if (FPS_NUMBER.get()) hud.badge(FPS,fps,color(FPS,0xA6F596)); else hud.line(FPS,fps,color(FPS,0xA6F596));
        }
        if (BIOME.on()) mc.level.getBiome(pos).unwrapKey().ifPresent(key -> {
            String id = key.location().toLanguageKey("biome");
            String name = net.minecraft.client.resources.language.I18n.exists(id) ? Component.translatable(id).getString() : key.location().getPath();
            hud.line(BIOME,name,color(BIOME,0xA6F596));
        });
        if (LIGHT.on()) hud.line(LIGHT,HudCanvas.text("light",mc.level.getBrightness(LightLayer.BLOCK,pos),mc.level.getBrightness(LightLayer.SKY,pos)),color(LIGHT,0xFFD479));
        if (CPS.on()) {
            hud.line(CPS,HudActivity.left() + " / " + HudActivity.right(),color(CPS,0x90E9FF));
            String burst = HudActivity.burst();
            if (burst != null) hud.badge(CPS,burst,color(CPS,0x90E9FF));
        }
        var connection = mc.getConnection();
        if (connection != null && CONNECTION.on()) {
            var server = mc.getCurrentServer();
            var parts = new ArrayList<String>();
            if (!CLASSIC.get()) parts.add(server == null ? HudCanvas.text("singleplayer") : server.name);
            if (SHOW_COUNT.get()) parts.add(HudCanvas.text("online",connection.getOnlinePlayers().size()));
            if (SHOW_ADDRESS.get() && (server != null || CLASSIC.get())) parts.add(server == null ? HudCanvas.text("singleplayer") : server.ip);
            if (CLASSIC.get()) for (String part : parts) hud.badge(CONNECTION,part,color(CONNECTION,0xFFFFFF));
            else hud.line(CONNECTION,String.join(" · ",parts),color(CONNECTION,0x90E9FF));
        }
        if (connection != null && LATENCY.on() && !connection.getConnection().isMemoryConnection()) {
            var info = connection.getPlayerInfo(p.getUUID());
            if (info != null && info.getLatency() >= 0)
                hud.line(LATENCY,HudCanvas.text("latency_value",info.getLatency()),color(LATENCY,0x90E9FF));
        }
        HudTpsClient.render(hud);
        if (SATURATION.on()) hud.line(SATURATION,decimal(p.getFoodData().getSaturationLevel()),color(SATURATION,0xFFD479));
        if (HEAL.on() && p.isAlive() && p.isHurt() && !p.isSpectator() && (p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)
                || (p.getFoodData().getFoodLevel() >= 18 && mc.level.getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION))))
            hud.badge(HEAL,HEAL_MODE.get() == Mode.TEXT ? HudCanvas.text("healing") : "+",color(HEAL,0xA6F596));
        if (INVENTORY.on() && !p.isSpectator() && HudInventory.of(p).full() && (!INV_OFFHAND.get() || !p.getOffhandItem().isEmpty()))
            hud.badge(INVENTORY,HudCanvas.text("inventory_full"),color(INVENTORY,0xFF6969));
    }
    private static void gear(HudCanvas hud) {
        var player = hud.mc.player;
        ItemStack main = gear(hud, EquipmentSlot.MAINHAND), off = gear(hud, EquipmentSlot.OFFHAND);
        if (ARROWS.on()) {
            int arrows = hud.preview == null ? HudInventory.of(player).arrows() : hud.preview.arrows;
            boolean inSlot = ARROW_OVERLAY.get() && HudVanilla.arrowOverlay(hud,arrows);
            if (!inSlot && (arrows > 0 || isArrowWeapon(main) || isArrowWeapon(off)))
                hud.item(ARROWS,ARROW_ICON,Integer.toString(arrows),arrows == 0 ? 0xFF6969 : 0x90E9FF);
        }
        boolean classic = CLASSIC.get();
        if (DURABILITY.on()) for (var slot : classic ? TOP_DOWN : BOTTOM_UP) {
            boolean hand = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
            if (hand && !(classic ? CLASSIC_HANDS : ARMOR_HANDS).get()) continue;
            var stack = gear(hud, slot);
            if (stack.isEmpty()) {
                if (!hand && ARMOR_ALWAYS.get()) hud.badge(DURABILITY,HudCanvas.text("empty_" + slot.getName()),0x9FB4C7);
            } else if (stack.isDamageableItem()) gearRow(hud,DURABILITY,classic ? CLASSIC_GEAR : ARMOR_GEAR,stack,false);
        }
        if (HELD.on()) {
            if (classic && HAND_OFFHAND.get()) gearRow(hud,HELD,HAND_GEAR,off,HAND_NONTOOLS.get());
            gearRow(hud,HELD,HAND_GEAR,main,HAND_NONTOOLS.get());
            if (!classic && HAND_OFFHAND.get()) gearRow(hud,HELD,HAND_GEAR,off,HAND_NONTOOLS.get());
        }
    }
    private static ItemStack gear(HudCanvas hud, EquipmentSlot slot) {
        return hud.preview == null ? hud.mc.player.getItemBySlot(slot) : hud.preview.gear(slot);
    }
    private static void gearRow(HudCanvas hud,HudSettings.Widget widget,Gear options,ItemStack stack,boolean allowOthers) {
        if (stack.isEmpty() || (!allowOthers && !stack.isDamageableItem())) return;
        boolean showDurability = stack.isDamageableItem() && (stack.isDamaged() || options.undamaged().get());
        int max = stack.getMaxDamage(), left = Math.max(0,max - stack.getDamageValue());
        float fraction = max > 0 ? left / (float)max : 0;
        String name = options.name().get() ? stack.getHoverName().getString() + (stack.getCount() > 1 ? " ×" + stack.getCount() : "") : "";
        String durability = showDurability && options.durability().get() ? (options.percentage().get() ? Math.round(fraction * 100) + "%" : left + "/" + max) : "";
        int warnings = max == 0 ? 0 : fraction * 100 <= options.warn3().get() && options.warn3().get() > 0 ? 3
                : fraction * 100 <= options.warn2().get() && options.warn2().get() > 0 ? 2
                : fraction * 100 <= options.warn1().get() && options.warn1().get() > 0 ? 1 : 0;
        if (CLASSIC.get()) {
            hud.classicGear(widget,options.icon().get() ? stack : ItemStack.EMPTY,name,durability,
                    showDurability ? options.bars().get() : Bars.NONE,fraction,warnings);
            return;
        }
        String text = (name + " " + durability + " " + "!".repeat(warnings)).trim();
        boolean bars = showDurability && options.bars().get() != Bars.NONE;
        if (!options.icon().get() && text.isEmpty() && !bars) return;
        hud.decorated(widget,options.icon().get() ? stack : ItemStack.EMPTY,text,warnings >= 2 ? 0xFF6969 : warnings == 1 ? 0xFFD479 : color(widget,0xA6F596),
                bars ? fraction : -1,options.bars().get() == Bars.LARGE);
    }
    static boolean isArrowWeapon(ItemStack stack) {
        return stack.getItem() instanceof ProjectileWeaponItem weapon && weapon.getAllSupportedProjectiles().test(ARROW_ICON);
    }
    private static void pickups(HudCanvas hud) {
        if (PICKUP.on()) for (var entry : hud.preview == null ? HudActivity.pickups() : hud.preview.pickups)
            hud.item(PICKUP,entry.stack(),entry.stack().getHoverName().getString() + " +" + entry.count(),0xA6F596);
    }
    private static void potions(HudCanvas hud) {
        if (!POTIONS.on()) return;
        var activeEffects = hud.preview == null ? hud.mc.player.getActiveEffects() : hud.preview.effects;
        if (CLASSIC.get() && !EFFECT_TIME.get()) {
            for (boolean good : new boolean[]{true,false}) {
                var icons = new ArrayList<net.minecraft.world.effect.MobEffectInstance>();
                for (var effect : activeEffects)
                    if (effect.showIcon() && effect.getEffect().isBeneficial() == good) icons.add(effect);
                int columns = Math.max(1,(int)(hud.width / (POTIONS.zoom() * 38)));
                for (int i = 0; i < icons.size(); i += columns) {
                    var row = icons.subList(i,Math.min(i + columns,icons.size()));
                    hud.row(POTIONS,row.size() * 19 - 1,18,box -> {
                        for (int n = 0; n < row.size(); n++) hud.g.blit(box.x() + 19 * n,box.y(),0,18,18,
                                hud.mc.getMobEffectTextures().get(row.get(n).getEffect()));
                    });
                }
            }
            return;
        }
        for (var effect : activeEffects) {
            if (!effect.showIcon()) continue;
            String name = effect.getEffect().getDisplayName().getString();
            if (effect.getAmplifier() > 0) name += " " + (effect.getAmplifier() + 1);
            if (EFFECT_TIME.get()) name += "  " + MobEffectUtil.formatDuration(effect,1F).getString();
            hud.effect(name,effect);
        }
    }
    private static void experience(HudCanvas hud) {
        var player = hud.mc.player;
        if (!XP.on() || player.isCreative()) return;
        int required = player.getXpNeededForNextLevel();
        int progress = Mth.clamp((int)(player.experienceProgress * required),0,required);
        int c = color(XP,0xA6F596);
        if (hud.preview == null && CLASSIC.get() && XP.anchor() == HudSettings.Anchor.AUTO && attachment(XP) == Attachment.NONE
                && XP.dx() == 0 && XP.dy() == 0 && EXPERIENCE.on() && player.jumpableVehicle() == null) {
            var bar = hud.vanillaBox(EXPERIENCE);
            String left = Integer.toString(progress), right = Integer.toString(required - progress);
            int y = bar.y() + bar.height() - 6;
            hud.fullscreen(XP,() -> {
                hud.g.drawString(hud.font,left,bar.x(),y,c);
                hud.g.drawString(hud.font,right,bar.x() + bar.width() - hud.font.width(right),y,c);
            });
        } else hud.badge(XP,HudCanvas.text("progress",progress,required,required - progress),c);
        if (XP_TOTAL.get()) {
            long level = player.experienceLevel;
            long points = level >= 32 ? (9 * level * level - 325 * level) / 2 + 2220
                    : level >= 17 ? (5 * level * level - 81 * level) / 2 + 360 : level * (level + 6);
            hud.badge(XP,HudCanvas.text("total_xp",points + progress),c);
        }
        if (XP_LIFE.get()) hud.badge(XP,HudCanvas.text("life_xp",player.totalExperience),c);
    }
    static String decimal(double number) { return decimal(number,1); }
    static String decimal(double number,int digits) { return String.format(Locale.ROOT,"%." + digits + "f",number); }
}
