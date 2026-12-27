package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Anchor;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;

/** One canvas per frame. Cursor positions are in scaled GUI pixels, not framebuffer pixels. */
final class HudCanvas {
    final Minecraft mc = Minecraft.getInstance();
    final Font font = mc.font;
    final GuiGraphics g;
    final int width, height;
    private int leftY = 3, gearY, targetY, pickupY, effectY;
    private final EnumMap<Anchor, Integer> cursors = new EnumMap<>(Anchor.class);
    private final EnumMap<Widget, Integer> rows = new EnumMap<>(Widget.class);
    private final java.util.Map<Widget, List<FreeRow>> pending = new java.util.LinkedHashMap<>();
    private final EnumMap<Widget, List<Paint>> painting = new EnumMap<>(Widget.class);
    private final EnumMap<Widget, Box> measured = new EnumMap<>(Widget.class);
    private final List<Widget> order = HudOptions.paintOrder();
    private EnumMap<Widget, Runnable> fullscreen;
    void fullscreen(Widget widget,Runnable draw) {
        if (fullscreen == null) fullscreen = new EnumMap<>(Widget.class);
        fullscreen.put(widget,draw);
    }
    private final java.util.EnumSet<Widget> resolving = java.util.EnumSet.noneOf(Widget.class);
    private record Paint(Box base, Box placed, Runnable draw) {}
    private final HudLayoutScreen editor;
    final HudEditorPreview preview;

    record Box(int x, int y, int width, int height) {
        boolean contains(double px, double py) {
            return px >= x && py >= y && px < x + width && py < y + height;
        }

        Box union(Box other) {
            int left = Math.min(x, other.x), top = Math.min(y, other.y);
            return new Box(left, top, Math.max(x + width, other.x + other.width) - left,
                    Math.max(y + height, other.y + other.height) - top);
        }
    }

    private record FreeRow(int width, int height, Consumer<Box> draw) {}

    HudCanvas(GuiGraphics graphics, int width, int height) {
        this(graphics, width, height, null);
    }

    HudCanvas(GuiGraphics graphics, int width, int height, HudLayoutScreen editor) {
        g = graphics;
        this.width = width;
        this.height = height;
        this.editor = editor;
        preview = editor == null ? null : editor.preview();
        gearY = height - (width < 430 ? 47 : 3);
        pickupY = height - (width < 470 ? 68 : 46);
        targetY = COMPASS.on() ? HudPosition.extent(17, COMPASS.zoom()) + 6 : 4;
        boolean vanillaEffects = preview != null ? preview.visible(POTION_ICONS)
                : POTION_ICONS.on() && !(POTIONS.on() && HudOptions.EFFECT_HIDE_VANILLA.get())
                && mc.player != null && !mc.player.getActiveEffects().isEmpty();
        effectY = vanillaEffects ? 54 : 3;
    }

    Box vanillaBox(Widget widget) {
        return preview == null ? HudVanilla.previewBox(widget,mc,width,height) : preview.position(widget,width,height);
    }

    private int bottomClearance(int x, int w) {
        return preview == null ? HudVanilla.bottomClearance(height,x,w) : preview.bottomClearance(width,height,x,w);
    }

    static String text(String key, Object... args) { return Component.translatable("betterhud." + key, args).getString(); }

    Box preview(Widget widget, int w, int h) {
        float zoom = widget.zoom();
        return place(widget, HudPosition.extent(Math.min(w, maxRowWidth(zoom)), zoom), HudPosition.extent(h, zoom));
    }

    private int maxRowWidth(float zoom) {
        return Math.max(1, (int)((width - 6) / zoom));
    }

