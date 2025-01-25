package gen_24B;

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

        Message[] recentMsgs = rc.readMessages(rc.getRoundNum() - 1);
        for (Message msg : recentMsgs) {

            switch (MessageType.decodeMessageType(msg.getBytes())) {

                // tower frontier location relays
                case TOWER_FRONTIER_ASSIGNMENT:
                    // decode location
                    Memory.currentDuty = new MapLocation(
                            (msg.getBytes() >>> 6) & 0b111111,
                            msg.getBytes() & 0b111111
                    );
                    // System.out.println("GOT ASSIGNMENT! " + Memory.currentDuty);
                    break;

                // paint tower msgs
                case PAINT_TOWER_GOSSIP:
                    // if new tower loc is closer to us than our curr one, switch
                    MapLocation newLocation = PaintTowerGossip.decodePaintTowerLocation(msg.getBytes());
                    if (Memory.fallbackPaintRefillTowerLocation == null ||
                    Memory.fallbackPaintRefillTowerLocation == Memory.nearbyRefillTowerLocation ||
                    (rc.getLocation().distanceSquaredTo(newLocation) < rc.getLocation().distanceSquaredTo(Memory.fallbackPaintRefillTowerLocation))) {
                        Memory.fallbackPaintRefillTowerLocation = newLocation;
                    }
                    break;
            }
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