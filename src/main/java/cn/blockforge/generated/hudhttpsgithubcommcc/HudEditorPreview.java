package cn.blockforge.generated.hudhttpsgithubcommcc;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudCanvas.Box;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.*;

/** Snapshot of live vanilla and equipment data, held stable while dragging a widget. */
final class HudEditorPreview {
    private static final Matrix4f VANILLA_DEPTH = new Matrix4f().translation(0, 0, 6).scale(1, 1, .1F);
    private final EnumMap<EquipmentSlot, ItemStack> gear = new EnumMap<>(EquipmentSlot.class);
    private final ItemStack[] hotbar = new ItemStack[9];
    final boolean spectator, survival, experience, offhandLeft, riding;
    final int arrows;
    final List<MobEffectInstance> effects;
    final List<HudActivity.Pickup> pickups;
    private final int selectedSlot, hearts, health, armor, food, air, level, mountHearts, mountHealth;
    private final boolean showAir, showCrosshair;
    private final float progress, jump;
    private final List<String> sidebar;
    private final String itemName;
    private final Minecraft mc;

    HudEditorPreview(Minecraft mc) {
        this.mc = mc;
        var p = mc.player;
        spectator = p != null && p.isSpectator();
        survival = mc.gameMode == null || mc.gameMode.canHurtPlayer();
        experience = mc.gameMode == null || mc.gameMode.hasExperience();
        offhandLeft = p == null || p.getMainArm() == HumanoidArm.RIGHT;
        riding = p != null && p.jumpableVehicle() != null;
        showCrosshair = !spectator && mc.options.getCameraType().isFirstPerson();
        arrows = p == null ? 0 : HudInventory.of(p).arrows();
        effects = p == null ? List.of() : p.getActiveEffects().stream().filter(MobEffectInstance::showIcon)
                .map(MobEffectInstance::new).toList();
        pickups = List.copyOf(HudActivity.pickups());
        for (var slot : EquipmentSlot.values()) gear.put(slot, p == null ? ItemStack.EMPTY : p.getItemBySlot(slot).copy());
        for (int i = 0; i < hotbar.length; i++) hotbar[i] = p == null ? ItemStack.EMPTY : p.getInventory().getItem(i).copy();
        selectedSlot = p == null ? 0 : p.getInventory().selected;
        itemName = gear(EquipmentSlot.MAINHAND).isEmpty() ? "" : gear(EquipmentSlot.MAINHAND).getHoverName().getString();
        hearts = p == null ? 10 : Math.max(1, Mth.ceil((p.getMaxHealth() + p.getAbsorptionAmount()) / 2F));
        health = p == null ? 20 : Mth.ceil(p.getHealth() + p.getAbsorptionAmount());
        armor = p == null ? 0 : p.getArmorValue();
        food = p == null ? 20 : p.getFoodData().getFoodLevel();
        showAir = p != null && (p.isUnderWater() || p.getAirSupply() < p.getMaxAirSupply());
        air = p == null ? 10 : Mth.clamp(Mth.ceil(p.getAirSupply() * 10F / Math.max(1, p.getMaxAirSupply())), 0, 10);
        level = p == null ? 0 : p.experienceLevel;
        progress = p == null ? 0F : p.experienceProgress;
        jump = riding ? p.getJumpRidingScale() : 0F;
        var mount = p != null && p.getVehicle() instanceof net.minecraft.world.entity.LivingEntity entity
                && entity.showVehicleHealth() ? entity : null;
        mountHearts = mount == null ? 0 : Mth.clamp(Mth.ceil(mount.getMaxHealth() / 2F), 1, 30);
        mountHealth = mount == null ? 0 : Mth.ceil(mount.getHealth());
        var board = HudVanilla.sidebar(mc);
        if (board == null) sidebar = List.of();
        else {
            var lines = new java.util.ArrayList<String>();
            lines.add(board.getDisplayName().getString());
            var numberFormat = board.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
            for (var score : HudVanilla.sidebarScores(board)) {
                String name = net.minecraft.world.scores.PlayerTeam.formatNameForTeam(
                        board.getScoreboard().getPlayersTeam(score.owner()), score.ownerName()).getString();
                String value = score.formatValue(numberFormat).getString();
                lines.add(value.isEmpty() ? name : name + "  " + value);
            }
            sidebar = List.copyOf(lines);
        }
    }

    ItemStack gear(EquipmentSlot slot) { return gear.get(slot); }
    ItemStack hotbar(int slot) { return hotbar[slot]; }