    private Box place(Widget widget, int w, int h) {
        Anchor a = widget.anchor();
        int x, y;
        if (a == Anchor.FREE) {
            return track(widget, HudPosition.free(widget, width, height, w, h));
        }
        if (a == Anchor.RELATIVE || a == Anchor.ABSOLUTE)
            return track(widget,HudPosition.precise(widget,null,w,h,width,height));
        if (a == Anchor.AUTO && HudOptions.CLASSIC.get()) {
            Anchor edge = HudPosition.classicAnchor(widget);
            if (edge.grid()) {
                int used = cursors.getOrDefault(edge,0);
                int margin = Math.min(5,Math.max(0,(width - w) / 2));
                x = switch (edge.column()) { case 0 -> margin; case 1 -> (width - w) / 2; default -> width - margin - w; };
                y = switch (edge.row()) {
                    case 0 -> 5 + used;
                    case 1 -> (height - h) / 2 + used;
                    default -> height - h - 5 - used;
                };
                if (widget == DISTANCE) {
                    x = width / 2 - w - 5;
                    y = height / 2 - h - 5;
                } else if (widget == HEAL && HEALTH.on()) {
                    Box health = preview == null ? HudVanilla.healthBox(mc,width,height) : vanillaBox(HEALTH);
                    x = health.x() < width / 2 ? health.x() - w - 5 : health.x() + health.width() + 5;
                    y = health.y() + (health.height() - h) / 2;
                } else {
                    if (edge == Anchor.TOP_RIGHT && effectY > 3) y += effectY;
                    if (edge.row() == 0 && widget.dx() == 0 && widget.dy() == 0) {
                        // Keep the compass dead center. Move later rows down rather than sliding it on a turn.
                        int start = y;
                        for (Widget other : order) {
                            Box b = measured.get(other);
                            if (b == null || other.anchor() != Anchor.AUTO || other == HEAL) continue;
                            Anchor side = HudPosition.classicAnchor(other);
                            if (side.row() != 0 || side == edge) continue;
                            if (x < b.x() + b.width() + 3 && x + w + 3 > b.x()
                                    && y < b.y() + b.height() + 5 && y + h + 5 > b.y())
                                y = b.y() + b.height() + 5;
                        }
                        used += y - start;
                    }
                    if (edge.row() == 2 && x < width / 2 + 94 && x + w > width / 2 - 122) {
                        int clearance = bottomClearance(x,w);
                        Box hand = measured.get(HELD);
                        if (hand != null && hand.y() >= height / 2 && hand.x() < x + w && hand.x() + hand.width() > x)
                            clearance = Math.max(clearance,height - hand.y());
                        used = Math.max(used,clearance);
                        y = height - h - 5 - used;
                    }
                    cursors.put(edge,used + h + 5);
                }
                return track(widget,new Box(Mth.clamp(x + widget.dx(),0,Math.max(0,width - w)),
                        Mth.clamp(y + widget.dy(),0,Math.max(0,height - h)),w,h));
            }
        }
        if (a != Anchor.AUTO) {
            int column = (a.ordinal() - 1) % 3, row = (a.ordinal() - 1) / 3;
            int used = cursors.getOrDefault(a, 0);
            cursors.put(a, used + h + 1);
            x = column == 0 ? 3 : column == 1 ? (width - w) / 2 : width - 3 - w;
            y = row == 0 ? 3 + used : row == 1 ? (height - h) / 2 + used : height - 3 - h - used;
        } else if (widget.dx() != 0 || widget.dy() != 0) {
            // Moving a row removes it from the automatic stack so it no longer shifts with neighbors.
            int used = rows.getOrDefault(widget, 0);
            rows.put(widget, used + h + 1);
            int[] point = base(widget, w, h, used);
            x = point[0]; y = point[1];
        } else {
            switch (widget.group) {
                case READOUT -> { x = 3; y = leftY; leftY += h + 1; }
                case GEAR -> { x = width - 3 - w; gearY -= h; y = gearY; gearY--; }
                case PICKUP -> { x = 3; pickupY -= h; y = pickupY; pickupY--; }
                case TARGET -> {
                    x = (width - w) / 2;
                    y = widget == COMPASS ? 3 : targetY;
                    if (widget != COMPASS) targetY += h + 1;
                }
                case EFFECT -> { x = width - 3 - w; y = effectY; effectY += h + 1; }
                case XP -> { x = (width - w) / 2; y = height - 57; }
                default -> throw new IllegalArgumentException(widget.name());
            }
        }
        return track(widget, new Box(Mth.clamp(x + widget.dx(), 0, Math.max(0, width - w)),
                Mth.clamp(y + widget.dy(), 0, Math.max(0, height - h)), w, h));
    }

