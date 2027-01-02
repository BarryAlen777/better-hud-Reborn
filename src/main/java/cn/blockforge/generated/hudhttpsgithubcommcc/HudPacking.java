package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.ArrayList;
import java.util.List;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudCanvas.Box;

/** Occupied rectangles for one frame, in scaled GUI pixels. Never writes layout settings. */
final class HudPacking {
    private final List<Obstacle> occupied = new ArrayList<>();
    private final int width, height;

    private record Obstacle(Box box, boolean fixed) {}

    HudPacking(int width, int height) {
        this.width = width;
        this.height = height;
    }

    void reserve(Box box, boolean fixed) { occupied.add(new Obstacle(box, fixed)); }

    Box fitManual(Box preferred, boolean up, int gap) {
        // Snapping or aligning exactly at an edge is intentional; only an actual overlap makes it yield.
        for (Obstacle obstacle : occupied) {
            if (intersects(preferred,preferred.x(),preferred.y(),obstacle.box(),0)) return fit(preferred,up,gap);
        }
        return preferred;
    }

    Box fit(Box preferred, boolean up, int gap) {
        if (preferred.width() > width || preferred.height() > height) return preferred;
        // Keep the original column, including its alignment and user offset, whenever possible.
        int y = column(preferred,preferred.x(),up,gap);
        if (y == preferred.y()) return preferred;
        if (y >= 0) return new Box(preferred.x(),y,preferred.width(),preferred.height());

        // On small screens, use lanes next to the occupied rectangles or at the screen edges.
        Box best = preferred;
        int distance = Integer.MAX_VALUE;
        for (int i = -1; i < occupied.size(); i++) {
            Obstacle obstacle = i < 0 ? null : occupied.get(i);
            for (int side = 0; side < 2; side++) {
                int x = obstacle == null ? (side == 0 ? 0 : width - preferred.width())
                        : lane(preferred,obstacle,side,gap);
                int dx = Math.abs(x - preferred.x());
                if (x < 0 || x + preferred.width() > width || dx >= distance) continue;
                y = column(preferred,x,up,gap);
                if (y < 0) continue;
                int cost = dx + Math.abs(y - preferred.y());
                if (cost < distance) {
                    best = new Box(x,y,preferred.width(),preferred.height());
                    distance = cost;
                }
            }
        }
        // When even the margins no longer fit, prefer touching to covering another widget.
        if (best == preferred && gap > 0) return fit(preferred,up,0);
        return best;
    }

    private static int lane(Box box, Obstacle obstacle, int side, int gap) {
        Box b = obstacle.box();
        // Fixed obstacles don't require a margin. Include lanes that only just fit beside them.
        int margin = obstacle.fixed() ? 0 : gap;
        return side == 0 ? b.x() - margin - box.width() : b.x() + b.width() + margin;
    }

    private int column(Box box, int x, boolean up, int gap) {
        int y = scan(box,x,up,gap);
        return y >= 0 ? y : scan(box,x,!up,gap);
    }

    private int scan(Box box, int x, boolean up, int gap) {
        int y = box.y();
        while (y >= 0 && y + box.height() <= height) {
            int next = y;
            for (Obstacle obstacle : occupied) {
                Box b = obstacle.box();
                if (!intersects(box,x,y,b,obstacle.fixed() ? 0 : gap)) continue;
                next = up ? Math.min(next,b.y() - box.height() - gap)
                        : Math.max(next,b.y() + b.height() + gap);
            }
            if (next == y) return y;
            y = next;
        }
        return -1;
    }

    private static boolean intersects(Box box, int x, int y, Box obstacle, int margin) {
        return x + box.width() + margin > obstacle.x() && x < obstacle.x() + obstacle.width() + margin
                && y + box.height() + margin > obstacle.y() && y < obstacle.y() + obstacle.height() + margin;
    }
}
