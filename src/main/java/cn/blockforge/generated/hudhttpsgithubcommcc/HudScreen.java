package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Group;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudOptions.MenuOrder;

final class HudScreen extends Screen {
    private final Screen parent;
    private int page, last, start, footer;
    private Group group;
    private boolean changed;

    HudScreen(Screen parent) {
        super(tr("title"));
        this.parent = parent;
    }

    @Override protected void init() {
        int x = width / 2;
        start = height >= 440 ? 50 : 6;
        footer = height - start - 21;
        button(x - 150,start + 14,147,tr("return"),b -> onClose());
        button(x + 1,start + 14,127,state(Component.literal("Better HUD"),ClientHud.active()),b -> {
            HudOptions.MASTER.set(!ClientHud.active()); changed = true; rebuildWidgets();
        });
        settings(x + 130,start + 14,null);
        var entries = entries();
        boolean any = entries.stream().anyMatch(Widget::on);
        button(x - 150,start + 37,97,tr(group == null ? any ? "disable_every" : "enable_every" : any ? "disable_all" : "enable_all"),b -> setAll(!any));
        button(x - 49,start + 37,98,tr("layout"),b -> minecraft.setScreen(new HudLayoutScreen(this,Widget.COORDINATES)));
        button(x + 53,start + 37,97,tr("profiles"),b -> minecraft.setScreen(new HudManageScreen(this,true)));
        int sortY = start + (height >= 440 ? 74 : 61);
        button(x - 150,sortY,80,group == null ? tr("all") : Component.translatable("betterhud.group." + group.name().toLowerCase(Locale.ROOT)),b -> {
            Group[] groups = Group.values();
            group = group == null ? groups[0] : group.ordinal() + 1 == groups.length ? null : groups[group.ordinal() + 1];
            page = 0; rebuildWidgets();
        });
        sort(x - 67,sortY,49,MenuOrder.ALPHABETICAL,Component.literal("A-Z"));
        sort(x - 15,sortY,66,MenuOrder.ENABLED,tr("enabled"));
        sort(x + 54,sortY,74,MenuOrder.DRAW_ORDER,tr("draw_order"));
        button(x + 130,sortY,20,Component.literal("↕"),b -> minecraft.setScreen(new HudManageScreen(this,false))).setTooltip(Tooltip.create(tr("draw_order")));
        int first = sortY + 24, step = height >= 440 ? 24 : 22;
        int perPage = Math.max(1,(footer - first) / step);
        last = (entries.size() - 1) / perPage;
        page = Math.min(page,last);
        boolean preferJade = HudJadeCompatibility.enabled();
        for (int i = page * perPage; i < entries.size() && i < (page + 1) * perPage; i++) {
            Widget widget = entries.get(i);
            int y = first + (i % perPage) * step;
            Component help = widgetHint(widget);
            boolean options = !HudOptions.options(widget).isEmpty() || help != null;
            boolean delegated = widget.on() && HudJadeCompatibility.hides(widget,preferJade);
            boolean replaced = widget == Widget.POTION_ICONS && widget.on() && HudOptions.vanillaEffectIconsReplaced();
            Component text = delegated || replaced ? widget.label().copy().append(": ")
                    .append(tr(delegated ? "jade_managed" : "effects_replaced").copy().withStyle(ChatFormatting.GOLD))
                    : state(widget.label(),widget.on());
            Button toggle = button(x - 90,y,options ? 159 : 180,text,b -> {
                boolean enable = replaced || !widget.on();
                // An explicit click to show the vanilla icons takes priority over the replacement option.
                if (widget == Widget.POTION_ICONS && enable && HudOptions.vanillaEffectIconsReplaced()) {
                    HudOptions.EFFECT_HIDE_VANILLA.set(false);
                }
                widget.enabled.set(enable); changed = true; rebuildWidgets();
            });
            Component hint = delegated ? tr("jade_managed_hint") : replaced ? tr("effects_replaced_hint") : help;
            if (hint != null) toggle.setTooltip(Tooltip.create(hint));
            if (options) settings(x + 70,y,widget);
        }
        button(x - 150,footer,97,tr("previous"),b -> { page--; rebuildWidgets(); }).active = page > 0;
        button(x + 53,footer,97,tr("next"),b -> { page++; rebuildWidgets(); }).active = page < last;
    }