    private Box track(Widget widget, Box box) {
        if (editor != null) editor.record(widget, box);
        return box;
    }

    void row(Widget widget, int w, int h, Consumer<Box> draw) {
        float zoom = widget.zoom();
        w = Math.min(w, maxRowWidth(zoom));
        pending.computeIfAbsent(widget, key -> new ArrayList<>()).add(new FreeRow(w, h, draw));
    }

    void finish() {
        if (pending.isEmpty() && fullscreen == null) return;
        if (HudOptions.CLASSIC.get()) {
            // Stable reservations for the two bars; the remaining stacks use legacy priorities.
            if (pending.containsKey(COMPASS)) measure(COMPASS);
            if (pending.containsKey(HELD)) measure(HELD);
            for (Widget widget : order) if (widget != PICKUP && pending.containsKey(widget)) measure(widget);
            if (pending.containsKey(PICKUP)) measure(PICKUP);
        } else for (Widget widget : pending.keySet()) measure(widget);
        boolean outline = editor == null && HudOptions.DEBUG.get();
        for (Widget widget : order) {
            Runnable overlay = fullscreen == null ? null : fullscreen.get(widget);
            if (overlay != null) overlay.run();
            var paints = painting.get(widget);
            if (paints == null) continue;
            float zoom = widget.zoom();
            for (Paint paint : paints) HudPosition.draw(g, paint.base(), paint.placed(), zoom, paint.draw());
            if (outline) {
                Box bounds = measured.get(widget);
                g.renderOutline(bounds.x(),bounds.y(),bounds.width(),bounds.height(),0xFF51E2F5);
            }
        }
    }

    private void measure(Widget widget) {
        if (measured.containsKey(widget) || !resolving.add(widget)) return;
        var list = pending.get(widget);
        if (list == null) { resolving.remove(widget); return; }
        float zoom = widget.zoom();
        Anchor mode = widget.anchor();
        Box parent = mode == Anchor.ABSOLUTE || mode == Anchor.FREE ? null : attachment(widget);
        if (widget == PICKUP && HudOptions.CLASSIC.get() && mode == Anchor.AUTO && parent == null) {
            // The original limit of eleven rows is too tall for some GUI scales. Keep the newest first.
            int left = width - 5;
            for (FreeRow row : list) left = Math.min(left,width - 5 - HudPosition.extent(row.width(),zoom));
            int bottom = cursors.getOrDefault(Anchor.BOTTOM_RIGHT,0);
            Box hand = measured.get(HELD);
            if (hand != null && hand.y() >= height / 2 && hand.x() + hand.width() > left)
                bottom = Math.max(bottom,height - hand.y());
            if (left < width / 2 + 94) bottom = Math.max(bottom,bottomClearance(left,width - left));
            int reserved = bottom + cursors.getOrDefault(Anchor.TOP_RIGHT,0) + 10;
            int room = Math.max(1,(int)((height - reserved) / zoom) / (list.get(0).height() + 1));
            if (list.size() > room) list.subList(room,list.size()).clear();
        }
        if (HudOptions.CLASSIC.get() || !mode.grid() && mode != Anchor.AUTO || parent != null || HudOptions.align(widget) != HudOptions.Align.AUTO) {
            int gap = rowGap(widget);
            int w = 0, h = -gap;
            for (FreeRow row : list) { w = Math.max(w,row.width()); h += row.height() + gap; }
            int sw = HudPosition.extent(w,zoom), sh = HudPosition.extent(h,zoom);
            Box placed = parent == null ? place(widget,sw,sh) : track(widget, attached(widget,parent,sw,sh,width,height));
            Box base = new Box(placed.x(),placed.y(),w,h);
            addPaint(widget, base, placed, () -> drawGroup(widget,list,base));
        } else for (FreeRow row : list) {
            Box placed = place(widget,HudPosition.extent(row.width(),zoom),HudPosition.extent(row.height(),zoom));
            Box base = new Box(placed.x(),placed.y(),row.width(),row.height());
            addPaint(widget,base,placed,() -> row.draw().accept(base));
        }
        resolving.remove(widget);
    }

