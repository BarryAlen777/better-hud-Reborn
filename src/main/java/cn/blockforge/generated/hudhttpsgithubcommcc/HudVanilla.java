package cn.blockforge.generated.hudhttpsgithubcommcc;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.*;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class HudVanilla {
    static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/gui/widgets.png");
    static final ResourceLocation ICONS = new ResourceLocation("minecraft", "textures/gui/icons.png");

    private static final java.util.EnumMap<Widget, Box> occupied = new java.util.EnumMap<>(Widget.class);
    static final java.util.List<Widget> SURVIVAL_BARS = java.util.List.of(HEALTH,ARMOR,FOOD,AIR,MOUNT);

    public static boolean hidePortalParticles() {
        return ClientHud.active() && !PORTAL_PARTICLES.get();
    }

    static Box occupiedBox(Widget widget) { return occupied.get(widget); }

    static void reserve(HudPacking packing) {
        occupied.forEach((widget,box) -> packing.reserve(box,manuallyPositioned(widget)));
    }

    static boolean manuallyPositioned(Widget widget) {
        return widget.anchor() != Anchor.AUTO || widget.dx() != 0 || widget.dy() != 0
                || side(widget) != Side.AUTO || attachment(widget) != Attachment.NONE
                || widget == OFFHAND && HOTBAR.on() && manuallyPositioned(HOTBAR);
    }

    static boolean reservesSpace(Widget widget) {
        return switch (widget) {
            case HEALTH, ARMOR, AIR, MOUNT, FOOD, HOTBAR, OFFHAND, EXPERIENCE, JUMP, POTION_ICONS -> true;
            case CROSSHAIR, SCOREBOARD -> manuallyPositioned(widget);
            default -> false;
        };
    }

    // Heights include extra heart rows, armor, air and mount health. Moved bars only
    // block their own rectangles, rather than the entire column below them.
    static int bottomClearance(int height, int x, int width) {
        int space = occupied.containsKey(HOTBAR) && !manuallyPositioned(HOTBAR) ? 22 : 0;
        for (Widget widget : SURVIVAL_BARS) {
            Box b = occupied.get(widget);
            if (b != null && !manuallyPositioned(widget) && b.y() >= height / 2 && b.x() < x + width && b.x() + b.width() > x)
                space = Math.max(space,height - b.y());
        }
        return space;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void avoidBars(net.minecraftforge.client.event.CustomizeGuiOverlayEvent.Chat event) {
        Minecraft mc = Minecraft.getInstance();
        // Open chat uses vanilla screen coordinates for clicking links and message tags.
        if (occupied.isEmpty() || mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen) return;
        int right = event.getPosX() + mc.gui.getChat().getWidth() + 12;
        int bottom = event.getPosY();
        for (Widget widget : SURVIVAL_BARS) {
            Box bar = occupied.get(widget);
            if (bar != null && bar.x() < right && bar.x() + bar.width() > event.getPosX()
                    && bar.y() >= event.getWindow().getGuiScaledHeight() / 2) {
                bottom = Math.min(bottom, bar.y() - 4);
            }
        }
        event.setPosY(bottom);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beginFrame(RenderGuiEvent.Pre event) {
        occupied.clear();
        // The layout screen draws its own HUD. Skip the gameplay GUI without hiding the world.
        if (Minecraft.getInstance().screen instanceof HudLayoutScreen) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void adjust(RenderGuiOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        var overlayId = event.getOverlay().id();
        var widget = HudSettings.VANILLA.get(overlayId);
        if (mc.screen instanceof HudLayoutScreen) {
            if (widget != null || VanillaGuiOverlay.CHAT_PANEL.id().equals(overlayId)) event.setCanceled(true);
            return;
        }
        if (widget == null || !ClientHud.active()) return;
        if (!(mc.gui instanceof ForgeGui gui) || mc.player == null) return;
        var graphics = event.getGuiGraphics();
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        boolean drawCustom = !(HIDE_DEBUG.get() && mc.options.renderDebug);
        if (widget == POTION_ICONS && drawCustom && vanillaEffectIconsReplaced()) { event.setCanceled(true); return; }
        // Don't flash the vanilla name across the durability bar when switching tools.
        if (widget == ITEM_NAME && drawCustom && !mc.player.isSpectator() && coverItemName(mc.player.getMainHandItem())) {
            event.setCanceled(true);
            return;
        }
        if (widget == VIGNETTE && widget.on() && !BORDER_WARNING.get()) {
            event.setCanceled(true);
            if (Minecraft.useFancyGraphics() && mc.level != null && mc.getCameraEntity() != null) {
                drawVignette(graphics,mc,width,height);
                post(event,graphics);
            }
            return;
        }
        float zoom = widget.zoom();
        boolean playerHotbar = widget == HOTBAR && !mc.player.isSpectator();
        boolean separate = playerHotbar && (!widget.on() || !OFFHAND.on() || OFFHAND.anchor() != Anchor.AUTO
               || attachment(OFFHAND) != Attachment.NONE || OFFHAND.dx() != 0 || OFFHAND.dy() != 0 || OFFHAND.zoom() != 1F || zoom != 1F);
        boolean adjusted = widget.anchor() != Anchor.AUTO || widget.dx() != 0 || widget.dy() != 0 || zoom != 1F
                || side(widget) != Side.AUTO || attachment(widget) != Attachment.NONE;
        boolean reserve = widget.on() && reservesSpace(widget) && visible(widget,mc,gui);
        Box base = widget.x != null && widget.on() && (adjusted || separate || reserve) ? baseBox(widget,mc,width,height) : null;
        Box placed = base == null ? null : previewPosition(widget,base,mc,width,height,java.util.EnumSet.noneOf(Widget.class));
        // Capture before Forge advances the left/right stacks for the next bar.
        if (reserve && placed != null) occupied.put(widget,placed);
        Box off = null;
        if (playerHotbar && !mc.options.hideGui && OFFHAND.on() && mc.getCameraEntity() instanceof Player player
                && !player.getOffhandItem().isEmpty()) {
            off = previewBox(OFFHAND,mc,width,height);
            occupied.put(OFFHAND,off);
        }
        if (separate) {
            event.setCanceled(true);
            if (!mc.options.hideGui && mc.getCameraEntity() instanceof Player player) {
                gui.setupOverlayRenderState(true, false);
                drawHotbar(graphics, mc, player, width, height, placed, off, event.getPartialTick());
                if (widget.on()) post(event,graphics);
            }
            return;
        }
        if (!widget.on()) {
            event.setCanceled(true);
        } else if ((widget == CROSSHAIR && CROSSHAIR_ATTACK.get() != Attack.VANILLA
                || widget == FOOD && !HIDE_MOUNT_FOOD.get() && mc.player.getVehicle() != null && mc.player.getVehicle().showVehicleHealth()
                || widget == EXPERIENCE && !HIDE_MOUNT_XP.get() && mc.player.jumpableVehicle() != null) && visible(widget,mc,gui)) {
            event.setCanceled(true);
            gui.setupOverlayRenderState(true,false);
            Box original = base == null ? baseBox(widget,mc,width,height) : base;
            Box shifted = placed == null ? previewPosition(widget,original,mc,width,height,java.util.EnumSet.noneOf(Widget.class)) : placed;
            HudPosition.draw(graphics,original,shifted,zoom,() -> {
                if (widget == CROSSHAIR) drawCrosshair(graphics,mc,width,height);
                if (widget == FOOD) gui.renderFood(width,height,graphics);
                if (widget == EXPERIENCE) gui.renderExperienceBar(graphics,width / 2 - 91);
            });
            post(event,graphics);
        } else if (base != null && (zoom != 1F || base.x() != placed.x() || base.y() != placed.y())) {
            event.setCanceled(true);
            HudPosition.draw(graphics, base, placed, zoom,
                    () -> event.getOverlay().overlay().render(gui, graphics, event.getPartialTick(), width, height));
            // Forge cancels the original render; relay its post event for other mods.
            post(event,graphics);
        }
    }

    static boolean coverItemName(ItemStack mainHand) {
        return CLASSIC.get() && HELD.on() && ITEM_NAME.anchor() == Anchor.AUTO && ITEM_NAME.dx() == 0 && ITEM_NAME.dy() == 0
                && attachment(ITEM_NAME) == Attachment.NONE && HELD.anchor() == Anchor.AUTO && attachment(HELD) == Attachment.NONE
                && HELD.dx() == 0 && HELD.dy() == 0 && HAND_GEAR.name().get() && (HAND_NONTOOLS.get() || mainHand.isDamageableItem());
    }

    private static void post(RenderGuiOverlayEvent.Pre event,GuiGraphics graphics) {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new RenderGuiOverlayEvent.Post(event.getWindow(),graphics,event.getPartialTick(),event.getOverlay()));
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
        ForgeGui gui = mc.gui instanceof ForgeGui forge ? forge : null;
        int leftHeight = gui == null ? 49 : Math.max(39, gui.leftHeight);
        int rightHeight = gui == null ? 49 : Math.max(39, gui.rightHeight);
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
                int y = h - Math.max(59, Math.max(leftHeight, rightHeight));
                if (mc.gameMode != null && !mc.gameMode.canHurtPlayer()) y += 14;
                yield new Box((w - length) / 2 - 2, y - 2, length + 4, 13);
            }
            case SCOREBOARD -> scoreboardBox(mc, w, h);
            case POTION_ICONS -> {
                int good = 0, bad = 0;
                if (p != null) for (var effect : p.getActiveEffects()) {
                    if (!effect.showIcon()) continue;
                    if (effect.getEffect().isBeneficial()) good++; else bad++;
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
        var colored = team == null || team.getColor().getId() < 0 ? null : board.getDisplayObjective(3 + team.getColor().getId());
        return colored == null ? board.getDisplayObjective(1) : colored;
    }

    private static Box scoreboardBox(Minecraft mc, int w, int h) {
        var objective = sidebar(mc);
        if (objective == null) return new Box(w - 81, h / 2 - 25, 80, 50);
        var board = objective.getScoreboard();
        var scores = board.getPlayerScores(objective).stream().filter(s -> !s.getOwner().startsWith("#")).toList();
        int length = mc.font.width(objective.getDisplayName());
        for (var score : scores.subList(Math.max(0, scores.size() - 15), scores.size())) {
            var player = PlayerTeam.formatNameForTeam(board.getPlayersTeam(score.getOwner()), Component.literal(score.getOwner()));
            length = Math.max(length, mc.font.width(player) + mc.font.width(": " + score.getScore()));
        }
        int rows = Math.min(15, scores.size());
        int bottom = h / 2 + rows * 3;
        return new Box(w - length - 5, bottom - (rows + 1) * 9 - 1, length + 4, (rows + 1) * 9 + 1);
    }

    private static boolean visible(Widget widget, Minecraft mc, ForgeGui gui) {
        Player p = mc.player;
        if (widget == SCOREBOARD) return sidebar(mc) != null;
        if (widget == POTION_ICONS) return p.getActiveEffects().stream().anyMatch(effect -> effect.showIcon());
        if (mc.options.hideGui) return false;
        return switch (widget) {
            case HOTBAR -> !p.isSpectator() && mc.getCameraEntity() instanceof Player;
            case CROSSHAIR -> mc.options.getCameraType().isFirstPerson();
            case HEALTH, FOOD -> gui.shouldDrawSurvivalElements()
                    && (widget != FOOD || !HIDE_MOUNT_FOOD.get() || p.getVehicle() == null || !p.getVehicle().showVehicleHealth());
            case ARMOR -> gui.shouldDrawSurvivalElements() && p.getArmorValue() > 0;
            case AIR -> gui.shouldDrawSurvivalElements() && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
            case MOUNT -> gui.shouldDrawSurvivalElements() && p.getVehicle() != null && p.getVehicle().showVehicleHealth();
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
        // Let Minecraft keep its own spectator crosshair and F3 axis rendering.
        if (mc.player.isSpectator() || mc.options.renderDebug) {
            VanillaGuiOverlay.CROSSHAIR.type().overlay().render((ForgeGui)mc.gui,g,mc.getFrameTime(),width,height);
            return;
        }
        int x = width / 2, y = height / 2;
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
        try {
            g.blit(ICONS,x - 7,y - 7,0,0,15,15);
            Attack mode = CROSSHAIR_ATTACK.get();
            if (mode == Attack.OFF) return;
            float strength = mc.player.getAttackStrengthScale(0F);
            if (strength < 1F) {
                int progress = (int)(strength * 17);
                g.blit(ICONS,x - 8,y + 9,36,94,16,4);
                if (progress > 0) g.blit(ICONS,x - 8,y + 9,52,94,progress,4);
            } else if (mode == Attack.COOLDOWN_AND_READY && mc.crosshairPickEntity instanceof LivingEntity target && target.isAlive()
                    && mc.player.getCurrentItemAttackStrengthDelay() > 5F) g.blit(ICONS,x - 8,y + 9,68,94,16,16);
        } finally { RenderSystem.defaultBlendFunc(); }
    }

    private static void drawVignette(GuiGraphics g,Minecraft mc,int w,int h) {
        var texture = new ResourceLocation("minecraft","textures/misc/vignette.png");
        var p = mc.getCameraEntity();
        float shade = Mth.clamp(1F - mc.level.getMaxLocalRawBrightness(p.blockPosition()) / 15F,0F,1F);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
        try {
            g.setColor(shade,shade,shade,1F);
            g.blit(texture,0,0,-90,0,0,w,h,w,h);
        } finally {
            g.setColor(1,1,1,1);
            RenderSystem.defaultBlendFunc(); RenderSystem.depthMask(true); RenderSystem.enableDepthTest();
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
                    g.blit(TEXTURE, base.x(), base.y(), left ? 24 : 53, 22, 29, 24);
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
            g.blit(TEXTURE, hx, hy, 0, 0, 182, 22);
            g.blit(TEXTURE, hx - 1 + 20 * player.getInventory().selected, hy - 1, 0, 22, 24, 22);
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
                g.blit(ICONS, ax, ay, 0, 94, 18, 18);
                if (progress > 0) g.blit(ICONS, ax, ay + 18 - progress, 18, 112 - progress, 18, progress);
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
