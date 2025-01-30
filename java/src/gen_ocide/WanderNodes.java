package gen_ocide;

import battlecode.common.MapLocation;
import battlecode.common.RobotController;

/** The chunk memory thingy */
public class WanderNodes {

    /**
     * 64 nodes stored evenly spaced around the map. first bit is topleft, last is botright. <br>
     * 1s represent known active(enemy/empty tiles) nodes (random wanders select from these locs),
     * 0s represent unknown/ally (basically randomly path go here)
     * <br><br>
     * Upon initialization, every bit is set to 1 (aka unexplored)
     */
    public static long nodeMemory = 0xffff_ffff_ffff_ffffL;
//    public static long nodeMemory = 0x0000_0000_0000_0000L;
    public static int numActiveLocations = 64;

    public static int lastNodeUpdated;
    public static int lastRoundUpdated = 0;

    public static int[] recentlyDiscoveredInactiveNodes = {-1, -1, -1, -1, -1};
    public static int recentlyDiscoveredArrPtr = 0;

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

    /** updates the closest node to our curr position with a 1 or 0. ONLY IF the node is within
     * <code>sqrt(8)</code> tiles (the 5x5 centered on us)
     */
    public static void updateClosestNode(RobotController rc) {

        int closestNodeIndex = getClosestNodeIndex(rc.getLocation());

        if (closestNodeIndex == lastNodeUpdated && !(rc.getRoundNum() - lastRoundUpdated >= 35)) {
            // dont update again if its just the same node
            // UNLESS its been a while (10 rounds)
            return;
        }

        MapLocation closestNode = getMapLocationFromIndex(closestNodeIndex);

//        System.out.println("time to update closest node! last updated one was " + lastNodeUpdated + ", this one is " + closestNodeIndex);

        // update if close enough
        if (closestNode.distanceSquaredTo(rc.getLocation()) <= 5) {
            // System.out.println("IM CLOSE");

            lastNodeUpdated = closestNodeIndex;
            lastRoundUpdated = rc.getRoundNum();
            Debug.lastUpdatedWanderNode = closestNode;

            if (decideIfLocationIsActive()) { // decide() is the expensive func as of now (1.4k bytecode)
                setNodeAtIndexAsActive(closestNodeIndex);
                //System.out.println("setting active!");
                Debug.wanderNodeUpdatedTo = 1;
                //System.out.println("Set node " + closestNode + "(" + closestNodeIndex + ") to active!");
            } else {
                setNodeAtIndexAsInactive(closestNodeIndex);
                Debug.wanderNodeUpdatedTo = 0;
                //System.out.println("setting inactive!");
                //System.out.println("Set node " + closestNode + "(" + closestNodeIndex + ") to inactive...");
            }
        }
    }

    /** returns true if our curr location is "active" (up to interpretation), false otherwise.
     * <br><b>THIS REQUIRES <code>Surroundings.rawSensedSurroundings</code>!!!!!!!!!!!!!!!</b> */
    public static boolean decideIfLocationIsActive() {
        // TODO!!!!!!!!!!!!!! refine this and stuff

        int[] numEnemyAndEmptyTiles = Surroundings.getNumEnemyAndEmptyTiles();

        // eval func
        return (numEnemyAndEmptyTiles[0] + numEnemyAndEmptyTiles[1] / 2) > 30;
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
        setNodeAtIndexAsActive(closestNodeIdx);
    }

    /** Sets the closest node to <code>activeLocation</code> to be INactive (0) */
    public static void setClosestNodeAsInactive(MapLocation deadLocation) {
        int closestNodeIdx = getClosestNodeIndex(deadLocation);
        setNodeAtIndexAsInactive(closestNodeIdx);
    }

    public static void setNodeAtIndexAsActive(int index) {
        long mask = 1L << (63 - index);

        boolean wasAlreadyActive = (nodeMemory & mask) != 0;

        nodeMemory |= mask;

        if (!wasAlreadyActive) {
            numActiveLocations++;
        }
    }

    public static void setNodeAtIndexAsInactive(int index) {
        long mask = 1L << (63 - index);

        boolean wasAlreadyInactive = (nodeMemory & mask) == 0;

        nodeMemory &= ~mask;

        if (!wasAlreadyInactive) {
            numActiveLocations--;
        }

        // update recents
        recentlyDiscoveredInactiveNodes[recentlyDiscoveredArrPtr] = index;
        recentlyDiscoveredArrPtr = (recentlyDiscoveredArrPtr + 1) % 5;
    }

    public static boolean isNearestNodeActive(MapLocation ml) {
        return (nodeMemory & (1L << (63 - getClosestNodeIndex(ml)))) != 0;
    }

    public static boolean isNearestNodeInactive(MapLocation ml) {
        return (nodeMemory & (1L << (63 - getClosestNodeIndex(ml)))) == 0;
    }

    public static int getClosestNodeIndex(MapLocation ml) {
        return (8 * (Util.getClosestMod(ml.y + yOffset, yGap) - 1))
                + (Util.getClosestMod(ml.x + xOffset, xGap) - 1);
    }

    /** Get a random location that we either have no info about, or know is active.
     * <br>
     * <b>WILL RETURN NULL IF SOMEHOW THERE ARE NO ACTIVE LOCS (shouldnt happen)!!!!!!!!!!!!</b>*/
    public static MapLocation getRandomActiveLocation() {
        int randIdx = Global.rng.nextInt(0, numActiveLocations);

        // bitshift by 0, then 1, then 2, ...
        // if result is odd then theres a set bit there
        // on the randIdx'th odd one, return that loc
        for (int i = -1; ++i <= 63;) {
            if ((nodeMemory >>> i) % 2 == 1) {
                if (--randIdx < 0) {
                    // System.out.println(Long.toBinaryString(nodeMemory) + "->" + (63 - i) + "(" + getMapLocationFromIndex(63 - i) + ") (numset: " + numActiveLocations + ")");
                    return getMapLocationFromIndex(63 - i);
                }
            }
        }

        System.out.println("getRandomActiveloc has none to offer.... returning null...");
        return null;
    }
}