    private void addPaint(Widget w,Box base,Box placed,Runnable draw) {
        painting.computeIfAbsent(w,k -> new ArrayList<>()).add(new Paint(base,placed,draw));
        measured.merge(w,placed,Box::union);
    }

    private Box attachment(Widget widget) {
        var attachment = HudOptions.attachment(widget);
        if (attachment == HudOptions.Attachment.NONE) return null;
        var parent = Widget.valueOf(attachment.name());
        if (parent == widget || resolving.contains(parent) || !parent.on()) return null;
        if (parent.group == HudSettings.Group.VANILLA) return vanillaBox(parent);
        measure(parent);
        return measured.get(parent);
    }

    static Box attached(Widget widget,Box parent,int w,int h,int screenW,int screenH) {
        Anchor a = widget.anchor();
        if (a == Anchor.RELATIVE || a == Anchor.ABSOLUTE) return HudPosition.precise(widget,parent,w,h,screenW,screenH);
        int x = parent.x() + (parent.width() - w) / 2, y = parent.y() - h - 2;
        if (a != Anchor.AUTO && a != Anchor.FREE) {
            int column = (a.ordinal() - 1) % 3, row = (a.ordinal() - 1) / 3;
            if (column == 0) x = parent.x() - w - 2;
            if (column == 2) x = parent.x() + parent.width() + 2;
            if (row == 1) y = parent.y() + (parent.height() - h) / 2;
            if (row == 2) y = parent.y() + parent.height() + 2;
        }
        if (a == Anchor.FREE) return HudPosition.free(widget,screenW,screenH,w,h);
        return new Box(Mth.clamp(x + widget.dx(),0,Math.max(0,screenW - w)),
                Mth.clamp(y + widget.dy(),0,Math.max(0,screenH - h)),w,h);
    }

    private int rowGap(Widget widget) {
        if (HudOptions.CLASSIC.get() && widget == HELD) return 5;
        return widget == DURABILITY && HudOptions.CLASSIC.get() ? 0 : 1;
    }

    private void drawGroup(Widget widget, List<FreeRow> list, Box block) {
        int gap = rowGap(widget);
        boolean classic = HudOptions.CLASSIC.get();
        boolean bottomUp = !classic && widget.group == HudSettings.Group.GEAR || widget == PICKUP;
        Anchor edge = widget.anchor() == Anchor.RELATIVE ? HudPosition.pivot(widget) : widget.anchor().grid() ? widget.anchor() : HudPosition.classicAnchor(widget);
        boolean rightAligned = classic ? edge.grid() && edge.column() == 2 : widget.group == HudSettings.Group.GEAR || widget == POTIONS;
        int y = bottomUp ? block.y() + block.height() : block.y();
        for (FreeRow row : list) {
            if (bottomUp) y -= row.height();
            int remaining = block.width() - row.width();
            int x = block.x() + switch (HudOptions.align(widget)) {
                case AUTO -> (classic || widget.anchor() == Anchor.RELATIVE) && edge.grid() ? remaining * edge.column() / 2 : rightAligned ? remaining : 0;
                case LEFT -> 0;
                case CENTER -> remaining / 2;
                case RIGHT -> remaining;
            };
            row.draw().accept(new Box(x, y, row.width(), row.height()));
            y += bottomUp ? -gap : row.height() + gap;
        }
    }