    boolean visible(Widget widget) {
        return widget.on() && switch (widget) {
            case HOTBAR -> !spectator;
            case OFFHAND -> !spectator && !gear(EquipmentSlot.OFFHAND).isEmpty();
            case CROSSHAIR -> showCrosshair;
            case HEALTH -> survival;
            case ARMOR -> survival && armor > 0;
            case FOOD -> survival && (!HIDE_MOUNT_FOOD.get() || mountHearts == 0);
            case AIR -> survival && showAir;
            case MOUNT -> survival && mountHearts > 0;
            case JUMP -> riding;
            case EXPERIENCE -> experience && (!riding || !HIDE_MOUNT_XP.get());
            case ITEM_NAME -> !spectator && !itemName.isEmpty() && !HudVanilla.coverItemName(gear(EquipmentSlot.MAINHAND));
            case SCOREBOARD -> !sidebar.isEmpty();
            case POTION_ICONS -> !effects.isEmpty() && !vanillaEffectIconsReplaced();
            default -> false;
        };
    }

    int bottomClearance(int screenW, int screenH, int x, int width) {
        int space = visible(HOTBAR) && !HudVanilla.manuallyPositioned(HOTBAR) ? 22 : 0;
        for (Widget widget : HudVanilla.SURVIVAL_BARS) {
            if (!visible(widget) || HudVanilla.manuallyPositioned(widget)) continue;
            Box b = position(widget, screenW, screenH);
            if (b.y() >= screenH / 2 && b.x() < x + width && b.x() + b.width() > x) space = Math.max(space, screenH - b.y());
        }
        return space;
    }

    Box position(Widget widget, int w, int h) {
        return HudVanilla.editorPosition(widget, w, h, key -> base(key, w, h), riding);
    }

    private Box base(Widget widget, int w, int h) {
        int cx = w / 2, heartRows = (hearts + 9) / 10, mountRows = Math.max(1, (mountHearts + 9) / 10);
        int extraHearts = (heartRows - 1) * Math.max(3, 11 - heartRows);
        int airY = h - 39 - (visible(MOUNT) ? mountRows * 10 : 0) - (visible(FOOD) ? 10 : 0);
        return switch (widget) {
            case HOTBAR -> new Box(cx - 91, h - 22, 182, 22);
            case OFFHAND -> new Box(offhandLeft ? cx - 120 : cx + 91, h - 23, 29, 24);
            case CROSSHAIR -> new Box(cx - 7, h / 2 - 7, 15, 15);
            case HEALTH -> new Box(cx - 91, h - 39 - extraHearts, 81, 9 + extraHearts);
            case ARMOR -> new Box(cx - 91, h - 39 - (visible(HEALTH) ? 10 + extraHearts : 0), 81, 9);
            case FOOD -> new Box(cx + 10, h - 39, 81, 9);
            case AIR -> new Box(cx + 10, airY, 81, 9);
            case MOUNT -> new Box(cx + 10, h - 39 - (mountRows - 1) * 10 - (visible(FOOD) ? 10 : 0), 81, 9 + (mountRows - 1) * 10);
            case JUMP -> new Box(cx - 91, h - 29, 182, 5);
            case EXPERIENCE -> new Box(cx - 91, h - (level > 0 ? 35 : 29), 182, level > 0 ? 11 : 5);
            case ITEM_NAME -> {
                int length = mc.font.width(itemName.isEmpty() ? widget.label().getString() : itemName);
                yield new Box((w - length) / 2 - 2, h - (survival ? 61 : 47), length + 4, 13);
            }
            case SCOREBOARD -> {
                int width = sidebar.stream().mapToInt(mc.font::width).max().orElse(76) + 4;
                int rows = Math.max(1, sidebar.size());
                yield new Box(w - width - 1, h / 2 - rows * 6, width, rows * 9 + 1);
            }
            case POTION_ICONS -> {
                int good = (int)effects.stream().filter(e -> e.getEffect().value().isBeneficial()).count(), bad = effects.size() - good;
                int width = Math.max(1, Math.max(good, bad)) * 25 - 1;
                yield new Box(w - width - 1, (mc.isDemo() ? 16 : 1) + (good == 0 && bad > 0 ? 26 : 0), width, good > 0 && bad > 0 ? 50 : 24);
            }
            default -> throw new IllegalArgumentException(widget.name());
        };
    }

    void drawVanilla(GuiGraphics g, int w, int h, HudLayoutScreen editor) {
        g.pose().pushPose();
        try {
            g.pose().last().pose().mul(VANILLA_DEPTH);
            for (Widget widget : Widget.values()) {
                if (widget.group != HudSettings.Group.VANILLA || !visible(widget)) continue;
                Box base = base(widget, w, h), placed = position(widget, w, h);
                editor.record(widget, placed);
                HudPosition.draw(g, base, placed, widget.zoom(), () -> draw(g, widget, base));
            }
            g.flush();
        } finally {
            g.pose().popPose();
        }
    }

