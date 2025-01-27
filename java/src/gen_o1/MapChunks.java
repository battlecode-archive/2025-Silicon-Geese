package gen_o1;

import battlecode.common.MapLocation;

/** The chunk memory thingy */
public class MapChunks {

    /**
     * 64 nodes stored evenly spaced around the map. first bit is topleft, last is botright. <br>
     * 1s represent known active(enemy/empty tiles) nodes (random wanders select from these locs),
     * 0s represent unknown/ally (basically randomly path go here)
     * <br><br>
     * Upon initialization, every bit is set to 1 (aka unexplored)
     */
    public static long nodeMemory = 0xffff_ffff_ffff_ffffL;
    public static int numActiveLocations = 0;

    /** SET IN init() BASED ON MAP SIZE */
    public static float xOffset; // first node x-position
    public static float xGap; // x-dist between nodes. round to get final
    public static float yOffset; // first node y-position
    public static float yGap; // y-dist between nodes. round to get final

    /** initialize the stuff so that we know where tf people are talking about */
    public static void init(int mapW, int mapH) {
        xGap = mapW / 8.0f;
        yGap = mapH / 8.0f;

        xOffset = xGap / 2.0f;
        yOffset = yGap / 2.0f;
    }

    /**
     * Returns the location of the node represented by the `index`th bit in `nodeMemory`:
     * 0 is the highest-order bit, 1 is the next, etc...
     * <br>
     * <b>Requires that MapChunks.init() has been called!</b>
     */
    public static MapLocation getMapLocationFromIndex(int index) {
        // no vars cuz this saves bytecode i think.
        // lol i should prob be optimizng functions that actually get called a lot

        //noinspection IntegerDivisionInFloatingPointContext
        return new MapLocation(
                Math.round(xOffset + (index % 8) * xGap),
                Math.round(yOffset + (index / 8) * yGap)
        );
    }

    /** Sets the closest node to <code>activeLocation</code> to be active (1) */
    public static void setClosestNodeAsActive(MapLocation activeLocation) {

        int closestNodeIdx = getClosestNodeIndex(activeLocation);
        long mask = 1L << (63 - closestNodeIdx);

        boolean wasAlreadyActive = (nodeMemory & mask) != 0;

        nodeMemory |= mask;

        if (!wasAlreadyActive) {
            numActiveLocations++;
        }
    }

    /** Sets the closest node to <code>activeLocation</code> to be INactive (0) */
    public static void setClosestNodeAsInactive(MapLocation deadLocation) {
        int closestNodeIdx = getClosestNodeIndex(deadLocation);
        long mask = 1L << (63 - closestNodeIdx);

        boolean wasAlreadyInactive = (nodeMemory & mask) == 0;

        nodeMemory &= ~mask;

        if (!wasAlreadyInactive) {
            numActiveLocations--;
        }
    }

    public static int getClosestNodeIndex(MapLocation ml) {
        return (8 * (getClosestMod(ml.y + yOffset, yGap) - 1)) + (getClosestMod(ml.x + xOffset, xGap) - 1);
    }

    public static int getClosestMod(float num, float mod) {
        return Math.round(num / mod);
    }

}
