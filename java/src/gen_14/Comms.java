package gen_14;

import battlecode.common.*;

public class Comms {

    /** how high the eval of a FrontierReportMessage needs to be for the tower
     * to evan attempt to broadcast it (bad messages are counterproductive, prob
     * just lead robots to go somewhere useless */
    static final int GOOD_MESSAGE_EVAL_THRESHOLD = 25;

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

    /**
     * Checks this robot's inbox (dont use this for towers). Determines whether or not
     * to provide backup to any messages (if any). If any new messages are receieved while we are already
     * responding to one, compares the evals. Higher eval is the new message we care about.
     * @return true if there is now a duty we are responding to (including if we were already responding
     * and nothing changed), false if no messages are worthwhile + we arent responding to anything
     */
    public static boolean checkMessagesAndUpdateBestOne(RobotController rc) {
        FrontierSnapshot bestMessage = null;
        int bestMessageEval = Integer.MIN_VALUE;

        // TODO - maybe also check this rd's messages? since some towers
        // might send us messages before our code runs on the same round???
        // idk man cuz then wed have duplicate message checking idfk.
        Message[] recentMsgs = rc.readMessages(rc.getRoundNum() - 1);
        for (Message msg : recentMsgs) {
            // only care abt valid, non-repeat (as far as we can tell) messages
            FrontierSnapshot wrappedMsg = new FrontierSnapshot(msg, rc.getRoundNum());
            if (wrappedMsg.isUnexpired(rc.getRoundNum())) {
                // broadcast to all nearby robots IF the eval is high enough
                int msgEval = wrappedMsg.getEvalForResponder(rc);
                if (msgEval > bestMessageEval) {
                    bestMessageEval = msgEval;
                    bestMessage = wrappedMsg;
                }
            }
        }

        if (bestMessageEval > currentDutyEval) {
            // SWAP!!!!
            currentDuty = bestMessage;
            currentDutyEval = bestMessageEval;
        }

        return currentDuty != null;
    }



    /** call this upon finding something to do.
     * This function just sets `currentlyRespondingTo` to null. */
    public static void abandonCurrentDuty() {
        currentDuty = null;
        currentDutyEval = Integer.MIN_VALUE;
    }

    /**
     * Construct a Snapshot using lastCachedSurroundings detailing information.
     * <br>
     * MAKE SURE cachedSurroundings has been updated (if u want); this func does not check/do anything if its outdated
     * <br>
     * Protocol is on google doc
     * @return true if the curr snapshot was replaced w/ a better one, false if curr one stays
     */
    public static boolean updateFrontierSnapshotIfGood(RobotController rc, RobotInfo intendedRetreatTower) {
        int msg = 0;
        msg |= 1 << 31;

        int numEnemyTilesSpotted = 0;

        MapLocation intendedRetreatSpot = intendedRetreatTower == null? rc.getLocation() : intendedRetreatTower.getLocation();

        // keep track of the farthest tile from our intended retreat spot.
        // this lets us give more useful info to receivers of our msg
        // (if the closest enemy tile gets patched up by the time backup arrives,
        // then the backup guys will prob get lost again. however if we pick a
        // far tile, then the backup guys will either stop to fight if the frontier
        // has pushed closer, or go just a bit farther to find the frontier instead
        // of getting lost again
        MapLocation farthestEnemyTile = null;
        int farthestEnemyTileDist = Integer.MIN_VALUE;

        for (MapInfo mi : Surroundings.rawSensedSurroundings) {
            if (mi.getPaint().isEnemy()) {
                int sqDist = mi.getMapLocation().distanceSquaredTo(intendedRetreatSpot);
                if (sqDist > farthestEnemyTileDist) {
                    farthestEnemyTileDist = sqDist;
                    farthestEnemyTile = mi.getMapLocation();
                }
                numEnemyTilesSpotted++;
            }
        }

        // if no enemy tiles then this snapshot isnt even worth sending lmao
        // checking farthestTile == null just removes a nullPtrException warning (intelliJ stupod)
        if (numEnemyTilesSpotted == 0 || farthestEnemyTile == null) {
            return false;
        }

        // encoding location (12 bits)
        msg |= farthestEnemyTile.x << 25;
        msg |= farthestEnemyTile.y << 19;

        int numEnemyRobotsSpotted = 0;
        for (RobotInfo ri : rc.senseNearbyRobots()) {
            if (ri.getTeam() != rc.getTeam()) {
                numEnemyRobotsSpotted++;
            }
        }

        // max out at 6 bits so they dont corrupt location data
        numEnemyTilesSpotted = Math.min(numEnemyTilesSpotted, 63);
        numEnemyRobotsSpotted = Math.min(numEnemyRobotsSpotted, 63);

        msg |= numEnemyTilesSpotted << 13;
        msg |= numEnemyRobotsSpotted << 7;

        lastRoundOnWhichFrontierSnapshotTaken = rc.getRoundNum();

        FrontierSnapshot newSnapshot = new FrontierSnapshot(msg, rc.getRoundNum());
        int newSnapshotEval = newSnapshot.getEvalForSelf(rc);

        if (newSnapshotEval > currentSnapshotEval) {
            // replace
            currentStoredSnapshot = newSnapshot;
            currentSnapshotEval = newSnapshotEval;
            return true;
        }
        return false;
    }
}
