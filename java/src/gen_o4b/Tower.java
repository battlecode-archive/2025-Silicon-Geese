package gen_o4b;

import battlecode.common.*;

import java.util.Arrays;

import static gen_o4b.GenericTowerType.PAINT;

public class Tower {

    /** The amount by which frontier locations are "blurred" (spread out randomly) in comms to robots
     * (top ten misinformation) */
    public static final int COMMS_BLUR_RADIUS = 5;

    //make sure splashers spawn as close as possible to the threshold
    static int anotherSpawnCounter = 0;

    /** Stores robots that have recently sent us a msg. Clears every 15th round. */
    static FastSet recentMessageSenders = new FastSet();

    /** Stores robots we have sent frontier assignments to. Clears every 10th round */
    static FastSet recentRobotsContacted = new FastSet();

    public static int[] inactiveNodes = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1};
    public static int inactiveNodesPtr = 0;
    public static boolean secondHalfOfArrayIsUseful; // gets set once inactiveNodesPtr goes >5 for the first time

    public static MapLocation savedNearbyPaintTower;


    static int previousHealth = 0;

    public static void initTower(RobotController rc){

//        if (rc.getRoundNum() > 30){
//            spawnCounter = Global.rng.nextInt(0, 5);
//        }
        Spawner.initSpawner(rc);
        previousHealth = rc.getHealth();

//        spawnCounter = 2;

    }

    public static void runTower(RobotController rc) throws GameActionException{
        // if tower itself is a paint, then `savedNearbyPaintTower` should be itself lol
        if (Util.getGenericTowerType(rc) == PAINT) {
            savedNearbyPaintTower = rc.getLocation();
        }

        Memory.purgeOutdatedActiveLocations(rc.getRoundNum());
        handleComms(rc);
        Surroundings.updateRawSensedSurroundingsONLY(rc);

        int[] goodStuffNearby = Surroundings.getNumEnemyAndEmptyTiles();
        if (2 * goodStuffNearby[0] + goodStuffNearby[1] > 18) {
            Spawner.minChipsToBuildRobots = 0;
        } else {
            Spawner.minChipsToBuildRobots = Global.DEFAULT_MIN_CHIPS_FOR_SPAWNING;
        }

        rc.setIndicatorString("PtTwr: " + savedNearbyPaintTower + " / actLocs: " + Arrays.toString(Memory.activeLocations));

        Spawner.runSpawner(rc, previousHealth);
        previousHealth = rc.getHealth();
        upgradeTower(rc);

        // Basic Area of Effect attack each turn
        rc.attack(null);

        RobotInfo toAttack = null;

        // Also do single block attack
        int minHealthSoFar = Integer.MAX_VALUE;
        RobotInfo[] ris = rc.senseNearbyRobots(rc.getType().actionRadiusSquared);
        for (RobotInfo ri : ris){
            if (ri.getTeam() != rc.getTeam()){
                if (ri.getType() == UnitType.SPLASHER){
                    if (ri.getHealth() < minHealthSoFar) {
                        toAttack = ri;
                        minHealthSoFar = ri.getHealth();
                    }
                } else if (toAttack == null && ri.getType() == UnitType.SOLDIER){
                    if (ri.getHealth() < minHealthSoFar) {
                        toAttack = ri;
                        minHealthSoFar = ri.getHealth();
                    }
                }
            }
        }

        if (toAttack != null){
            rc.attack(toAttack.getLocation());
        }
    }

    public static void handleComms(RobotController rc) throws GameActionException {
        if (rc.getRoundNum() % 15 == 0) {
            recentMessageSenders.clear(); // very dumb way but idfc
        }
        if (rc.getRoundNum() % 10 == 0) {
            recentRobotsContacted.clear(); // very dumb way but idfc
        }

        RobotInfo[] nearbyAllies = rc.senseNearbyRobots(-1, rc.getTeam());

        // check for msgs
        // towers arent using much bytecode so idc yet
        // note that message evals are checked before sending,
        // so messages we recieve are guaranteed to be good.

        Message[] recentMsgs = rc.readMessages(-1);
        for (Message msg : recentMsgs) {

            // ignore ones weve already done
            // recentMessageSenders.addInt(msg.getSenderID());

            switch (MessageType.decodeMessageType(msg.getBytes())) {
                case FRONTIER_INFO:
                    FrontierSnapshot wrappedMsg = new FrontierSnapshot(msg, rc.getRoundNum());
                    if (wrappedMsg.getEvalForResponder(rc) > FrontierSnapshot.GOOD_MESSAGE_EVAL_THRESHOLD) {
                        Memory.addLocationAndAgeToTowerMemory(
                                wrappedMsg.getTargetLocation(),
                                wrappedMsg.snapshotCreationRoundNum
                        );
                    }
                    break;

                case PAINT_TOWER_GOSSIP:
                    // idc!!!! i am already a paint tower!!!! dont ignore meeee!!!
                    if (Util.getGenericTowerType(rc) == PAINT) {
                        break;
                    }

                    MapLocation newLocation = PaintTowerGossip.decodePaintTowerLocation(msg.getBytes());

                    // System.out.println("MONEY RECVED PAINT TOWER GOSSIP " + newLocation);

                    // if no saved paint tower, or new one is better:
                    if (
                            savedNearbyPaintTower == null ||
                                    (rc.getLocation().distanceSquaredTo(newLocation) < rc.getLocation().distanceSquaredTo(savedNearbyPaintTower))) {
                        savedNearbyPaintTower = newLocation;
                    }
                    break;

                case INACTIVE_NODES:
                    // decode the locations (5 chunks of 6-bit node indices)
                    boolean fillRestOfArray = inactiveNodes[0] == -1; // should only be true one time
                    if (inactiveNodesPtr > 5) secondHalfOfArrayIsUseful = true;

                    for (int chunkoffset = -1; ++chunkoffset <= 4;) {
                        inactiveNodes[inactiveNodesPtr] = (msg.getBytes() >>> (chunkoffset * 6)) & 0b111111;
                        inactiveNodesPtr = (inactiveNodesPtr + 1) % 10;
                    }

                    // should only happen onc!!!!
                    if (fillRestOfArray) {
                        System.out.println("Filling inactiveNode memory starting @ " + inactiveNodesPtr + " w/ " + inactiveNodes[inactiveNodesPtr - 1 == -1? 9 : inactiveNodesPtr - 1]);
                        for (int i = inactiveNodesPtr - 1; ++i < 10;) {
                            inactiveNodes[i] = inactiveNodes[inactiveNodesPtr - 1];
                        }
                    }

                    break;

                case null:
                    break;
            }
        }

        // BROADCAST paint towers
        if (savedNearbyPaintTower != null) {
            int paintTowerGossipMsg = PaintTowerGossip.generate(savedNearbyPaintTower);
            if (rc.canBroadcastMessage()) {
                rc.broadcastMessage(paintTowerGossipMsg);
            }
        }

        int inactiveNodesMsg = MessageType.generateBlankMessage(MessageType.INACTIVE_NODES);
        if (rc.getRoundNum() % 2 == 1 && secondHalfOfArrayIsUseful) {
            // if odd, send second half of arr
            // kinda like a sushi bar lmao
            for (int i = 4; i++ < 9;) { // 5 thru 9
                inactiveNodesMsg |= inactiveNodes[i] << ((i - 5) * 6);
            }
        } else {
            for (int i = -1; i++ < 4;) { // 0 thru 4
                inactiveNodesMsg |= inactiveNodes[i] << (i * 6);
            }
        }

        // YELL ABOUT FRONTIER. ALL HANDS ON DECK DFJHASDKFHSDLKFHJ
        for (RobotInfo ri : nearbyAllies) {
            if (!recentRobotsContacted.containsInt(ri.getID())) {
                if (rc.canSendMessage(ri.getLocation())) {
                    MapLocation assignedLoc = Memory.getRandomActiveLocation();
                    if (assignedLoc == null) break; // meaning not a single non-outdated loc. break out of this shi

                    // blur the location to prevent everyone from converging on a few singular locations
                    assignedLoc = Util.blurLocation(rc, assignedLoc, Tower.COMMS_BLUR_RADIUS);

                    int baseMsg = MessageType.generateBlankMessage(MessageType.FRONTIER_INFO);
                    baseMsg |= (assignedLoc.x << 6 | assignedLoc.y);

                    // System.out.println("contacting rbt @ , w/: " + ri.getLocation() + ", " + Integer.toBinaryString(baseMsg));
                    rc.sendMessage(ri.getLocation(), baseMsg);
                    recentRobotsContacted.addInt(ri.getID());
                }

                // have to run the check again lol to avoid limit
                // give inactive locations and stuff
                // the second condition here: if ptr=0 and second half is not zero,
                // that means we dont have anything stored... so dont even send
                if (rc.canSendMessage(ri.getLocation()) && !(inactiveNodesPtr == 0 && !secondHalfOfArrayIsUseful)) {
                    rc.sendMessage(ri.getLocation(), inactiveNodesMsg);
                } // else break; // cant send any more?

                // gossip about paint towers
                if (rc.canSendMessage(ri.getLocation())) {
                    if (savedNearbyPaintTower != null) {
                        int paintTowerGossipMsg = PaintTowerGossip.generate(savedNearbyPaintTower);
                        // IMPORTANT - DO NOT BLUR THESE LOCATIONS!!!!!!!!!!!!!!!!!!!!!!!!!!
                        rc.sendMessage(ri.getLocation(), paintTowerGossipMsg);
                    }
                } // else break; // cant send any more?
            }
        }


    }


    /**
     * Returns the unit type we should currently try to build. doesnt actually build the robot.
     */
    static void upgradeTower(RobotController rc) throws GameActionException{


        // if there are a lot of people trying to refill try to upgrade quickly?
        RobotInfo[] allies = rc.senseNearbyRobots(9, rc.getTeam());
        if (allies.length > 4 && Util.getGenericTowerType(rc) == PAINT && rc.canUpgradeTower(rc.getLocation())) {
            rc.upgradeTower(rc.getLocation());
        }


        if (rc.getType() == UnitType.LEVEL_ONE_PAINT_TOWER){ // try to favor upgrading paint first
            if (rc.getChips() > 3500 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_ONE_MONEY_TOWER){
            if (rc.getChips() > 4000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_ONE_DEFENSE_TOWER){
            if (rc.getChips() > 2500 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_PAINT_TOWER){
            if (rc.getChips() > 7000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_MONEY_TOWER){
            if (rc.getChips() > 8000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_DEFENSE_TOWER){
            if (rc.getChips() > 7000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        }


    }

}
