package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.Align;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.Attachment;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.Option;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Anchor;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;

final class HudOptionScreen extends Screen {
    private final Screen parent;
    private final Widget widget;
    private final List<AbstractWidget> scrolling = new ArrayList<>();
    private final List<Consumer<GuiGraphics>> labels = new ArrayList<>();
    private final List<Channel> channels = new ArrayList<>();
    private int top, cx, scroll, limit, rail, thumb;
    private boolean draggingRail;
    private EditBox hex;

    HudOptionScreen(Screen parent, Widget widget) {
        super(widget == null ? tr("global") : Component.translatable("betterhud.screen.widget_options",widget.label()));
        this.parent = parent;
        this.widget = widget;
    }

    @Override protected void init() {
        cx = width / 2;
        top = height >= 440 ? 74 : 46;
        rail = cx + Math.min(171,cx - 9);
        draggingRail = false;
        scrolling.clear(); labels.clear(); channels.clear();
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b -> onClose()).bounds(cx - 100,top - 25,200,20).build());
        int y = top;
        Component help = widget == null ? null : HudScreen.widgetHint(widget);
        if (help != null) y = description(y,help);
        // On the XP page, show the riding toggle before the layout controls.
        if (widget != null && widget != Widget.EXPERIENCE && widget.x != null) y = position(y);
        if (widget != null && HudOptions.palette(widget) != null) y = color(y,HudOptions.palette(widget));
        List<Option> options = HudOptions.options(widget);
        boolean first = true;
        for (Option option : options) {
            if (!show(option)) continue;
            if (first) { y = heading(y,tr("details")); first = false; }
            int span = Math.min(290,width - 30), x = cx - span / 2;
            var name = new StringWidget(x,y,Math.max(1,span - 122),20,option.label(),font).alignLeft();
            name.active = false;
            addScrolling(name);
            int start = cx + span / 2 - 118;
            Button value = button(start + 20,y,78,option.display(),b -> { option.change(1); b.setMessage(option.display()); });
            Button previous = button(start,y,19,Component.literal("‹"),b -> { option.change(-1); value.setMessage(option.display()); });
            Button next = button(start + 99,y,19,Component.literal("›"),b -> { option.change(1); value.setMessage(option.display()); });
            Component hint = option.hint();
            if (hint != null) {
                name.setTooltip(Tooltip.create(hint));
                value.setTooltip(Tooltip.create(hint));
                previous.setTooltip(Tooltip.create(hint));
                next.setTooltip(Tooltip.create(hint));
            }
            y += 23;
        }
        if (widget == Widget.EXPERIENCE) y = position(y);
        if (!options.isEmpty() || widget != null && widget.x != null) {
            button(cx - 100,y + 4,200,tr("reset_options"),b -> {
                options.forEach(Option::reset);
                if (widget != null && widget.x != null) HudPosition.reset(widget);
                scroll = 0; rebuildWidgets();
            });
            y += 30;
        }
        limit = Math.max(0,y + 8 - height);
        int track = height - top - 5;
        thumb = Math.max(18,track * track / (track + limit));
        if (scroll > limit) { scroll = limit; rebuildWidgets(); return; }
        for (var control : scrolling) control.visible = control.getY() >= top && control.getY() + control.getHeight() <= height;
    }

    private boolean show(Option option) {
        if (option.key().equals("color") || option.key().equals("classicColor") || option.key().equals("attachTo")) return false;
        if (option.key().equals("contentAlign")) return widget.anchor() != Anchor.RELATIVE && widget.group != HudSettings.Group.VANILLA;
        if (widget != Widget.DURABILITY) return true;
        return switch (option.key()) {
            case "classicHands", "classicName", "classicBars" -> HudOptions.CLASSIC.get();
            case "includeHands", "showName", "bars" -> !HudOptions.CLASSIC.get();
            default -> true;
        };
    }

    private int position(int y) {
        y = heading(y,tr("position"));
        Anchor mode = widget.anchor();
        cycle(y,mode.grid() ? tr("direction") : anchor(mode),this::changeMode);
        y += 24;
        if (mode == Anchor.RELATIVE) {
            Widget p = HudOptions.attachment(widget).widget();
            cycle(y,Component.translatable("betterhud.screen.parent",p == null ? tr("screen") : p.label()),this::changeParent);
            y += 26;
            int left = cx - 120, center = cx - 30, right = cx + 60;
            centered(left + 30,y,tr("point")); centered(cx,y,tr("pivot")); centered(right + 30,y,tr("alignment"));
            y += 13;
            grid(left,y,HudPosition.point(widget),false,a -> widget.point.set(a));
            grid(center,y,HudPosition.pivot(widget),false,a -> widget.pivot.set(a));
            boolean linked = !widget.pivot.get().grid();
            button(cx - 55,y + 20,20,Component.literal(linked ? "=" : "≠"),b -> {
                widget.pivot.set(linked ? HudPosition.point(widget) : Anchor.AUTO); rebuildWidgets();
            }).setTooltip(Tooltip.create(tr("link_pivot")));
            if (widget.group != HudSettings.Group.VANILLA) {
                Align align = HudOptions.align(widget);
                Anchor mark = switch (align) { case LEFT -> Anchor.LEFT; case RIGHT -> Anchor.RIGHT; case CENTER -> Anchor.CENTER; default -> Anchor.AUTO; };
                grid(right,y,mark,true,a -> HudOptions.setAlign(widget,Align.values()[a.column() + 1]));
                button(cx + 35,y + 20,20,Component.literal(align == Align.AUTO ? "=" : "≠"),b -> {
                    HudOptions.setAlign(widget,align == Align.AUTO ? Align.values()[HudPosition.pivot(widget).column() + 1] : Align.AUTO);
                    rebuildWidgets();
                }).setTooltip(Tooltip.create(tr("link_content")));
            } else centered(right + 30,y + 26,Component.literal("—"));
            y += 65;
        } else if (mode == Anchor.AUTO || mode.grid()) {
            Anchor current = mode == Anchor.AUTO && HudOptions.CLASSIC.get() ? HudPosition.classicAnchor(widget) : mode;
            grid(cx - 78,y,current,false,a -> { widget.anchor.set(a); widget.x.set(0); widget.y.set(0); });
            label(cx - 8,y + 12,anchor(current),110);
            button(cx - 8,y + 29,88,tr("reset_short"),b -> { HudPosition.reset(widget); rebuildWidgets(); });
            y += 64;
        } else {
            centered(cx,y + 3,tr(mode == Anchor.ABSOLUTE ? "absolute_hint" : "free_hint")); y += 17;
        }
        if (mode != Anchor.FREE) {
            coordinate(cx - 111,y,"X",widget.x); coordinate(cx + 3,y,"Y",widget.y); y += 24;
        }
        button(cx - 100,y,200,tr("pick"),b -> minecraft.setScreen(new HudLayoutScreen(this,widget)));
        return y + 24;
    }

    private void changeMode(int delta) {
        Anchor old = widget.anchor();
        Anchor[] modes = {Anchor.AUTO,Anchor.RELATIVE,Anchor.ABSOLUTE,Anchor.FREE};
        int index = old == Anchor.RELATIVE ? 1 : old == Anchor.ABSOLUTE ? 2 : old == Anchor.FREE ? 3 : 0;
        Anchor next = modes[Math.floorMod(index + delta,modes.length)];
        if (next == Anchor.RELATIVE && old != Anchor.ABSOLUTE) {
            Anchor a = old.grid() ? old : HudPosition.classicAnchor(widget);
            widget.point.set(a.grid() ? a : Anchor.TOP_LEFT);
            widget.pivot.set(Anchor.AUTO);
        }
        if (next != Anchor.RELATIVE) HudOptions.detach(widget);
        widget.anchor.set(next); widget.x.set(0); widget.y.set(0);
        rebuildWidgets();
    }

    private void changeParent(int delta) {
        Attachment[] values = Attachment.values();
        int i = HudOptions.attachment(widget).ordinal();
        do { i = Math.floorMod(i + delta,values.length); } while (!HudOptions.validParent(widget,values[i]));
        HudOptions.setParent(widget,values[i]); rebuildWidgets();
    }

    private void coordinate(int x,int y,String axis,IntValue number) {
        label(x,y + 6,Component.literal(axis),11);
        int min = widget.anchor() == Anchor.ABSOLUTE ? 0 : -Widget.LIMIT;
        EditBox field = new EditBox(font,x + 12,y + 1,67,18,Component.literal(axis));
        field.setMaxLength(6); field.setValue(number.get().toString());
        field.setFilter(s -> s.isEmpty() || min < 0 && s.equals("-") || s.matches("-?[0-9]{1,5}") && Integer.parseInt(s) >= min && Integer.parseInt(s) <= Widget.LIMIT);
        field.setResponder(s -> { if (!s.isEmpty() && !s.equals("-")) number.set(Integer.parseInt(s)); });
        addScrolling(field);
        for (int direction : new int[]{1,-1}) {
            addScrolling(Button.builder(Component.literal(direction == 1 ? "+" : "−"),b -> field.setValue(Integer.toString(
                    Mth.clamp(number.get() + direction * (hasShiftDown() ? 10 : 1),min,Widget.LIMIT))))
                    .bounds(x + 82,y + (direction == 1 ? 0 : 10),23,10).build());
        }
    }

    private void grid(int x,int y,Anchor value,boolean horizontal,Consumer<Anchor> select) {
        for (Anchor a : Anchor.values()) if (a.grid()) {
            Button cell = button(x + 20 * a.column(),y + 20 * a.row(),20,Component.literal(a == value ? "■" : ""),b -> { select.accept(a); rebuildWidgets(); });
            cell.active = !horizontal || a.row() == 1;
            cell.setTooltip(Tooltip.create(anchor(a)));
            if (a == value) cell.setFGColor(0xB2C3FF);
        }
    }

    private int color(int y,IntValue color) {
        y = heading(y,tr("color"));
        for (int shift : new int[]{16,8,0}) {
            Channel channel = new Channel(cx - 100,y,color,shift);
            channels.add(channel); addScrolling(channel); y += 23;
        }
        int row = y - scroll;
        hex = new EditBox(font,cx - 70,y + 1,91,18,tr("color"));
        hex.setMaxLength(7); hex.setValue(code(color));
        hex.setResponder(s -> {
            if (s.matches("#?[0-9A-Fa-f]{6}")) {
                color.set(Integer.parseInt(s.replace("#",""),16));
                channels.forEach(Channel::refresh);
            }
        });
        addScrolling(hex);
        labels.add(g -> { g.fill(cx - 100,row,cx - 75,row + 20,0xFF000000 | color.get()); g.renderOutline(cx - 100,row,25,20,0xFFCCCCCC); });
        button(cx + 24,y,76,tr("reset_color"),b -> hex.setValue(String.format("#%06X",color.getDefault())));
        return y + 26;
    }
    private static String code(IntValue color) { return String.format("#%06X",color.get()); }
    private final class Channel extends AbstractSliderButton {
        final IntValue color;
        final int shift;
        Channel(int x,int y,IntValue color,int shift) {
            super(x,y,200,20,Component.empty(),0);
            this.color = color; this.shift = shift;
            setFGColor(shift == 16 ? 0xFF7777 : shift == 8 ? 0x77FF77 : 0x809FFF);
            refresh();
        }
        void refresh() { value = ((color.get() >> shift) & 255) / 255.0; updateMessage(); }
        @Override protected void updateMessage() {
            setMessage(Component.translatable("betterhud.screen." + (shift == 16 ? "red" : shift == 8 ? "green" : "blue"),Math.round(value * 255)));
        }
        @Override protected void applyValue() {
            color.set((color.get() & ~(255 << shift)) | ((int)Math.round(value * 255) << shift));
            hex.setValue(code(color));
        }
    }

    private void cycle(int y,Component label,IntConsumer step) {
        button(cx - 100,y,20,Component.literal("‹"),b -> step.accept(-1));
        button(cx - 80,y,160,label,b -> step.accept(1));
        button(cx + 80,y,20,Component.literal("›"),b -> step.accept(1));
    }
    private int description(int y,Component text) {
        int span = Math.max(1,Math.min(290,width - 30));
        for (var line : font.split(text,span)) {
            int row = y - scroll;
            labels.add(g -> g.drawString(font,line,cx - span / 2,row,0xDDDDDD));
            y += font.lineHeight + 2;
        }
        return y + 8;
    }
    private int heading(int y,Component name) {
        int row = y + 7 - scroll, gap = font.width(name) / 2 + 6, half = Math.min(148,cx - 18);
        labels.add(g -> {
            g.fill(cx - half,row,cx - gap,row + 1,0xFFD3D3D3); g.fill(cx + gap,row,cx + half,row + 1,0xFFD3D3D3);
            g.drawCenteredString(font,name,cx,row - 4,0xFFFFFF);
        });
        return y + 17;
    }
    private void label(int x,int y,Component name,int max) {
        int row = y - scroll;
        String text = font.plainSubstrByWidth(name.getString(),max);
        labels.add(g -> g.drawString(font,text,x,row,0xFFFFFF));
    }
    private void centered(int x,int y,Component name) {
        int row = y - scroll; labels.add(g -> g.drawCenteredString(font,name,x,row,0xFFFFFF));
    }
    private <T extends AbstractWidget> T addScrolling(T control) {
        control.setY(control.getY() - scroll);
        scrolling.add(control);
        return addRenderableWidget(control);
    }
    private Button button(int x,int y,int w,Component label,Button.OnPress action) {
        return addScrolling(Button.builder(label,action).bounds(x,y,w,20).build());
    }
    private static Component anchor(Anchor a) { return Component.translatable("betterhud.anchor." + a.name().toLowerCase(Locale.ROOT)); }
    static Component tr(String key) { return Component.translatable("betterhud.screen." + key); }
    private void scrollTo(int value) {
        int next = Mth.clamp(value,0,limit);
        if (scroll != next) { scroll = next; rebuildWidgets(); }
    }
    @Override public boolean mouseScrolled(double x,double y,double delta) {
        if (delta == 0 || limit == 0) return false;
        scrollTo(scroll + (delta > 0 ? -23 : 23)); return true;
    }
    private void scrollRail(double y) {
        scrollTo((int)Math.round((y - top - thumb / 2.0) * limit / Math.max(1,height - top - 5 - thumb)));
        draggingRail = true;
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if (limit > 0 && button == 0 && x >= rail && x < rail + 8 && y >= top) { scrollRail(y); return true; }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if (draggingRail) { scrollRail(y); return true; }
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        draggingRail = false; return super.mouseReleased(x,y,button);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        renderBackground(g);
        g.drawCenteredString(font,title,cx,top - 40,0xFFFFFF);
        g.enableScissor(0,top,width,height);
        for (var label : labels) label.accept(g);
        g.disableScissor();
        if (limit > 0) {
            int y = top + (height - top - 5 - thumb) * scroll / limit;
            g.fill(rail,top,rail + 7,height - 5,0xCC000000);
            g.fill(rail,y,rail + 7,y + thumb,0xFF999999);
            g.fill(rail,y,rail + 6,y + thumb - 1,0xFFCCCCCC);
        }
        super.render(g,mx,my,delta);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void removed() { HudSettings.spec().save(); }
    @Override public boolean isPauseScreen() { return false; }
}
