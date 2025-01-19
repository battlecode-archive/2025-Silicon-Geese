package gen_17;

import battlecode.common.GameActionException;
import battlecode.common.MapLocation;
import battlecode.common.Message;
import battlecode.common.RobotController;

public class Comms {

    /**
     * Checks this robot's inbox (dont use this for towers). Determines whether or not
     * to provide backup to any messages (if any). If any new messages are receieved while we are already
     * responding to one, compares the evals. Higher eval is the new message we care about.
     * and nothing changed), false if no messages are worthwhile + we arent responding to anything
     */
    public static void checkMessagesAndUpdateMemory(RobotController rc) {

        FrontierSnapshot bestMessage = null;
        int bestMessageEval = Integer.MIN_VALUE;

        Message[] recentMsgs = rc.readMessages(rc.getRoundNum() - 1);
        for (Message msg : recentMsgs) {

            switch (MessageType.decodeMessageType(msg.getBytes())) {

                // frontier msgs
                case FRONTIER_SNAPSHOT:
                    FrontierSnapshot wrappedMsg = new FrontierSnapshot(msg, rc.getRoundNum());
                    if (wrappedMsg.isUnexpired(rc.getRoundNum())) {
                        // broadcast to all nearby robots IF the eval is high enough
                        int msgEval = wrappedMsg.getEvalForResponder(rc);
                        if (msgEval > bestMessageEval) {
                            bestMessageEval = msgEval;
                            bestMessage = wrappedMsg;
                        }
                    }
                    break;

                // paint tower msgs
                case PAINT_TOWER_GOSSIP:
                    // if new tower loc is closer to us than our curr one, switch
                    MapLocation newLocation = PaintTowerGossip.decodePaintTowerLocation(msg.getBytes());
                    if (
                            Memory.fallbackPaintRefillTowerLocation == null ||
                                    (rc.getLocation().distanceSquaredTo(newLocation) < rc.getLocation().distanceSquaredTo(Memory.fallbackPaintRefillTowerLocation))) {
                        Memory.fallbackPaintRefillTowerLocation = newLocation;
                    }
                    break;
            }
        }

        if (bestMessageEval > Memory.currentDutyEval) {
            // SWAP!!!!
            Memory.currentDuty = bestMessage;
            Memory.currentDutyEval = bestMessageEval;
        }
    }

    /**
     * Given the location of an ally tower, send a message to that tower encoding
     * the location of our currently memorized <code>fallbackPaintRefillTower</code>.
     * The tower will decide if its worth keeping (if our suggestion is closer than the tower's
     * currently stored savedNearbyPaintTower)
     */
    public static void suggestPaintTowerLocToTower(RobotController rc, MapLocation targetTower) throws GameActionException {
        if (Memory.fallbackPaintRefillTower == null) return;

        if (rc.canSendMessage(targetTower)) {
            int msg = PaintTowerGossip.generate(Memory.fallbackPaintRefillTowerLocation);
            rc.sendMessage(targetTower, msg);
        }
    }
}