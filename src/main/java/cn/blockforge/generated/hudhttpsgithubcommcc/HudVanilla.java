package cn.blockforge.generated.hudhttpsgithubcommcc;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.PlayerTeam;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudCanvas.Box;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Anchor;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import java.util.EnumSet;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.*;

@EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class HudVanilla {
    private static final java.util.Map<String, ResourceLocation> SPRITES = new java.util.HashMap<>();
    static ResourceLocation sprite(String path) {
        return SPRITES.computeIfAbsent(path, key -> ResourceLocation.withDefaultNamespace("hud/" + key));
    }

    // These options affect calls inside vanilla layers, rather than the whole layer.
    public static boolean hideVignette() { return ClientHud.active() && !VIGNETTE.on(); }
    public static boolean hideBorderWarning() { return ClientHud.active() && !BORDER_WARNING.get(); }
    public static boolean hideHelmet() { return ClientHud.active() && !HELMET.on(); }
    public static boolean hidePortal() { return ClientHud.active() && !PORTAL.on(); }
    public static boolean hidePortalParticles() { return ClientHud.active() && !PORTAL_PARTICLES.get(); }
    public static boolean showFoodWhileRiding() { return ClientHud.active() && !HIDE_MOUNT_FOOD.get(); }
    public static boolean showExperienceWhileRiding() { return ClientHud.active() && !HIDE_MOUNT_XP.get(); }

    static void drawSprite(GuiGraphics g, String path, int x, int y, int w, int h) {
        g.blitSprite(sprite(path), x, y, w, h);
    }

    static void drawProgress(GuiGraphics g, String path, int w, int h, int u, int v, int x, int y, int fillW, int fillH) {
        g.blitSprite(sprite(path), w, h, u, v, x, y, fillW, fillH);
    }

    static void registerLayers(RegisterGuiLayersEvent event) {
        Widget.values();
        HudSettings.VANILLA.forEach((id, widget) -> event.wrapLayer(id,
                original -> (graphics, partial) -> adjust(widget, original, graphics, partial)));
        event.wrapLayer(VanillaGuiLayers.EXPERIENCE_LEVEL,
                original -> (graphics, partial) -> adjust(EXPERIENCE, original, graphics, partial));
    }

    private static final java.util.EnumMap<Widget, Box> occupied = new java.util.EnumMap<>(Widget.class);

    static void reserve(HudPacking packing) {
        occupied.forEach((widget, box) -> packing.reserve(box, manuallyPositioned(widget)));
    }

    static boolean manuallyPositioned(Widget widget) {
        return widget.anchor() != Anchor.AUTO || widget.dx() != 0 || widget.dy() != 0
                || attachment(widget) != Attachment.NONE
                || widget == OFFHAND && HOTBAR.on() && manuallyPositioned(HOTBAR);
    }

    static boolean reservesSpace(Widget widget) {
        return switch (widget) {
            case HEALTH, ARMOR, AIR, MOUNT, FOOD, HOTBAR, OFFHAND, EXPERIENCE, JUMP, POTION_ICONS -> true;
            case CROSSHAIR, SCOREBOARD -> widget.anchor() != Anchor.AUTO || widget.dx() != 0 || widget.dy() != 0
                    || attachment(widget) != Attachment.NONE;
            default -> false;
        };
    }

    static final Widget[] SURVIVAL_BARS = { HEALTH, ARMOR, FOOD, AIR, MOUNT };
    private static final Box[] survivalBars = new Box[SURVIVAL_BARS.length];
    private static int barCount;
    private static Box health;

    static Box healthBox(Minecraft mc, int width, int height) {
        return health != null ? health : previewBox(HEALTH,mc,width,height);
    }

    // Heights already include extra heart rows, armor, air and mount health.
    static int bottomClearance(int height, int x, int width) {
        int space = HOTBAR.on() && !manuallyPositioned(HOTBAR) ? 22 : 0;
        for (Widget widget : SURVIVAL_BARS) {
            Box b = occupied.get(widget);
            // Moved bars are handled by packing, not by reserving the whole area below them.
            if (b != null && !manuallyPositioned(widget) && b.y() >= height / 2 && b.x() < x + width && b.x() + b.width() > x)
                space = Math.max(space, height - b.y());
        }
        return space;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void avoidBars(CustomizeGuiOverlayEvent.Chat event) {
        Minecraft mc = Minecraft.getInstance();
        // Open chat uses vanilla screen coordinates for clicking links and message tags.
        if (barCount == 0 || mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen) return;
        int right = event.getPosX() + mc.gui.getChat().getWidth() + 12;
        int bottom = event.getPosY();
        for (int i = 0; i < barCount; i++) {
            Box bar = survivalBars[i];
            if (bar.x() < right && bar.x() + bar.width() > event.getPosX()
                    && bar.y() >= event.getWindow().getGuiScaledHeight() / 2) {
                bottom = Math.min(bottom, bar.y() - 4);
            }
        }
        event.setPosY(bottom);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beginFrame(RenderGuiEvent.Pre event) {
        barCount = 0;
        occupied.clear();
        health = null;
        // The layout screen draws its own HUD. Skip the gameplay GUI without hiding the world.
        if (Minecraft.getInstance().screen instanceof HudLayoutScreen) event.setCanceled(true);
    }

    private static void adjust(Widget widget, LayeredDraw.Layer original, GuiGraphics graphics, DeltaTracker partial) {
        Minecraft mc = Minecraft.getInstance();
        Runnable draw = () -> original.render(graphics, partial);
        if (mc.player == null || !ClientHud.active()) {
            draw.run();
            return;
        }
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        boolean drawCustom = !(HIDE_DEBUG.get() && ClientHud.debugVisible(mc));
        if (widget == POTION_ICONS && drawCustom && vanillaEffectIconsReplaced()) return;
        if (widget == ITEM_NAME && drawCustom && !mc.player.isSpectator() && coverItemName(mc.player.getMainHandItem())) return;

        float zoom = widget.zoom();
        boolean separate = widget == HOTBAR && !mc.player.isSpectator() && mc.getCameraEntity() instanceof Player
                && (!widget.on() || !OFFHAND.on() || OFFHAND.anchor() != Anchor.AUTO || attachment(OFFHAND) != Attachment.NONE
                    || OFFHAND.dx() != 0 || OFFHAND.dy() != 0 || OFFHAND.zoom() != 1F || zoom != 1F);
        if (!widget.on() && !separate) return;
        boolean adjusted = widget.anchor() != Anchor.AUTO || widget.dx() != 0 || widget.dy() != 0 || zoom != 1F
                || side(widget) != Side.AUTO || attachment(widget) != Attachment.NONE
                || widget == EXPERIENCE && !HIDE_MOUNT_XP.get() && mc.player.jumpableVehicle() != null;
        boolean reserve = widget.on() && reservesSpace(widget) && visible(widget, mc);
        boolean bar = reserve && (widget == HEALTH || widget == ARMOR || widget == FOOD || widget == AIR || widget == MOUNT);
        Box base = widget.on() && (adjusted || separate || reserve) ? baseBox(widget, mc, width, height) : null;
        Box placed = base == null ? null : previewPosition(widget, base, mc, width, height, EnumSet.noneOf(Widget.class));
        if (reserve) occupied.put(widget, placed);
        if (widget == HOTBAR && OFFHAND.on() && mc.getCameraEntity() instanceof Player player
                && !mc.player.isSpectator() && !player.getOffhandItem().isEmpty()) {
            occupied.put(OFFHAND, previewBox(OFFHAND, mc, width, height));
        }
        if (bar && barCount < survivalBars.length) {
            survivalBars[barCount++] = placed;
            if (widget == HEALTH) health = placed;
        }
        if (separate) {
            if (!mc.options.hideGui && mc.getCameraEntity() instanceof Player player) {
                Box off = occupied.get(OFFHAND);
                drawHotbar(graphics, mc, player, width, height, placed, off, partial.getGameTimeDeltaPartialTick(false));
            }
            return;
        }
        if (widget == CROSSHAIR && CROSSHAIR_ATTACK.get() != Attack.VANILLA && !mc.player.isSpectator()
                && !ClientHud.debugVisible(mc) && visible(widget, mc)) {
            draw = () -> drawCrosshair(graphics, mc, width, height);
        }
        if (base != null && (zoom != 1F || base.x() != placed.x() || base.y() != placed.y())) {
            HudPosition.draw(graphics, base, placed, zoom, draw);
        } else {
            draw.run();
        }
    }

    static boolean coverItemName(ItemStack mainHand) {
        return CLASSIC.get() && HELD.on() && ITEM_NAME.anchor() == Anchor.AUTO && ITEM_NAME.dx() == 0 && ITEM_NAME.dy() == 0
                && attachment(ITEM_NAME) == Attachment.NONE && HELD.anchor() == Anchor.AUTO && attachment(HELD) == Attachment.NONE
                && HELD.dx() == 0 && HELD.dy() == 0 && HAND_GEAR.name().get() && (HAND_NONTOOLS.get() || mainHand.isDamageableItem());
    }

    static Box previewBox(Widget widget, Minecraft mc, int w, int h) {
        Box base = baseBox(widget, mc, w, h);
        if (widget.anchor() != Anchor.FREE) {
            if (widget == ARMOR) base = new Box(base.x(), h - (HEALTH.on() ? 49 : 39), base.width(), base.height());
            if (widget == AIR) base = new Box(base.x(), h - (FOOD.on() ? 49 : 39), base.width(), base.height());
        }
        return previewPosition(widget,base,mc,w,h,java.util.EnumSet.noneOf(Widget.class));
    }

    private static Box previewPosition(Widget widget,Box base,Minecraft mc,int w,int h,java.util.EnumSet<Widget> visited) {
        return previewPosition(widget,base,w,h,visited,key -> baseBox(key,mc,w,h),
                mc.player != null && mc.player.jumpableVehicle() != null);
    }

    static Box editorPosition(Widget widget, int w, int h, java.util.function.Function<Widget,Box> bases, boolean riding) {
        return previewPosition(widget,bases.apply(widget),w,h,java.util.EnumSet.noneOf(Widget.class),bases,riding);
    }

    private static Box previewPosition(Widget widget,Box base,int w,int h,java.util.EnumSet<Widget> visited,
                                       java.util.function.Function<Widget,Box> bases,boolean riding) {
        Box box = position(widget,base,w,h);
        if (widget == EXPERIENCE && widget.anchor() == Anchor.AUTO && !HIDE_MOUNT_XP.get() && JUMP.on() && riding) {
            Box jump = position(JUMP,bases.apply(JUMP),w,h);
            if (box.x() < jump.x() + jump.width() && box.x() + box.width() > jump.x()
                    && box.y() < jump.y() + jump.height() && box.y() + box.height() > jump.y())
                box = new Box(box.x(),Math.max(0,jump.y() - box.height() - 2),box.width(),box.height());
        }
        if (visited.add(widget) && widget.anchor() != Anchor.FREE && attachment(widget) != Attachment.NONE) {
            Widget parent = Widget.valueOf(attachment(widget).name());
            if (parent.group == HudSettings.Group.VANILLA && !visited.contains(parent) && parent.on())
                return HudCanvas.attached(widget,previewPosition(parent,bases.apply(parent),w,h,visited,bases,riding),box.width(),box.height(),w,h);
        }
        if (widget == OFFHAND && widget.anchor() == Anchor.AUTO && HOTBAR.on()) {
            Box hotbarBase = bases.apply(HOTBAR);
            Box hotbar = visited.contains(HOTBAR) ? position(HOTBAR,hotbarBase,w,h)
                    : previewPosition(HOTBAR,hotbarBase,w,h,visited,bases,riding);
            boolean left = base.x() < w / 2;
            int x = left ? hotbar.x() - box.width() : hotbar.x() + hotbar.width();
            int y = hotbar.y() + hotbar.height() + 1 - box.height();
            return new Box(x + widget.dx(), y + widget.dy(), box.width(), box.height());
        }
        return box;
    }

    private static Box position(Widget widget, Box base, int w, int h) {
        float zoom = widget.zoom();
        int width = HudPosition.extent(base.width(), zoom), height = HudPosition.extent(base.height(), zoom);
        if (widget.anchor() == Anchor.FREE) return HudPosition.free(widget, w, h, width, height);
        if (widget.anchor() == Anchor.RELATIVE || widget.anchor() == Anchor.ABSOLUTE)
            return HudPosition.precise(widget,null,width,height,w,h);
        Anchor a = widget.anchor();
        if (a != Anchor.AUTO) {
            int col = (a.ordinal() - 1) % 3, row = (a.ordinal() - 1) / 3;
            return new Box((col == 0 ? 3 : col == 1 ? (w - width) / 2 : w - width - 3) + widget.dx(),
                    (row == 0 ? 3 : row == 1 ? (h - height) / 2 : h - height - 3) + widget.dy(),width,height);
        }
        Side side = side(widget);
        if (side != Side.AUTO) return new Box((w / 2 + (side == Side.LEFT ? -91 : 91 - width)) + widget.dx(),base.y() + base.height() - height + widget.dy(),width,height);
        if (zoom == 1F) return HudPosition.offset(base, widget.dx(), widget.dy());
        int dw = base.width() - width, dh = base.height() - height;
        int x = base.x() + switch (widget) {
            case HOTBAR, JUMP, EXPERIENCE, ITEM_NAME -> dw / 2;
            case CROSSHAIR -> dw / 2;
            case FOOD, AIR, MOUNT, SCOREBOARD, POTION_ICONS -> dw;
            case OFFHAND -> base.x() < w / 2 ? dw : 0;
            default -> 0;
        };
        int y = base.y() + switch (widget) {
            case POTION_ICONS -> 0;
            case SCOREBOARD, CROSSHAIR -> dh / 2;
            default -> dh;
        };
        return new Box(x + widget.dx(), y + widget.dy(), width, height);
    }

    private static Box baseBox(Widget widget, Minecraft mc, int w, int h) {
        Player p = mc.getCameraEntity() instanceof Player camera ? camera : mc.player;
        int leftHeight = Math.max(39, mc.gui.leftHeight);
        int rightHeight = Math.max(39, mc.gui.rightHeight);
        int cx = w / 2;
        var mount = p != null && p.getVehicle() instanceof LivingEntity riding && riding.showVehicleHealth() ? riding : null;
        return switch (widget) {
            case HOTBAR -> new Box(cx - 91, h - 22, 182, 22);
            case CROSSHAIR -> new Box(cx - 7,h / 2 - 7,15,15);
            case OFFHAND -> new Box(p != null && p.getMainArm() == HumanoidArm.LEFT ? cx + 91 : cx - 120, h - 23, 29, 24);
            case HEALTH -> {
                int rows = p == null ? 1 : Math.max(1, Mth.ceil((p.getMaxHealth() + p.getAbsorptionAmount()) / 20F));
                int extra = (rows - 1) * Math.max(3, 12 - rows);
                yield new Box(cx - 91, h - leftHeight - extra, 81, 9 + extra);
            }
            case ARMOR -> new Box(cx - 91, h - leftHeight, 81, 9);
            case FOOD -> new Box(cx + 10, h - rightHeight, 81, 9);
            case AIR -> new Box(cx + 10, h - rightHeight, 81, 9);
            case MOUNT -> {
                int rows = mount == null ? 1 : Mth.clamp(Mth.ceil(mount.getMaxHealth() / 20F), 1, 3);
                yield new Box(cx + 10, h - rightHeight - (rows - 1) * 10, 81, 9 + (rows - 1) * 10);
            }
            case JUMP -> new Box(cx - 91, h - 29, 182, 5);
            case EXPERIENCE -> p != null && p.experienceLevel > 0 ? new Box(cx - 91, h - 35, 182, 11)
                    : new Box(cx - 91, h - 29, 182, 5);
            case ITEM_NAME -> {
                int length = p == null || p.getMainHandItem().isEmpty() ? mc.font.width(widget.label())
                        : mc.font.width(p.getMainHandItem().getHoverName());
                int y = h - 59;
                if (mc.gameMode != null && !mc.gameMode.canHurtPlayer()) y += 14;
                yield new Box((w - length) / 2 - 2, y - 2, length + 4, 13);
            }
            case SCOREBOARD -> scoreboardBox(mc, w, h);
            case POTION_ICONS -> {
                int good = 0, bad = 0;
                if (p != null) for (var effect : p.getActiveEffects()) {
                    if (!effect.showIcon()) continue;
                    if (effect.getEffect().value().isBeneficial()) good++; else bad++;
                }
                int slots = Math.max(1, Math.max(good, bad));
                int y = mc.isDemo() ? 16 : 1;
                int size = good > 0 && bad > 0 ? 50 : 24;
                yield new Box(w - slots * 25, y + (good == 0 && bad > 0 ? 26 : 0), slots * 25 - 1, size);
            }
            default -> throw new IllegalArgumentException(widget.name());
        };
    }

    static net.minecraft.world.scores.Objective sidebar(Minecraft mc) {
        if (mc.level == null || mc.player == null) return null;
        var board = mc.level.getScoreboard();
        var team = board.getPlayersTeam(mc.player.getScoreboardName());
        var slot = team == null ? null : DisplaySlot.teamColorToSlot(team.getColor());
        var colored = slot == null ? null : board.getDisplayObjective(slot);
        return colored == null ? board.getDisplayObjective(DisplaySlot.SIDEBAR) : colored;
    }

    private static Box scoreboardBox(Minecraft mc, int w, int h) {
        var objective = sidebar(mc);
        if (objective == null) return new Box(w - 81, h / 2 - 25, 80, 50);
        var board = objective.getScoreboard();
        var scores = sidebarScores(objective);
        var numberFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        int length = mc.font.width(objective.getDisplayName());
        for (var score : scores) {
            var player = PlayerTeam.formatNameForTeam(board.getPlayersTeam(score.owner()), score.ownerName());
            int valueWidth = mc.font.width(score.formatValue(numberFormat));
            length = Math.max(length, mc.font.width(player) + (valueWidth > 0 ? mc.font.width(": ") + valueWidth : 0));
        }
        int rows = scores.size();
        int bottom = h / 2 + rows * 3;
        return new Box(w - length - 5, bottom - (rows + 1) * 9 - 1, length + 4, (rows + 1) * 9 + 1);
    }

    static java.util.List<PlayerScoreEntry> sidebarScores(net.minecraft.world.scores.Objective objective) {
        return objective.getScoreboard().listPlayerScores(objective).stream().filter(s -> !s.isHidden())
                .sorted(java.util.Comparator.comparingInt(PlayerScoreEntry::value).reversed()
                        .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER)).limit(15).toList();
    }

    private static boolean visible(Widget widget, Minecraft mc) {
        Player p = mc.getCameraEntity() instanceof Player camera ? camera : mc.player;
        if (widget == SCOREBOARD) return sidebar(mc) != null;
        if (widget == POTION_ICONS) return p.getActiveEffects().stream().anyMatch(effect -> effect.showIcon());
        if (mc.options.hideGui) return false;
        boolean survival = mc.gameMode != null && mc.gameMode.canHurtPlayer() && mc.getCameraEntity() instanceof Player;
        return switch (widget) {
            case HOTBAR -> !p.isSpectator() && mc.getCameraEntity() instanceof Player;
            case CROSSHAIR -> mc.options.getCameraType().isFirstPerson();
            case HEALTH, FOOD -> survival
                    && (widget != FOOD || !HIDE_MOUNT_FOOD.get() || p.getVehicle() == null || !p.getVehicle().showVehicleHealth());
            case ARMOR -> survival && p.getArmorValue() > 0;
            case AIR -> survival && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
            case MOUNT -> survival && p.getVehicle() != null && p.getVehicle().showVehicleHealth();
            case JUMP -> mc.player.jumpableVehicle() != null;
            case EXPERIENCE -> (!HIDE_MOUNT_XP.get() || mc.player.jumpableVehicle() == null) && mc.gameMode != null && mc.gameMode.hasExperience();
            default -> false;
        };
    }

    static boolean arrowOverlay(HudCanvas hud,int arrows) {
        var p = hud.mc.player;
        if (p == null || (hud.preview == null && (hud.mc.options.hideGui || hud.mc.getCameraEntity() != p))) return false;
        boolean drawn = false;
        String text = Integer.toString(arrows);
        int textWidth = hud.font.width(text);
        int color = arrows == 0 ? 0xFF6969 : color(ARROWS,0xFFFFFF);
        if (hud.preview == null ? HOTBAR.on() : hud.preview.visible(HOTBAR)) {
            Box box = hud.vanillaBox(HOTBAR);
            for (int slot = 0; slot < 9; slot++) {
                ItemStack stack = hud.preview == null ? p.getInventory().getItem(slot) : hud.preview.hotbar(slot);
                if (ClientHud.isArrowWeapon(stack))
                    drawn |= drawArrowCounter(hud,text,textWidth,color,box,3 + 20 * slot,3,HOTBAR.zoom());
            }
        }
        ItemStack off = hud.preview == null ? p.getOffhandItem() : hud.preview.gear(net.minecraft.world.entity.EquipmentSlot.OFFHAND);
        if ((hud.preview == null ? OFFHAND.on() : hud.preview.visible(OFFHAND)) && ClientHud.isArrowWeapon(off)) {
            Box box = hud.vanillaBox(OFFHAND);
            boolean left = hud.preview == null ? p.getMainArm() == HumanoidArm.RIGHT : hud.preview.offhandLeft;
            drawn |= drawArrowCounter(hud,text,textWidth,color,box,left ? 3 : 10,4,OFFHAND.zoom());
        }
        return drawn;
    }

    private static boolean drawArrowCounter(HudCanvas hud,String text,int textWidth,int color,Box bar,int itemX,int itemY,float barZoom) {
        int left = bar.x() + Math.round(itemX * barZoom);
        int right = bar.x() + Math.round((itemX + 16) * barZoom);
        int top = bar.y() + Math.round(itemY * barZoom);
        if (right <= 0 || left >= hud.width || top >= hud.height || top + 16 * barZoom <= 0) return false;
        float zoom = barZoom * Math.min(ARROWS.zoom(),18F / Math.max(1,textWidth));
        int w = HudPosition.extent(textWidth,zoom), h = HudPosition.extent(hud.font.lineHeight,zoom);
        int x = Mth.clamp(right - w,0,Math.max(0,hud.width - w));
        int y = Mth.clamp(top - Math.round(2 * barZoom),0,Math.max(0,hud.height - h));
        var pose = hud.g.pose();
        pose.pushPose();
        try {
            // Paint over the hotbar item without writing depth that could block the chat drawn next.
            hud.g.flush();
            pose.translate(x,y,0);
            pose.scale(zoom,zoom,1);
            hud.font.drawInBatch(text,0,0,0xFF000000 | color,true,pose.last().pose(),hud.g.bufferSource(),
                    Font.DisplayMode.SEE_THROUGH,0,LightTexture.FULL_BRIGHT);
            hud.g.flush();
        } finally {
            pose.popPose();
        }
        return true;
    }

    private static void drawCrosshair(GuiGraphics g,Minecraft mc,int width,int height) {
        int x = width / 2, y = height / 2;
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
        try {
            drawSprite(g, "crosshair", x - 7, y - 7, 15, 15);
            Attack mode = CROSSHAIR_ATTACK.get();
            if (mode == Attack.OFF) return;
            float strength = mc.player.getAttackStrengthScale(0F);
            if (strength < 1F) {
                int progress = (int)(strength * 17);
                drawSprite(g, "crosshair_attack_indicator_background", x - 8, y + 9, 16, 4);
                if (progress > 0) drawProgress(g, "crosshair_attack_indicator_progress", 16, 4, 0, 0, x - 8, y + 9, progress, 4);
            } else if (mode == Attack.COOLDOWN_AND_READY && mc.crosshairPickEntity instanceof LivingEntity target && target.isAlive()
                    && mc.player.getCurrentItemAttackStrengthDelay() > 5F) {
                drawSprite(g, "crosshair_attack_indicator_full", x - 8, y + 9, 16, 16);
            }
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void drawHotbar(GuiGraphics g, Minecraft mc, Player player, int w, int h, Box hotbar, Box offBox, float partial) {
        boolean left = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        if (hotbar != null) {
            Box base = baseBox(HOTBAR, mc, w, h);
            HudPosition.draw(g, base, hotbar, HOTBAR.zoom(), () -> drawMainSlots(g, mc, player, base, left, partial));
        }
        ItemStack off = player.getOffhandItem();
        if (OFFHAND.on() && !off.isEmpty()) {
            Box base = baseBox(OFFHAND, mc, w, h);
            HudPosition.draw(g, base, offBox, OFFHAND.zoom(), () -> {
                RenderSystem.enableBlend();
                g.pose().pushPose();
                try {
                    g.pose().translate(0, 0, -90);
                    drawSprite(g, left ? "hotbar_offhand_left" : "hotbar_offhand_right", base.x(), base.y(), 29, 24);
                } finally {
                    g.pose().popPose();
                }
                renderSlot(g, mc, player, off, base.x() + (left ? 3 : 10), base.y() + 4, 10, partial);
            });
        }
        RenderSystem.enableBlend();
    }

    private static void drawMainSlots(GuiGraphics g, Minecraft mc, Player player, Box base, boolean left, float partial) {
        int hx = base.x(), hy = base.y();
        g.pose().pushPose();
        try {
            g.pose().translate(0, 0, -90);
            drawSprite(g, "hotbar", hx, hy, 182, 22);
            drawSprite(g, "hotbar_selection", hx - 1 + 20 * player.getInventory().selected, hy - 1, 24, 23);
        } finally {
            g.pose().popPose();
        }
        for (int i = 0; i < 9; i++) renderSlot(g, mc, player, player.getInventory().getItem(i), hx + 3 + 20 * i, hy + 3, i + 1, partial);
        RenderSystem.enableBlend();
        if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            float strength = player.getAttackStrengthScale(0F);
            if (strength < 1F) {
                int ax = left ? hx + 188 : hx - 22, ay = hy + 2;
                int progress = (int)(strength * 19);
                drawSprite(g, "hotbar_attack_indicator_background", ax, ay, 18, 18);
                if (progress > 0) drawProgress(g, "hotbar_attack_indicator_progress", 18, 18,
                        0, 18 - progress, ax, ay + 18 - progress, 18, progress);
            }
        }
    }

    private static void renderSlot(GuiGraphics g, Minecraft mc, Player player, ItemStack stack, int x, int y, int seed, float partial) {
        if (stack.isEmpty()) return;
        float pop = stack.getPopTime() - partial;
        if (pop > 0) {
            float scale = 1 + pop / 5;
            g.pose().pushPose();
            g.pose().translate(x + 8, y + 12, 0);
            g.pose().scale(1 / scale, (scale + 1) / 2, 1);
            g.pose().translate(-x - 8, -y - 12, 0);
        }
        try {
            g.renderItem(player, stack, x, y, seed);
        } finally {
            if (pop > 0) g.pose().popPose();
        }
        g.renderItemDecorations(mc.font, stack, x, y);
    }
}
