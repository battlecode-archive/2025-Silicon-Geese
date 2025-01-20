package gen_17;

import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.RobotController;
import battlecode.common.RobotInfo;

/** deals with stuff that bots remember (e.g. frontier location, where paint towers are at, etc. */
public class Memory {

    /** split the map into chunks and continue updating what has been explored and what hasn't so that wander target is better
     * initialized in robot player bruther
     * */
    public static FastSet toExplore;


    /** stores the current "message" (SNAPSHOT) that HASN'T BEEN SENT OUT YET,
     * but we will once we can, or until it gets replaced by one we deem better. */
    public static FrontierSnapshot currentStoredSnapshot;

    /** cached PERSONAL EVAL (.getEvalForSelf) of `currentStoredSnapshot` */
    public static int currentSnapshotEval = Integer.MIN_VALUE;

    /** contains the snapshot that this robot is currently responding to. null if not responding to any */
    public static FrontierSnapshot currentDuty;

    /** If another message is received while we are fulfilling the current duty,
     * but the new duty has higher eval,* then we respond to the new one instead. */
    public static int currentDutyEval = Integer.MIN_VALUE;

    /** Stores the last round on which construct frontier snapshot function returned a
     * good snapshot (doesnt count if it returned 0, which is when there was nothing useful
     * nearby to take a snapshot of). */
    public static int lastRoundOnWhichFrontierSnapshotTaken = 0;

    static MapLocation nearbyRefillTowerLocation;
    static MapLocation fallbackPaintRefillTowerLocation;

    // need not be synced all the time!
    static RobotInfo nearbyRefillTower;
    static RobotInfo fallbackPaintRefillTower;

    /** for towers only (maybe have robots memorize this stuff too eventually)
     * <br>
     * Stores an array of locations that are "active", so either frontiers, or empty/help-needed locations
     */
    public static FastSet activeLocations = new FastSet();

    /** call this upon finding something to do.
     * This function just sets `currentlyRespondingTo` to null. */
    public static void abandonCurrentDuty() {
        currentDuty = null;
        currentDutyEval = Integer.MIN_VALUE;
    }

    /** scans thru <code>activeLocations</code> and removes every entry
     * w/ age > frontierReport.rounds_till_expiration or something */
    public static int forgetOutdatedActiveLocations(int currRound) {
        int totalPurged = 0; // only for telemetry purposes, REMOVE IF LOW ON BYTECODE
        for (int i = activeLocations.set.length(); --i >= 0;) {
            char encodedLocAndAge = activeLocations.set.charAt(i);
            int decodedAge = currRound - (encodedLocAndAge & 0b111_1111_1111);
            if (decodedAge > 50) {
                if (activeLocations._remove(encodedLocAndAge))
                    totalPurged++;
            }
        }
        return totalPurged;
    }

    /**
     * Construct a Snapshot using lastCachedSurroundings detailing information.
     * <br>
     * MAKE SURE cachedSurroundings has been updated (if u want); this func does not check/do anything if its outdated
     * <br>
     * @return true if the curr snapshot was replaced w/ a better one, false if curr one stays
     */
    public static boolean updateFrontierSnapshotIfBetter(RobotController rc, MapLocation intendedRetreatTowerLoc) throws GameActionException {

        int msg = FrontierSnapshot.generate(rc, intendedRetreatTowerLoc);

        if (MessageType.decodeMessageType(msg) == MessageType.NULL_MESSAGE) {
            return false;
        }

        FrontierSnapshot newSnapshot = new FrontierSnapshot(msg, rc.getRoundNum());
        int newSnapshotEval = newSnapshot.getEvalForSelf(rc);

        if (newSnapshotEval > currentSnapshotEval) {
            // replace
            currentStoredSnapshot = newSnapshot;
            currentSnapshotEval = newSnapshotEval;
            lastRoundOnWhichFrontierSnapshotTaken = rc.getRoundNum();
            return true;
        }
        return false;
    }
}