    private int[] base(Widget widget, int w, int h, int used) {
        return switch (widget.group) {
            case READOUT -> new int[] {3, 3 + used};
            case GEAR -> new int[] {width - 3 - w, height - (width < 430 ? 47 : 3) - h - used};
            case PICKUP -> new int[] {3, height - (width < 470 ? 68 : 46) - h - used};
            case TARGET -> new int[] {(width - w) / 2, 3 + used};
            case EFFECT -> new int[] {width - 3 - w, 3 + used};
            case XP -> new int[] {(width - w) / 2, height - 57 + used};
            default -> throw new IllegalArgumentException(widget.name());
        };
    }

    void classicGear(Widget widget, ItemStack icon, String name, String durability, HudOptions.Bars bars, float fraction, int warnings) {
        boolean bar = bars != HudOptions.Bars.NONE;
        if (!bar && icon.isEmpty() && name.isEmpty() && durability.isEmpty()) return;
        boolean held = widget == HELD;
        int gap = icon.isEmpty() ? 0 : held ? 21 : 20;
        int limit = Math.min(maxRowWidth(widget.zoom()),held ? 180 : width / 2);
        if (!held && widget.anchor() == Anchor.AUTO && HudOptions.attachment(widget) == HudOptions.Attachment.NONE) {
            // Keep a center lane for block names even when wearing a full suit on a narrow screen.
            limit = Math.min(limit,Math.max(96,(int)((width / 3 - 9) / widget.zoom())));
        }
        String suffix = name.isEmpty() || durability.isEmpty() ? durability : " - " + durability;
        String label = fit(name,Math.max(1,limit - gap - font.width(suffix))) + suffix;
        int content = gap + font.width(label);
        int length = held ? limit : Math.max(bar ? (bars == HudOptions.Bars.LARGE ? 76 : 32) : 0,content - gap);
        int lineWidth = bars == HudOptions.Bars.SMALL ? (held ? 76 : 32) : length;
        int textColor = switch (warnings) {
            case 3 -> 0xFF4545; case 2 -> 0xFF9933; case 1 -> 0xFFFF55; default -> HudOptions.color(widget,0xFFFFFF);
        };
        float remaining = Mth.clamp(fraction,0F,1F);
        row(widget,held ? length : gap + length,held && bar ? 18 : 16,box -> {
            int start = box.x + (held ? Math.max(0,(box.width - content) / 2) : 0);
            if (!icon.isEmpty()) g.renderItem(icon,start,box.y);
            if (!label.isEmpty()) g.drawString(font,label,start + gap,box.y + (bar && !held ? 2 : 4),textColor);
            if (bar) {
                int tx = held ? box.x + (box.width - lineWidth) / 2 : start + gap;
                int y = box.y + (held ? 16 : label.isEmpty() ? 7 : 14);
                g.fill(tx,y,tx + lineWidth,y + 2,0xFF000000);
                int fill = remaining > 0 ? Math.max(1,Math.round(lineWidth * remaining)) : 0;
                if (fill > 0) g.fill(tx,y,tx + fill,y + 1,1,0xFF000000 | Mth.hsvToRgb(remaining / 3F,1F,1F));
            }
        });
    }

    void clock(Widget widget,String time,String date,ItemStack icon,int color) {
        int iconSpace = icon.isEmpty() ? 0 : 19;
        int w = Math.max(font.width(time),font.width(date)) + iconSpace + 10;
        int h = date.isEmpty() ? (icon.isEmpty() ? 19 : 22) : 30;
        row(widget,w,h,box -> {
            panel(box,color);
            if (!icon.isEmpty()) g.renderItem(icon,box.x + 3,box.y + (h - 16) / 2);
            int left = box.x + 5 + iconSpace;
            int column = switch (HudOptions.align(widget)) { case LEFT -> 0; case CENTER -> 1; default -> 2; };
            int inner = box.width - 10 - iconSpace;
            g.drawString(font,time,left + (inner - font.width(time)) * column / 2,box.y + 6,color);
            if (!date.isEmpty()) g.drawString(font,date,left + (inner - font.width(date)) * column / 2,box.y + 17,color);
        });
    }

