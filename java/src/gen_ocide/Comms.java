package gen_ocide;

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
        for (int i = recentMsgs.length; --i >= 0;) {
            Message msg = recentMsgs[i];

            switch (MessageType.decodeMessageType(msg.getBytes())) {

                // tower frontier location relays
                case FRONTIER_INFO:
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
                    if (Memory.fallbackPaintRefillTowerLocation == null
                    || (rc.getLocation().distanceSquaredTo(newLocation) < rc.getLocation().distanceSquaredTo(Memory.fallbackPaintRefillTowerLocation))) {
                        Memory.fallbackPaintRefillTowerLocation = newLocation;
                    }
                    break;

                case INACTIVE_NODES:
                    // decode the 5 locations
                    for (int offset = -1; offset++ < 4;) {
                        WanderNodes.setNodeAtIndexAsInactive((msg.getBytes() >>> (offset * 6)) & 0b111111);
                    }

                    break;

                case null:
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

    public static void sendInactiveNodesToTower(RobotController rc, MapLocation targetTower) throws GameActionException {
        if (rc.canSendMessage(targetTower)) {
            if (WanderNodes.numActiveLocations < 64) {
                int msg = generateInactiveNodesMsg();
                System.out.println("Sent inactive nodes to tower: " + Integer.toBinaryString(msg));
                rc.sendMessage(targetTower, msg);
            }
        }
    }

    /** please dont run this function if <code>WanderNodes.numActiveNodes</code> is 64... */
    public static int generateInactiveNodesMsg() {
        int msg = MessageType.generateBlankMessage(MessageType.INACTIVE_NODES);

        int currShift = 0; // offset from right to place the 6 bits encoding the nodeIndex at
        int lastValidNode = -1;

        for (int i = -1; ++i < 5;) {
            int curr = WanderNodes.recentlyDiscoveredInactiveNodes[i];
            if (curr != -1) {
                lastValidNode = curr;
            }
            msg |= (lastValidNode << (currShift++ * 6));
        }

        return msg;
    }
}