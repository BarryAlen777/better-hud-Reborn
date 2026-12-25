package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudCanvas.Box;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Anchor;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Group;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.*;

final class HudLayoutScreen extends Screen {
    private static final int PANEL_BOTTOM = 89;
    private static final List<Widget> MOVABLE = Arrays.stream(Widget.values()).filter(w -> w.x != null).toList();
    private final Screen parent;
    private final Map<Widget, Box> live = new LinkedHashMap<>();
    private Widget selected;
    private Box selectedBox;
    private Drag drag;
    private boolean controls = true, dirty;
    private int panelX, panelWidth;
    private Button name, anchor, smaller, scale, larger;

    private record Drag(Box box, double startX, double startY, int offsetX, int offsetY) {}

    HudLayoutScreen(Screen parent, Widget initial) {
        super(tr("editor"));
        this.parent = parent;
        selected = initial;
    }

    @Override protected void init() {
        selectedBox = null;
        drag = null;
        name = anchor = smaller = scale = larger = null;
        if (!controls) return;
        panelWidth = Math.min(306, width - 12);
        panelX = (width - panelWidth) / 2;
        button(panelX, 6, 22, Component.literal("‹"), () -> cycle(-1));
        name = button(panelX + 24, 6, panelWidth - 48, selected.label(), () -> cycle(1));
        button(panelX + panelWidth - 22, 6, 22, Component.literal("›"), () -> cycle(1));
        int part = (panelWidth - 4) / 3;
        anchor = button(panelX, 29, part, anchorLabel(), this::cycleAnchor);
        button(panelX + part + 2, 29, part, tr("reset_short"), this::reset);
        button(panelX + 2 * (part + 2), 29, panelWidth - 2 * (part + 2), tr("save_layout"), this::onClose);
        smaller = button(panelX, 52, 22, Component.literal("−"), () -> zoomBy(-SCALE_STEP));
        smaller.setTooltip(Tooltip.create(tr("scale_down")));
        scale = button(panelX + 24, 52, panelWidth - 48, scaleLabel(), () -> setScale(DEFAULT_SCALE));
        scale.setTooltip(Tooltip.create(tr("scale_reset")));
        larger = button(panelX + panelWidth - 22, 52, 22, Component.literal("+"), () -> zoomBy(SCALE_STEP));
        larger.setTooltip(Tooltip.create(tr("scale_up")));
        select(selected);
    }

    private Button button(int x, int y, int w, Component text, Runnable action) {
        return addRenderableWidget(Button.builder(text, b -> action.run()).bounds(x, y, w, 20).build());
    }

    private static Component tr(String key) { return Component.translatable("betterhud.screen." + key); }

    private Widget hit(double x, double y) {
        if (selectedBox != null && selectedBox.contains(x, y)) return selected;
        Widget top = null;
        for (var entry : live.entrySet()) if (entry.getValue().contains(x, y)) top = entry.getKey();
        return top;
    }

    private void select(Widget widget) {
        selected = widget;
        selectedBox = live.get(widget);
        if (name != null) name.setMessage(widget.label());
        if (anchor != null) {
            anchor.setMessage(anchorLabel());
            anchor.active = true;
        }
        updateScaleButtons();
    }

    private Component scaleLabel() {
        return Component.translatable("betterhud.screen.scale", selected.scalePercent());
    }

    private void updateScaleButtons() {
        if (scale == null) return;
        int percent = selected.scalePercent();
        smaller.active = percent > MIN_SCALE;
        larger.active = percent < MAX_SCALE;
        scale.setMessage(scaleLabel());
    }

    private void zoomBy(int delta) { setScale(selected.scalePercent() + delta); }

    private void setScale(int percent) {
        int next = Mth.clamp(percent, MIN_SCALE, MAX_SCALE);
        if (next == selected.scalePercent()) return;
        drag = null;
        selected.scale.set(next);
        changed();
    }

    private Component anchorLabel() {
        return Component.translatable("betterhud.anchor." + selected.anchor().name().toLowerCase(Locale.ROOT));
    }

    private void cycle(int step) {
        select(MOVABLE.get(Math.floorMod(MOVABLE.indexOf(selected) + step, MOVABLE.size())));
    }

    private void reset() {
        HudPosition.reset(selected);
        changed();
    }

    private void cycleAnchor() {
        Anchor current = selected.anchor();
        selected.anchor.set(current.ordinal() >= Anchor.BOTTOM_RIGHT.ordinal() ? Anchor.AUTO : Anchor.values()[current.ordinal() + 1]);
        HudOptions.detach(selected);
        selected.x.set(0);
        selected.y.set(0);
        changed();
    }

    private void changed() {
        dirty = true;
        if (anchor != null) anchor.setMessage(anchorLabel());
        updateScaleButtons();
    }

    void record(Widget widget, Box box) {
        if (widget.x != null) live.merge(widget, box, Box::union);
    }

    void beginFrame() { live.clear(); }

