package cn.blockforge.generated.hudhttpsgithubcommcc;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudCanvas.Box;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Anchor;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;

final class HudPosition {
    // FREE stores thousandths of the available travel, so positions survive GUI scale changes.
    static Box free(Widget widget, int width, int height, int w, int h) {
        return new Box(pixel(widget.dx(), width - w), pixel(widget.dy(), height - h), w, h);
    }

    static void moveTo(Widget widget, Box box, int x, int y, int width, int height) {
        widget.anchor.set(Anchor.FREE);
        widget.x.set(fraction(x, width - box.width()));
        widget.y.set(fraction(y, height - box.height()));
    }

    static Anchor classicAnchor(Widget widget) {
        return switch (widget) {
            case SIGN, POTIONS, HEAL, SPEED, ELYTRA_FLIGHT -> Anchor.TOP_LEFT;
            case COMPASS, COORDINATES, BIOME, BLOCK, MOB, PLAYER, HORSE -> Anchor.TOP;
            case GAME_TIME, LOCAL_TIME, CONNECTION, LATENCY, TPS, MSPT, INVENTORY, XP, MOON_PHASE, WEATHER, SEASON, SOLAR_TERM -> Anchor.TOP_RIGHT;
            case FPS, CPS -> Anchor.BOTTOM_LEFT;
            case HELD -> Anchor.BOTTOM;
            case DURABILITY, LIGHT, SATURATION, PICKUP, ARROWS -> Anchor.BOTTOM_RIGHT;
            case DISTANCE -> Anchor.CENTER;
            default -> Anchor.AUTO;
        };
    }

    static void reset(Widget widget) {
        widget.anchor.set(Anchor.AUTO);
        widget.point.set(Anchor.TOP_LEFT);
        widget.pivot.set(Anchor.AUTO);
        HudOptions.detach(widget);
        HudOptions.setAlign(widget,HudOptions.Align.AUTO);
        if (widget.placementOrder != null) widget.placementOrder.set(0);
        widget.x.set(0);
        widget.y.set(0);
    }

    static Anchor point(Widget widget) {
        Anchor a = widget.point.get();
        return a.grid() ? a : Anchor.TOP_LEFT;
    }
    static Anchor pivot(Widget widget) {
        Anchor a = widget.pivot.get();
        return a.grid() ? a : point(widget);
    }

    // Relative: match a point on the child to a point on the parent, then offset.
    // Absolute: the top left is measured in GUI pixels, not window pixels.
    static Box precise(Widget widget, Box parent, int w, int h, int screenW, int screenH) {
        Box origin = widget.anchor() == Anchor.RELATIVE
                ? relativeOrigin(widget,parent,w,h,screenW,screenH) : new Box(0,0,w,h);
        return new Box(Mth.clamp(origin.x() + widget.dx(),0,Math.max(0,screenW - w)),
                Mth.clamp(origin.y() + widget.dy(),0,Math.max(0,screenH - h)),w,h);
    }

    static void moveRelativeTo(Widget widget, Box parent, Box shown, int x, int y, int width, int height) {
        Box origin = relativeOrigin(widget,parent,shown.width(),shown.height(),width,height);
        widget.x.set(Mth.clamp(x - origin.x(),-Widget.LIMIT,Widget.LIMIT));
        widget.y.set(Mth.clamp(y - origin.y(),-Widget.LIMIT,Widget.LIMIT));
    }

    private static Box relativeOrigin(Widget widget, Box parent, int w, int h, int screenW, int screenH) {
        Anchor a = point(widget), b = pivot(widget);
        if (parent == null) parent = new Box(0,0,screenW,screenH);
        return new Box(parent.x() + parent.width() * a.column() / 2 - w * b.column() / 2,
                parent.y() + parent.height() * a.row() / 2 - h * b.row() / 2,w,h);
    }

    static Box offset(Box base, int x, int y) {
        return new Box(base.x() + x, base.y() + y, base.width(), base.height());
    }

    static int extent(int size, float zoom) {
        return Math.max(1, Mth.ceil(size * zoom));
    }

    static void draw(GuiGraphics g, Box base, Box placed, float zoom, Runnable render) {
        if (zoom == 1F && base.x() == placed.x() && base.y() == placed.y()) {
            render.run();
            return;
        }
        g.flush();
        g.pose().pushPose();
        try {
            g.pose().translate(placed.x(), placed.y(), 0);
            g.pose().scale(zoom, zoom, 1);
            g.pose().translate(-base.x(), -base.y(), 0);
            render.run();
            g.flush();
        } finally {
            g.pose().popPose();
        }
    }

    private static int pixel(int fraction, int range) {
        return Math.round(Mth.clamp(fraction, 0, 1000) / 1000F * Math.max(0, range));
    }

    private static int fraction(int pixel, int range) {
        return range <= 0 ? 0 : Math.round(Mth.clamp(pixel, 0, range) * 1000F / range);
    }

    private HudPosition() {}
}
