package cn.blockforge.generated.hudhttpsgithubcommcc;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.lwjgl.opengl.GL11;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudCanvas.Box;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Anchor;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Group;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.*;

final class HudLayoutScreen extends Screen {
    private static final int PANEL_BOTTOM = 89;
    private static final int SNAP_DISTANCE = 4, NEIGHBOR_GAP = 2;
    private static final int SCREEN_GUIDE = 0xF058E8FF, WIDGET_GUIDE = 0xFFFFD479;
    private static final List<Widget> MOVABLE = Arrays.stream(Widget.values()).filter(w -> w.x != null).toList();
    private final Screen parent;
    private final Map<Widget, Box> live = new LinkedHashMap<>();
    private HudEditorPreview preview;
    private Widget selected;
    private Box selectedBox, readoutPlaceholder;
    private Drag drag;
    private Snap snapX, snapY;
    private boolean controls = true, dirty;
    private int panelX, panelWidth;
    private Button name, anchor, smaller, scale, larger;

    private record Drag(Box box, double startX, double startY, Map<Widget,Box> targets) {}

    private enum Edge {
        START, CENTER, END;

        int offset(int size) {
            return switch (this) { case START -> 0; case CENTER -> size / 2; case END -> size; };
        }
    }

    private record Snap(int position, Edge moving, Widget target, Edge reference, int gap) {}

    HudLayoutScreen(Screen parent, Widget initial) {
        super(tr("editor"));
        this.parent = parent;
        selected = initial;
    }

