package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudCanvas.Box;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;

/** Occupied rectangles for one frame, in scaled GUI pixels. Never writes layout settings. */
final class HudPacking {
    private static final int DRAG_OVERLAP = 2;
    private final List<Obstacle> occupied = new ArrayList<>();
    private final int width, height;
    private final EnumSet<Widget> dragOverlaps;
    private Obstacle moving;

    private record Obstacle(Box box, boolean fixed) {}

    HudPacking(int width, int height, EnumSet<Widget> dragOverlaps) {
        this.width = width;
        this.height = height;
        this.dragOverlaps = dragOverlaps;
    }

    void reserve(Box box, boolean fixed) { occupied.add(new Obstacle(box, fixed)); }

    void reserveMoving(Box box) {
        moving = new Obstacle(box, true);
        occupied.add(moving);
    }

    Box fit(Widget widget, Box preferred, boolean up, int gap) {
        boolean avoidMoving = true;
        if (dragOverlaps != null) {
            // Start yielding only after a real overlap; keep yielding through a one-pixel
            // graze until the preferred position is clear. Never test the displaced position.
            int depth = dragOverlaps.contains(widget) ? 1 : DRAG_OVERLAP;
            avoidMoving = moving != null && overlaps(preferred, moving.box(), depth);
            if (avoidMoving) dragOverlaps.add(widget);
            else dragOverlaps.remove(widget);
        }
        return fit(preferred, up, gap, avoidMoving);
    }

    private static boolean overlaps(Box a, Box b, int depth) {
        int w = Math.min(a.x() + a.width(), b.x() + b.width()) - Math.max(a.x(), b.x());
        int h = Math.min(a.y() + a.height(), b.y() + b.height()) - Math.max(a.y(), b.y());
        return w >= Math.min(depth, Math.min(a.width(), b.width()))
                && h >= Math.min(depth, Math.min(a.height(), b.height()));
    }

    private Box fit(Box preferred, boolean up, int gap, boolean avoidMoving) {
        // Keep the original column, including its alignment and user offset, whenever possible.
        int y = column(preferred, preferred.x(), up, gap, avoidMoving);
        if (y == preferred.y()) return preferred;
        if (y >= 0) return new Box(preferred.x(), y, preferred.width(), preferred.height());

        // A full column can occur with large GUI scales. A free lane starts or ends at
        // an occupied edge, so there is no need to search the screen pixel by pixel.
        Box best = preferred;
        int distance = Integer.MAX_VALUE;
        for (Obstacle obstacle : occupied) {
            Box b = obstacle.box();
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? b.x() - gap - preferred.width() : b.x() + b.width() + gap;
                int dx = Math.abs(x - preferred.x());
                if (x < 0 || x + preferred.width() > width || dx >= distance) continue;
                y = column(preferred, x, up, gap, avoidMoving);
                if (y < 0) continue;
                int cost = dx + Math.abs(y - preferred.y());
                if (cost < distance) {
                    best = new Box(x, y, preferred.width(), preferred.height());
                    distance = cost;
                }
            }
        }
        // When even the margins no longer fit, prefer touching to covering another widget.
        if (best == preferred && gap > 0) return fit(preferred, up, 0, avoidMoving);
        return best;
    }

    private int column(Box box, int x, boolean up, int gap, boolean avoidMoving) {
        int y = scan(box, x, up, gap, avoidMoving);
        return y >= 0 ? y : scan(box, x, !up, gap, avoidMoving);
    }

    private int scan(Box box, int x, boolean up, int gap, boolean avoidMoving) {
        int y = box.y();
        while (y >= 0 && y + box.height() <= height) {
            int next = y;
            for (Obstacle obstacle : occupied) {
                if (obstacle == moving && x == box.x() && y == box.y() && !avoidMoving) continue;
                Box b = obstacle.box();
                // Spacing still applies after a jump, but it does not trigger one around a fixed HUD.
                int margin = obstacle.fixed() ? 0 : gap;
                if (x + box.width() + margin <= b.x() || x >= b.x() + b.width() + margin
                        || y + box.height() + margin <= b.y() || y >= b.y() + b.height() + margin) continue;
                next = up ? Math.min(next, b.y() - box.height() - gap)
                        : Math.max(next, b.y() + b.height() + gap);
            }
            if (next == y) return y;
            // Each jump clears at least one blocker permanently in this direction.
            y = next;
        }
        return -1;
    }
}