    void panel(Box box, int color) {
        if (!BACKGROUND.on()) return;
        if (HudOptions.CLASSIC.get()) {
            g.fill(box.x,box.y,box.x + box.width,box.y + box.height,0x68000000);
            return;
        }
        g.fill(box.x, box.y, box.x + box.width, box.y + box.height, 0xA4081018);
        g.fill(box.x, box.y, box.x + 1, box.y + box.height, 0xB0000000 | color);
    }

    private static final ResourceLocation SPEEDOMETER = new ResourceLocation("betterhud", "textures/gui/speedometer.png");

    void speedometer(String text, int color) {
        boolean classic = HudOptions.CLASSIC.get();
        int pad = classic ? 0 : 3, size = 16, h = size + 2 * pad;
        var shown = measureText(text, Math.max(1, maxRowWidth(SPEED.zoom()) - size - 4 - 2 * pad));
        row(SPEED, 2 * pad + size + 4 + shown.width(), h, box -> {
            if (!classic) panel(box, color);
            g.flush(); // Paint the buffered background before the immediate texture draw.
            int x = box.x + pad, y = box.y + pad;
            g.blit(SPEEDOMETER, x, y, 0F, 0F, size, size, size, size);
            g.drawString(font, shown.text(), x + size + 4, box.y + (h - font.lineHeight) / 2, color);
        });
    }

    void moonPhase(String value, boolean bloodMoon) {
        boolean classic = HudOptions.CLASSIC.get();
        int color = HudOptions.color(MOON_PHASE, 0xFFFFFF);
        int pad = classic ? 0 : 3;
        String prefix = text("moon_prefix");
        int prefixWidth = font.width(prefix);
        int limit = Math.max(1, maxRowWidth(MOON_PHASE.zoom()) - prefixWidth - 2 * pad);
        var shown = measureText(value, limit);
        row(MOON_PHASE, prefixWidth + shown.width() + 2 * pad, font.lineHeight + (classic ? 1 : 3), box -> {
            if (!classic) panel(box, color);
            int x = box.x + pad, y = box.y + (classic ? 1 : 2);
            g.drawString(font, prefix, x, y, color);
            g.drawString(font, shown.text(), x + prefixWidth, y, bloodMoon ? 0xFF5555 : color);
        });
    }

    private static Language labelLanguage;
    private static final EnumMap<Widget,String> LABELS = new EnumMap<>(Widget.class);

    void line(Widget widget, String value, int color) {
        Language language = Language.getInstance();
        if (labelLanguage != language) {
            labelLanguage = language;
            LABELS.clear();
        }
        String label = LABELS.computeIfAbsent(widget, w -> w.label().getString());
        if (HudOptions.CLASSIC.get()) {
            badge(widget,label + ": " + value,color);
            return;
        }
        int labelWidth = font.width(label);
        int limit = Math.max(16, width / 2 - labelWidth - 16);
        var fitted = measureText(value,limit);
        String shown = fitted.text();
        row(widget, labelWidth + fitted.width() + 12, font.lineHeight + 3, box -> {
            panel(box, color);
            g.drawString(font, label, box.x + 3, box.y + 2, color);
            g.drawString(font, shown, box.x + 8 + labelWidth, box.y + 2, 0xFFFFFF);
        });
    }