    private void draw(GuiGraphics g, Widget widget, Box box) {
        int x = box.x(), y = box.y();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        switch (widget) {
            case HOTBAR -> {
                HudVanilla.drawSprite(g, "hotbar", x, y, 182, 22);
                HudVanilla.drawSprite(g, "hotbar_selection", x - 1 + selectedSlot * 20, y - 1, 24, 23);
                for (int i = 0; i < hotbar.length; i++) slot(g, hotbar[i], x + 3 + i * 20, y + 3);
            }
            case OFFHAND -> {
                HudVanilla.drawSprite(g, offhandLeft ? "hotbar_offhand_left" : "hotbar_offhand_right", x, y, 29, 24);
                slot(g, gear(EquipmentSlot.OFFHAND), x + (offhandLeft ? 3 : 10), y + 4);
            }
            case CROSSHAIR -> HudVanilla.drawSprite(g, "crosshair", x, y, 15, 15);
            case HEALTH -> icons(g, x, y, box.height(), hearts, health, "heart/container", "heart/full", "heart/half", false);
            case ARMOR -> icons(g, x, y, 9, 10, armor, "armor_empty", "armor_full", "armor_half", false);
            case FOOD -> icons(g, x, y, 9, 10, food, "food_empty", "food_full", "food_half", true);
            case AIR -> {
                for (int i = 0; i < air; i++) HudVanilla.drawSprite(g, "air", x + 72 - i * 8, y, 9, 9);
            }
            case MOUNT -> icons(g, x, y, box.height(), mountHearts, mountHealth,
                    "heart/vehicle_container", "heart/vehicle_full", "heart/vehicle_half", true);
            case JUMP, EXPERIENCE -> {
                String bar = widget == JUMP ? "jump_bar" : "experience_bar";
                int barY = y + box.height() - 5;
                HudVanilla.drawSprite(g, bar + "_background", x, barY, 182, 5);
                int fill = Mth.clamp((int)((widget == JUMP ? jump : progress) * 183), 0, 182);
                if (fill > 0) HudVanilla.drawProgress(g, bar + "_progress", 182, 5, 0, 0, x, barY, fill, 5);
                if (widget == EXPERIENCE && level > 0) g.drawCenteredString(mc.font, Integer.toString(level), x + 91, y, 0x80FF20);
            }
            case ITEM_NAME -> g.drawCenteredString(mc.font, itemName, x + box.width() / 2, y + 2, 0xFFFFFF);
            case SCOREBOARD -> {
                for (int i = 0; i < sidebar.size(); i++) {
                    int top = y + i * 9;
                    g.fill(x, top, x + box.width(), top + 9, i == 0 ? 0x66000000 : 0x44000000);
                    g.drawString(mc.font, sidebar.get(i), x + 2, top + 1, 0xFFFFFF);
                }
            }
            case POTION_ICONS -> {
                int good = 0, bad = 0;
                boolean split = box.height() == 50;
                for (var effect : effects) {
                    boolean positive = effect.getEffect().value().isBeneficial();
                    int left = x + box.width() - 24 - (positive ? good++ : bad++) * 25;
                    int top = y + (!positive && split ? 26 : 0);
                    HudVanilla.drawSprite(g, effect.isAmbient() ? "effect_background_ambient" : "effect_background", left, top, 24, 24);
                    g.blit(left + 3, top + 3, 0, 18, 18, mc.getMobEffectTextures().get(effect.getEffect()));
                }
            }
            default -> { }
        }
    }

    private void slot(GuiGraphics g, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        g.renderItem(stack, x, y);
        g.renderItemDecorations(mc.font, stack, x, y);
    }

    private static void icons(GuiGraphics g, int x, int y, int height, int count, int points,
                              String empty, String full, String half, boolean fromRight) {
        int rows = (count + 9) / 10;
        int step = rows > 1 ? (height - 9) / (rows - 1) : 0;
        for (int i = 0; i < count; i++) {
            int left = x + (fromRight ? 9 - i % 10 : i % 10) * 8, top = y + height - 9 - i / 10 * step;
            HudVanilla.drawSprite(g, empty, left, top, 9, 9);
            int remaining = points - i * 2;
            if (remaining > 0) HudVanilla.drawSprite(g, remaining > 1 ? full : half, left, top, 9, 9);
        }
    }
}