    private Box placeholder(GuiGraphics g) {
        if (selected.group == Group.VANILLA) return HudVanilla.previewBox(selected, minecraft, width, height);
        int w = Math.max(36, font.width(selected.label()) + 12);
        int h = font.lineHeight + 5;
        switch (selected) {
            case DURABILITY, ARROWS, HELD, PICKUP, POTIONS -> { w += 18; h = 21; }
            case COMPASS -> { w = Math.min(156, width / 2); h = 17; }
            case SIGN -> { w = Math.max(w, 67); h = 4 * (font.lineHeight + 1) + 6; }
            case MOB -> { w = Math.min(170, width / 2); h = 20; }
            case PLAYER -> { w = Math.max(w, 78); h = 31; }
            default -> { }
        }
        return new HudCanvas(g, width, height).preview(selected, w, h);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null) renderBackground(g);
        boolean missing = !live.containsKey(selected);
        selectedBox = missing ? placeholder(g) : live.get(selected);
        Widget hovered = hit(mouseX, mouseY);
        for (var entry : live.entrySet()) {
            if (entry.getKey() != selected) outline(g, entry.getValue(), entry.getKey() == hovered ? 0xFFBCEEFF : 0x506EAAAD);
        }
        if (missing) {
            Box box = selectedBox;
            g.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), 0xDB132230);
            String text = font.plainSubstrByWidth(selected.label().getString(), Math.max(1, box.width() - 4));
            g.enableScissor(box.x(), box.y(), box.x() + box.width(), box.y() + box.height());
            g.drawCenteredString(font, text, box.x() + box.width() / 2, box.y() + (box.height() - font.lineHeight) / 2, 0xE5FAFF);
            g.disableScissor();
        }
        outline(g, selectedBox, drag == null ? 0xFF53E2F5 : 0xFFFFD479);
        if (controls) {
            g.fill(panelX - 3, 3, panelX + panelWidth + 3, PANEL_BOTTOM, 0xDA101823);
            String hint = tr(missing ? "drag_placeholder" : "drag_hint").getString();
            g.drawCenteredString(font, font.plainSubstrByWidth(hint, panelWidth), width / 2, 77, 0xDDEBF5);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static void outline(GuiGraphics g, Box box, int color) {
        g.renderOutline(box.x(), box.y(), box.width(), box.height(), color);
    }

    private boolean overToolbar(double x, double y) {
        return controls && x >= panelX - 3 && x < panelX + panelWidth + 3 && y >= 3 && y < PANEL_BOTTOM;
    }

    @Override public boolean mouseScrolled(double x, double y, double amount) {
        if (super.mouseScrolled(x, y, amount)) return true;
        if (amount == 0 || drag != null || overToolbar(x, y)) return false;
        Widget widget = hit(x, y);
        if (widget == null) return false;
        select(widget);
        zoomBy(amount > 0 ? SCALE_STEP : -SCALE_STEP);
        return true;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || overToolbar(x, y)) return false;
        Widget widget = hit(x, y);
        if (widget == null) return false;
        Box box = widget == selected ? selectedBox : live.get(widget);
        select(widget);
        selectedBox = box;
        drag = new Drag(box, x, y, selected.dx(), selected.dy());
        return true;
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (drag == null || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseDragged(x, y, button, dx, dy);
        int mx = (int)Math.round(x - drag.startX()), my = (int)Math.round(y - drag.startY());
        if (mx == 0 && my == 0 && (selected.anchor().grid() || selected.anchor() == Anchor.AUTO)) return true;
        move(drag.box(), mx, my);
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        if (drag != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            drag = null;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    private void move(Box box, int dx, int dy) {
        int x = Mth.clamp(box.x() + dx, 0, Math.max(0, width - box.width()));
        int y = Mth.clamp(box.y() + dy, 0, Math.max(0, height - box.height()));
        if (drag != null && !hasAltDown()) {
            x = snap(x,box.width(),width,true);
            y = snap(y,box.height(),height,false);
        }
        if (selected.anchor() == Anchor.ABSOLUTE) {
            selected.x.set(x);
            selected.y.set(y);
        } else if (selected.anchor() == Anchor.RELATIVE) {
            int ox = drag == null ? selected.dx() : drag.offsetX();
            int oy = drag == null ? selected.dy() : drag.offsetY();
            selected.x.set(Mth.clamp(ox + x - box.x(),-Widget.LIMIT,Widget.LIMIT));
            selected.y.set(Mth.clamp(oy + y - box.y(),-Widget.LIMIT,Widget.LIMIT));
        } else {
            HudOptions.detach(selected);
            HudPosition.moveTo(selected, box, x, y, width, height);
        }
        changed();
    }

    private int snap(int position,int size,int limit,boolean horizontal) {
        int best = position, distance = 5;
        for (int candidate : new int[]{0,(limit - size) / 2,limit - size}) {
            int gap = Math.abs(candidate - position);
            if (gap < distance) { best = candidate; distance = gap; }
        }
        for (var entry : live.entrySet()) {
            if (entry.getKey() == selected) continue;
            Box other = entry.getValue();
            int start = horizontal ? other.x() : other.y(), length = horizontal ? other.width() : other.height();
            for (int candidate : new int[]{start - size - 2,start,start + (length - size) / 2,start + length - size,start + length + 2}) {
                int gap = Math.abs(candidate - position);
                if (gap < distance) { best = candidate; distance = gap; }
            }
        }
        return Mth.clamp(best,0,Math.max(0,limit - size));
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_H) {
            controls = !controls;
            rebuildWidgets();
            return true;
        }
        int dx = 0, dy = 0;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT -> dx = -1;
            case GLFW.GLFW_KEY_RIGHT -> dx = 1;
            case GLFW.GLFW_KEY_UP -> dy = -1;
            case GLFW.GLFW_KEY_DOWN -> dy = 1;
            default -> { return super.keyPressed(key, scanCode, modifiers); }
        }
        if (selectedBox != null) {
            int step = hasShiftDown() ? 10 : 1;
            move(selectedBox, dx * step, dy * step);
        }
        return true;
    }

    @Override public void onClose() { minecraft.setScreen(parent); }

    @Override public void removed() {
        if (dirty) HudSettings.spec().save();
        dirty = false;
    }

    @Override public boolean isPauseScreen() { return false; }
}
