package refactor_att2;

import battlecode.common.*;

public class Comms {

    /** contains the message that this robot is currently responding to. null if not responding to any */
    public static FrontierReportMessage currentlyRespondingTo;

    /** How "worth it" responding to `currentlyRespondingTo` is. If another message
     * is received while we are responding to the current message, but the new msg has higher eval,
     * then we might respond to the new message instead. */
    public static int currentMessageEval = Integer.MIN_VALUE;

    /**
     * Checks this robot's inbox (dont use this for towers). Determines whether or not
     * to provide backup to any messages (if any). If any new messages are receieved while we are already
     * responding to one, compares the evals. Higher eval is the new message we care about.
     *
     * @param isInTheMoodToRespond whether or not this robot doesnt have anything better to do but to help out.
     *                             if this is false then this method immediately returns and does nothing. (even
     *                             if we are somehow still responding to a message)
     * @return true if there is now a msg we are responding to (including if we were already responding and nothing changed), false if no messages are worthwhile + we arent responding to anything
     */
    public static boolean checkMessagesAndUpdateBestOne(RobotController rc, boolean isInTheMoodToRespond) {
        if (!isInTheMoodToRespond) return false;

        FrontierReportMessage bestMessage = null;
        int bestMessageEval = Integer.MIN_VALUE;

        // TODO - maybe also check this rd's messages? since some towers
        // might send us messages before our code runs on the same round???
        // idk man cuz then wed have duplicate message checking idfk.
        Message[] recentMsgs = rc.readMessages(rc.getRoundNum() - 1);
        for (Message msg : recentMsgs) {
            // only care abt valid, non-repeat (as far as we can tell) messages
            FrontierReportMessage wrappedMsg = new FrontierReportMessage(msg, rc.getRoundNum());
            if (wrappedMsg.isUnexpired(rc.getRoundNum())) {
                // broadcast to all nearby robots IF the eval is high enough
                int msgEval = Comms.evaluateWorth(rc, wrappedMsg);
                if (msgEval > bestMessageEval) {
                    bestMessageEval = msgEval;
                    bestMessage = wrappedMsg;
                }
            }
        }

        if (bestMessageEval > currentMessageEval) {
            // SWAP!!!!
            currentlyRespondingTo = bestMessage;
            currentMessageEval = bestMessageEval;
        }

        return currentlyRespondingTo != null;
    }

    /** gives an eval score to how "worth it" responding to a Splasher Frontier Report might be.
     * as of writing this comment, heres the general idea:<br>
     * - the older a message is, the less worth it is<br>
     * - the further away a message tells us to go, the less worth it is
     */
    public static int evaluateWorth(RobotController rc, FrontierReportMessage msg) {
        int eval = 0;
        eval += FrontierReportMessage.ROUNDS_TILL_EXPIRATION - msg.getMessageActualAge(rc.getRoundNum());

        // System.out.println("[sqrting] b4 bytecode " + Clock.getBytecodeNum());
        double distFromUs = Math.sqrt(msg.getTargetLocation().distanceSquaredTo(rc.getLocation()));
        // System.out.println("[sqrting] aft. bytecode " + Clock.getBytecodeNum());

        eval -= (int) distFromUs; // NOTE - proportion against msg age can be finetuned

        // THESE CAN ALSO BE FINETUNED!!!!!!!!!!!!!!!!!!
        eval += msg.getNumEnemyTilesSpotted() * 2;
        eval += msg.getNumEnemyRobotsSpotted();

        return eval;
    }

    /** call this upon finding something to do. This function just sets `currentlyRespondingTo` to null. */
    public static void abandonCurrentMessage() {
        currentlyRespondingTo = null;
        currentMessageEval = Integer.MIN_VALUE;
    }

    /**
     * Construct a report using lastCachedSurroundings detailing information. Should
     * be used right at the moment the bot starts retreating.<br>
     * This function will return `0` (null message) if the frontier report is not worth sending!!!
     * (that means theres like no enemy tiles or no enemy robots)
     * <br>
     * MAKE SURE cachedSurroundings has been updated (if u want); this func does not check/do anything if its outdated
     * <br>
     * Protocol is on google doc
     */
    public static int constructFrontierReport(RobotController rc, MapLocation intendedRetreatTower) {
        int msg = 0;
        msg |= 1 << 31;

        int numEnemyTilesSpotted = 0;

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
                int sqDist = mi.getMapLocation().distanceSquaredTo(intendedRetreatTower);
                if (sqDist > farthestEnemyTileDist) {
                    farthestEnemyTileDist = sqDist;
                    farthestEnemyTile = mi.getMapLocation();
                }
                numEnemyTilesSpotted++;
            }
        }

        // if no enemy tiles then this message isnt even worth sending lmao
        if (farthestEnemyTile == null) {
            return 0;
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

        return msg;
    }

    /**
     * Encode the age of the message as the last 7 bits.
     * This does not check for age, so if somehow the round difference is like 2 billion
     * then the entire message will get overwritten lol.
     */
    public static int updateMessageWithNewAge(int msg, int msgCreationRoundNum, int currRoundNum) {
        return msg | (currRoundNum - msgCreationRoundNum);
    }
}