    private void settings(int x,int y,Widget widget) {
        Component help = widget == null ? null : widgetHint(widget);
        Component title = tr(widget == null ? "global" : "details");
        button(x,y,20,Component.literal("⚙"),b -> minecraft.setScreen(new HudOptionScreen(this,widget)))
                .setTooltip(Tooltip.create(help == null ? title : title.copy().append("\n").append(help)));
    }
    private void sort(int x,int y,int w,MenuOrder order,Component name) {
        boolean selected = HudOptions.MENU_ORDER.get() == order;
        button(x,y,w,selected ? name.copy().withStyle(ChatFormatting.AQUA) : name,b -> {
            HudOptions.MENU_ORDER.set(selected ? MenuOrder.DEFAULT : order); changed = true; page = 0; rebuildWidgets();
        });
    }
    private void setAll(boolean on) {
        for (Widget widget : entries()) widget.enabled.set(on);
        changed = true; rebuildWidgets();
    }
    private boolean included(Widget w) { return group == null ? w.group != Group.EXTRA : w.group == group; }
    private List<Widget> entries() {
        var widgets = Arrays.stream(Widget.values()).filter(this::included);
        java.text.Collator names = java.text.Collator.getInstance();
        java.util.Comparator<Widget> alphabet = (a,b) -> names.compare(a.label().getString(),b.label().getString());
        return switch (HudOptions.MENU_ORDER.get()) {
            case DEFAULT -> widgets.toList();
            case ALPHABETICAL -> widgets.sorted(alphabet).toList();
            case ENABLED -> widgets.sorted(java.util.Comparator.comparing((Widget w) -> !w.on()).thenComparing(alphabet)).toList();
            case DRAW_ORDER -> widgets.sorted(java.util.Comparator.comparingInt(w -> {
                var priority = HudOptions.priority(w);
                return priority == null ? w.ordinal() : priority.get();
            })).toList();
        };
    }
    private Button button(int x,int y,int w,Component text,Button.OnPress onPress) {
        return addRenderableWidget(Button.builder(text,onPress).bounds(x,y,w,20).build());
    }
    private Component state(Component name,boolean on) {
        return name.copy().append(": ").append(Component.translatable(on ? "options.on" : "options.off").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED));
    }
    static Component widgetHint(Widget widget) {
        return switch (widget) {
            case PLAYER, SCOREBOARD, POTIONS, VIGNETTE, HELMET, PORTAL, JUMP, EXPERIENCE ->
                    Component.translatable("betterhud.hint." + widget.key);
            default -> null;
        };
    }
    private static Component tr(String key) { return Component.translatable("betterhud.screen." + key); }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double amount) {
        if (amount == 0) return false;
        int next = Math.min(last,Math.max(0,page + (amount < 0 ? 1 : -1)));
        if (next == page) return false;
        page = next; rebuildWidgets(); return true;
    }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial) {
        super.render(g,mouseX,mouseY,partial);
        g.drawCenteredString(font,title,width / 2,start,0xFFFFFF);
        int count = 0,total = 0;
        for (Widget w : Widget.values()) if (included(w)) { total++; if (w.on()) count++; }
        g.drawString(font,count + "/" + total,5,5,0xDDDDDD);
        g.drawCenteredString(font,(page + 1) + " / " + (last + 1),width / 2,footer + 6,0xFFFFFF);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void removed() {
        if (changed) { HudSettings.spec().save(); changed = false; }
    }
    @Override public boolean isPauseScreen() { return false; }
}