    @Override protected void init() {
        live.clear();
        if (preview == null) preview = new HudEditorPreview(minecraft);
        selectedBox = null;
        stopDrag();
        name = anchor = smaller = scale = larger = null;
        if (!controls) return;
        panelWidth = Math.min(306, width - 12);
        panelX = (width - panelWidth) / 2;
        button(panelX, 6, 22, Component.literal("‹"), () -> cycle(-1));
        name = button(panelX + 24, 6, panelWidth - 48, selected.label(), () -> cycle(1));
        button(panelX + panelWidth - 22, 6, 22, Component.literal("›"), () -> cycle(1));
        int part = (panelWidth - 4) / 3;
        anchor = button(panelX, 29, part, anchorLabel(), this::cycleAnchor);
        anchor.setTooltip(Tooltip.create(tr("auto_yield_hint")));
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

    @Override public void tick() {
        super.tick();
        // Refresh the shared equipment and vanilla preview, but keep its geometry stable mid-drag.
        if (drag == null) preview = new HudEditorPreview(minecraft);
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
        stopDrag();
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
        stopDrag();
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
        stopDrag();
        HudPosition.reset(selected);
        changed();
    }

    private void cycleAnchor() {
        stopDrag();
        Anchor current = selected.anchor();
        selected.anchor.set(current.ordinal() >= Anchor.BOTTOM_RIGHT.ordinal() ? Anchor.AUTO : Anchor.values()[current.ordinal() + 1]);
        HudOptions.detach(selected);
        if (selected.placementOrder != null) selected.placementOrder.set(0);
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

    void reserveVanilla(HudPacking packing) {
        live.forEach((widget,box) -> {
            if (widget.group != Group.VANILLA || !HudVanilla.reservesSpace(widget)) return;
            packing.reserve(box,HudVanilla.manuallyPositioned(widget));
        });
        // A manually positioned preview may be a placeholder (for example, armor with no gear equipped).
        if (selected.group == Group.VANILLA && !live.containsKey(selected)
                && HudVanilla.manuallyPositioned(selected) && HudVanilla.reservesSpace(selected)) {
            packing.reserve(preview.position(selected,width,height),true);
        }
    }
    HudEditorPreview preview() { return preview; }
    Widget selectedWidget() { return selected; }
    void recordReadoutPlaceholder(Box box) { readoutPlaceholder = box; }

    Box readoutPlaceholderSize() {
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
        return new Box(0,0,w,h);
    }

    private Box placeholder(GuiGraphics g) {
        if (selected.group == Group.VANILLA) return preview.position(selected, width, height);
        if (readoutPlaceholder != null) return readoutPlaceholder;
        Box size = readoutPlaceholderSize();
        return new HudCanvas(g,width,height,this).preview(selected,size.width(),size.height(),live.values());
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.flush();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableBlend();
        // Keep the world color as the workspace background. Only use solid color without a world.
        if (minecraft.level == null) {
            g.fill(RenderType.guiOverlay(), 0, 0, width, height, 0xFF101B28);
            g.flush();
        }
        // Reset depth for the previews without clearing the visible world.
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        live.clear();
        readoutPlaceholder = null;
        preview.drawVanilla(g, width, height, this);
        ClientHud.drawPreview(g, width, height, this);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableBlend();
        var pose = g.pose();
        pose.pushPose();
        try {
            // The workspace is a screen, not part of the HUD or the server's overlays.
            pose.translate(0, 0, 500);
            renderWorkspace(g, mouseX, mouseY, partialTick);
            g.flush();
        } finally {
            pose.popPose();
        }
    }

    private void renderWorkspace(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean missing = !live.containsKey(selected);
        selectedBox = missing ? placeholder(g) : live.get(selected);
        Widget hovered = hit(mouseX, mouseY);
        if (drag != null && !hasAltDown()) {
            renderGuide(g, snapX, true);
            renderGuide(g, snapY, false);
        }
        for (var entry : live.entrySet()) {
            if (entry.getKey() != selected) outline(g, entry.getValue(), entry.getKey() == hovered ? 0xFFBCEEFF : 0x506EAAAD);
        }
        if (missing) {
            Box box = selectedBox;
            g.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), 0xDB132230);
            String text = font.plainSubstrByWidth(selected.label().getString(), Math.max(1, box.width() - 4));
            g.enableScissor(box.x(), box.y(), box.x() + box.width(), box.y() + box.height());
            try {
                g.drawCenteredString(font, text, box.x() + box.width() / 2, box.y() + (box.height() - font.lineHeight) / 2, 0xE5FAFF);
            } finally {
                g.disableScissor();
            }
        }
        outline(g, selectedBox, drag == null ? 0xFF53E2F5 : WIDGET_GUIDE);
        if (controls) {
            g.fill(panelX - 3, 3, panelX + panelWidth + 3, PANEL_BOTTOM, 0xF0101823);
            String hint = tr("drag_hint").getString();
            g.drawCenteredString(font, font.plainSubstrByWidth(hint, panelWidth), width / 2, 77, 0xDDEBF5);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderGuide(GuiGraphics g, Snap snap, boolean horizontal) {
        if (snap == null) return;
        int axisLimit = horizontal ? width : height;
        int spanLimit = horizontal ? height : width;
        Box target = snap.target() == null ? null : live.get(snap.target());
        if (snap.target() != null && target == null) return;
        int reference = target == null ? snap.reference().offset(axisLimit) : edge(target, snap.reference(), horizontal);
        int moving = edge(selectedBox, snap.moving(), horizontal);
        // Half-pixel rounding and proportional positions can differ by one GUI pixel.
        if (Math.abs(moving - reference - snap.gap()) > 1) return;
        if (target == null) {
            guideLine(g, horizontal, reference, axisLimit, 0, spanLimit, SCREEN_GUIDE);
            return;
        }
        int targetStart = horizontal ? target.y() : target.x();
        int targetEnd = targetStart + (horizontal ? target.height() : target.width());
        int movingStart = horizontal ? selectedBox.y() : selectedBox.x();
        int movingEnd = movingStart + (horizontal ? selectedBox.height() : selectedBox.width());
        if (snap.gap() == 0) {
            guideLine(g, horizontal, reference, axisLimit,
                    Math.max(0, Math.min(targetStart, movingStart) - 6),
                    Math.min(spanLimit, Math.max(targetEnd, movingEnd) + 6), WIDGET_GUIDE);
        } else {
            // Show both facing edges for the existing two-pixel spacing snap.
            guideLine(g, horizontal, reference, axisLimit, Math.max(0, targetStart - 6), Math.min(spanLimit, targetEnd + 6), WIDGET_GUIDE);
            guideLine(g, horizontal, moving, axisLimit, Math.max(0, movingStart - 6), Math.min(spanLimit, movingEnd + 6), WIDGET_GUIDE);
        }
    }

    private static int edge(Box box, Edge edge, boolean horizontal) {
        return horizontal ? box.x() + edge.offset(box.width()) : box.y() + edge.offset(box.height());
    }

    private static void guideLine(GuiGraphics g, boolean horizontal, int line, int limit, int start, int end, int color) {
        if (start >= end || limit <= 0) return;
        int at = Mth.clamp(line, 0, limit - 1);
        if (horizontal) g.fill(at, start, at + 1, end, color);
        else g.fill(start, at, end, at + 1, color);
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
        // Snap to the original positions, not the positions shifted by packing mid-drag.
        drag = new Drag(box,x,y,new LinkedHashMap<>(live));
        return true;
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (drag == null || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseDragged(x, y, button, dx, dy);
        int mx = (int)Math.round(x - drag.startX()), my = (int)Math.round(y - drag.startY());
        if (mx == 0 && my == 0 && (selected.anchor().grid() || selected.anchor() == Anchor.AUTO)) return true;
        // Live text can change size (FPS, clocks, etc.) while being dragged.
        Box start = drag.box();
        Box current = live.getOrDefault(selected, selectedBox != null ? selectedBox : start);
        move(new Box(start.x(), start.y(), current.width(), current.height()), mx, my);
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        if (drag != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            stopDrag();
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    private void stopDrag() {
        drag = null;
        snapX = snapY = null;
    }

    private void move(Box box, int dx, int dy) {
        int x = Mth.clamp(box.x() + dx, 0, Math.max(0, width - box.width()));
        int y = Mth.clamp(box.y() + dy, 0, Math.max(0, height - box.height()));
        if (drag != null && !hasAltDown()) {
            snapX = snap(x, box.width(), width, true);
            snapY = snap(y, box.height(), height, false);
            if (snapX != null) x = snapX.position();
            if (snapY != null) y = snapY.position();
        } else {
            snapX = snapY = null;
        }
        if (selected.anchor() == Anchor.ABSOLUTE) {
            selected.x.set(x);
            selected.y.set(y);
        } else if (selected.anchor() == Anchor.RELATIVE) {
            Widget parent = HudOptions.attachment(selected).widget();
            Box reference = parent == null || parent == selected || !parent.on() ? null
                    : parent.group == Group.VANILLA ? preview.position(parent,width,height) : live.get(parent);
            HudPosition.moveRelativeTo(selected,reference,box,x,y,width,height);
        } else {
            HudOptions.detach(selected);
            HudPosition.moveTo(selected, box, x, y, width, height);
        }
        prioritizeSelectedPosition();
        changed();
    }

    private void prioritizeSelectedPosition() {
        if (selected.placementOrder == null) return;
        int highest = 0;
        for (Widget widget : MOVABLE) {
            if (widget != selected && widget.placementOrder != null) highest = Math.max(highest,widget.placementOrder.get());
        }
        if (selected.placementOrder.get() <= highest && highest < Integer.MAX_VALUE) selected.placementOrder.set(highest + 1);
    }

    private Snap snap(int position, int size, int limit, boolean horizontal) {
        int max = Math.max(0, limit - size);
        Snap best = null;
        for (Edge edge : Edge.values()) {
            int candidate = edge.offset(limit) - edge.offset(size);
            best = nearer(best, candidate, position, max, edge, null, edge, 0);
        }
        for (var entry : drag.targets().entrySet()) {
            Widget widget = entry.getKey();
            if (widget == selected) continue;
            Box other = entry.getValue();
            int start = edge(other, Edge.START, horizontal), end = edge(other, Edge.END, horizontal);
            best = nearer(best, start - size - NEIGHBOR_GAP, position, max, Edge.END, widget, Edge.START, -NEIGHBOR_GAP);
            best = nearer(best, start, position, max, Edge.START, widget, Edge.START, 0);
            best = nearer(best, edge(other, Edge.CENTER, horizontal) - size / 2, position, max, Edge.CENTER, widget, Edge.CENTER, 0);
            best = nearer(best, end - size, position, max, Edge.END, widget, Edge.END, 0);
            best = nearer(best, end + NEIGHBOR_GAP, position, max, Edge.START, widget, Edge.END, NEIGHBOR_GAP);
        }
        return best;
    }

    private static Snap nearer(Snap best, int candidate, int position, int max, Edge moving, Widget target, Edge reference, int gap) {
        int distance = Math.abs(candidate - position);
        if (candidate < 0 || candidate > max || distance > SNAP_DISTANCE
                || (best != null && distance >= Math.abs(best.position() - position))) return best;
        return new Snap(candidate, moving, target, reference, gap);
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
            stopDrag();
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