    void badge(Widget widget, String text, int color) {
        var fitted = measureText(text, Math.max(55, width / 2 - 12));
        String shown = fitted.text();
        if (HudOptions.CLASSIC.get()) {
            row(widget,fitted.width(),font.lineHeight + 1,box -> g.drawString(font,shown,box.x,box.y + 1,color));
            return;
        }
        row(widget, fitted.width() + 10, font.lineHeight + 4, box -> {
            panel(box, color);
            g.drawString(font, shown, box.x + 5, box.y + 3, color);
        });
    }

    void item(Widget widget, ItemStack icon, String text, int color) {
        int tint = widget == ARROWS && color == 0xFF6969 ? color : HudOptions.color(widget,color);
        if (HudOptions.CLASSIC.get() && widget == BLOCK) {
            var fitted = measureText(text,Math.max(45,width / 3 - 28));
            int pad = icon.isEmpty() ? 5 : 26;
            row(widget,pad + fitted.width() + 6,20,box -> {
                if (BACKGROUND.on()) {
                    g.fill(box.x,box.y,box.x + box.width,box.y + box.height,0xD0100010);
                    g.renderOutline(box.x + 1,box.y + 1,box.width - 2,box.height - 2,0xA0521698);
                }
                if (!icon.isEmpty()) g.renderItem(icon,box.x + 4,box.y + 2);
                g.drawString(font,fitted.text(),box.x + pad,box.y + 6,tint);
            });
        } else decorated(widget,icon,text,tint,-1,false);
    }

    void decorated(Widget widget, ItemStack icon, String text, int color, float fraction, boolean large) {
        var fitted = measureText(text, Math.max(45, width / 3 - 28));
        String shown = fitted.text();
        boolean hasIcon = !icon.isEmpty(), hasBar = fraction >= 0;
        int bar = large ? 5 : 3;
        int w = Math.max(hasBar ? (large ? 70 : 34) : 10,fitted.width() + (hasIcon ? (shown.isEmpty() ? 22 : 27) : 10));
        int top = hasIcon ? 20 : shown.isEmpty() ? 5 : font.lineHeight + 4;
        row(widget,w,top + (hasBar ? bar + 3 : 0),box -> {
            panel(box,color);
            boolean left = widget == PICKUP || widget == GAME_TIME || widget == BLOCK;
            if (!shown.isEmpty()) g.drawString(font,shown,box.x + (hasIcon && left ? 23 : 4),box.y + (top - font.lineHeight) / 2,color);
            if (hasIcon) g.renderItem(icon,box.x + (left || shown.isEmpty() ? 3 : box.width - 18),box.y + 2);
            if (hasBar && box.width > 8) {
                int x = box.x + 4, y = box.y + top;
                g.fill(x,y,box.x + box.width - 4,y + bar,1,0xFF353638);
                int fill = Math.round((box.width - 8) * Mth.clamp(fraction,0F,1F));
                if (fill > 0) g.fill(x,y,x + fill,y + bar,2,0xFF000000 | color);
            }
        });
    }

    void effect(String description, MobEffectInstance effect) {
        var fitted = measureText(description, Math.max(52, width / 3 - 28));
        String shown = fitted.text();
        int color = HudOptions.color(POTIONS,0xFFFFFF);
        row(POTIONS, fitted.width() + 27, 21, box -> {
            panel(box, color);
            g.drawString(font, shown, box.x + 4, box.y + 6, color);
            g.blit(box.x + box.width - 20, box.y + 1, 0, 18, 18, mc.getMobEffectTextures().get(effect.getEffect()));
        });
    }

    private record FittedText(String text, int width) {}

    private FittedText measureText(String text, int max) {
        int width = font.width(text);
        if (width <= max) return new FittedText(text,width);
        String shown = truncate(text,max);
        return new FittedText(shown,font.width(shown));
    }

    String fit(String text, int max) {
        return font.width(text) <= max ? text : truncate(text,max);
    }

    private String truncate(String text, int max) {
        return font.plainSubstrByWidth(text, Math.max(0, max - font.width("…"))) + "…";
    }
}
