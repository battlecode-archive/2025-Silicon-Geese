package gen_ocide;

import battlecode.common.MapLocation;

public class BresenhamLine {
    public static FastSet line = new FastSet();

    public static void createLine(MapLocation a, MapLocation b){
        line.clear();
        int x = a.x;
        int y = a.y;
        int dy = b.y - a.y;
        int dx = b.x - a.x;
        int sx = (int) Math.signum(dx);
        int sy = (int) Math.signum(dy);
        dx = Math.abs(dx);
        dy = Math.abs(dy);
        int d = Math.max(dx, dy);
        int r  = d/2;
        if (dx > dy) {
            for (int i = 0; i < d; i++) {
                line.addLocation(new MapLocation(x, y));
                x += sx;
                r += dy;
                if (r >= dx){
                    line.addLocation(new MapLocation(x, y));
                    y += sy;
                    r -= dx;
                }
            }
        } else {
            for (int i = 0; i < d; i++) {
                line.addLocation(new MapLocation(x, y));
                y += sy;
                r += dx;
                if (r >= dy) {
                    line.addLocation(new MapLocation(x, y));
                    x += sx;
                    r -= dy;
                }
            }
        }
    }
}
