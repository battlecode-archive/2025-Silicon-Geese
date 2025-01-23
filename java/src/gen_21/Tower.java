package gen_21;

import battlecode.common.*;

import static gen_21.Global.GenericTowerType.MONEY;
import static gen_21.Global.GenericTowerType.PAINT;

public class Tower {

    /** The amount by which frontier locations are "blurred" (spread out randomly) in comms to robots
     * (top ten misinformation) */
    public static final int COMMS_BLUR_RADIUS = 5;

    static int spawnCounter = 0; // number of times this tower has spawned something

    static Direction nextSpawnDir;
    static MapLocation nextSpawnLoc;
    static boolean rightSide = false;
    static boolean topSide = false;

    static int nextRobotType = 0;

    /** Stores robots that have recently sent us a msg. Clears every 15th round. */
    static FastSet recentMessageSenders = new FastSet();

    /** Stores robots we have sent frontier assignments to. Clears every 10th round */
    static FastSet recentRobotsContacted = new FastSet();

    public static MapLocation savedNearbyPaintTower;

    public static boolean enemiesNearby = false;

    public static void initTower(RobotController rc){

//        if (rc.getRoundNum() > 30){
//            spawnCounter = Global.rng.nextInt(0, 5);
//        }

        if (rc.getLocation().x > rc.getMapWidth()/2){
            rightSide = true;
        }

        if (rc.getLocation().y > rc.getMapHeight()/2){
            topSide = true;
        }


        if (Math.abs(rc.getMapWidth()/2-rc.getLocation().x)>Math.abs(rc.getMapHeight()/2-rc.getLocation().y)){
            if (rightSide){
                nextSpawnDir = Direction.WEST;
            } else {
                nextSpawnDir = Direction.EAST;
            }
        }
        else {
            if (topSide){
                nextSpawnDir = Direction.SOUTH;
            } else {
                nextSpawnDir = Direction.NORTH;
            }
        }

        nextSpawnLoc = rc.getLocation().add(nextSpawnDir).add(nextSpawnDir);

//        spawnCounter = 2;

    }

    public static void runTower(RobotController rc) throws GameActionException{
        // if tower itself is a paint, then `savedNearbyPaintTower` should be itself lol
        if (Util.getGenericTowerType(rc) == Global.GenericTowerType.PAINT) {
            savedNearbyPaintTower = rc.getLocation();
        }

        Memory.purgeOutdatedActiveLocations(rc.getRoundNum());
        handleComms(rc);

        rc.setIndicatorString("savedPaintTwr: " + savedNearbyPaintTower);

        // pick open place
        if (rc.getRoundNum() % 2 == 0){
            nextSpawnDir = nextSpawnDir.rotateRight().rotateRight();
            nextSpawnLoc = rc.getLocation().add(nextSpawnDir).add(nextSpawnDir);
        }


        if (!rc.senseMapInfo(nextSpawnLoc).isPassable() || rc.canSenseRobotAtLocation(nextSpawnLoc)){
            MapInfo[] mis = rc.senseNearbyMapInfos(2);
            for (MapInfo mi : mis){
                if (mi.isPassable() && !rc.canSenseRobotAtLocation(mi.getMapLocation())){
                    nextSpawnLoc = mi.getMapLocation();
                    break;
                }
            }
        }


        if (nextSpawnLoc == null)
            System.out.println("No build robot location");


        RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (enemies.length > 0) {
            enemiesNearby = true;
        } else {
            enemiesNearby = false;
        }



        if (rc.getPaint() > 100) attemptBuild(rc);

//        disintegrateIfUseless(rc);
        upgradeTower(rc);

        // Basic Area of Effect attack each turn
        rc.attack(null);

        RobotInfo toAttack = null;

        // Also do single block attack
        RobotInfo[] ris = rc.senseNearbyRobots(rc.getType().actionRadiusSquared);
        for (RobotInfo ri : ris){
            if (ri.getTeam() != rc.getTeam()){
                if (ri.getType() == UnitType.SPLASHER){
                    toAttack = ri;
                } else if (toAttack == null && ri.getType() == UnitType.SOLDIER){
                    toAttack = ri;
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
            if (!recentMessageSenders.containsInt(msg.getSenderID())) {
                recentMessageSenders.addInt(msg.getSenderID());

                switch (MessageType.decodeMessageType(msg.getBytes())) {
                    case FRONTIER_SNAPSHOT:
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
                        if (Util.getGenericTowerType(rc) == Global.GenericTowerType.PAINT) {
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
                }
            }
        }

        // YELL ABOUT FRONTIER. ALL HANDS ON DECK DFJHASDKFHSDLKFHJ
        for (RobotInfo ri : nearbyAllies) {
            if (rc.canSendMessage(ri.getLocation()) && !recentRobotsContacted.containsInt(ri.getID())) {

                MapLocation assignedLoc = Memory.getRandomActiveLocation();
                if (assignedLoc == null) break; // meaning not a single non-outdated loc. break out of this shi

                // blur the location to prevent everyone from converging on a few singular locations
                assignedLoc = Util.blurLocation(rc, assignedLoc, Tower.COMMS_BLUR_RADIUS);

                int baseMsg = MessageType.generateBlankMessage(MessageType.TOWER_FRONTIER_ASSIGNMENT);
                baseMsg |= (assignedLoc.x << 6 | assignedLoc.y);

                // System.out.println("contacting rbt @ , w/: " + ri.getLocation() + ", " + Integer.toBinaryString(baseMsg));
                rc.sendMessage(ri.getLocation(), baseMsg);
                recentRobotsContacted.addInt(ri.getID());
            }
        }

        // gossip about paint towers
        if (savedNearbyPaintTower != null & rc.canBroadcastMessage()) {
            int paintTowerGossipMsg = PaintTowerGossip.generate(savedNearbyPaintTower);
            rc.broadcastMessage(paintTowerGossipMsg);
            for (RobotInfo ri : nearbyAllies) {
                if (rc.canSendMessage(ri.getLocation())) {
                    // IMPORTANT - DO NOT BLUR THESE LOCATIONS!!!!!!!!!!!!!!!!!!!!!!!!!!
                    rc.sendMessage(ri.getLocation(), paintTowerGossipMsg);
                }
            }
        }
    }

    static void disintegrateIfUseless(RobotController rc) throws GameActionException{
        if (rc.getChips() > 5000 && rc.senseNearbyRobots(-1, rc.getTeam()).length > 0 && Util.getGenericTowerType(rc) == MONEY && rc.getPaint() < 50 && rc.getRoundNum() > 150 && rc.getNumberTowers() >= 8){
            rc.disintegrate();
            return;
        }
    }

    static void attemptBuild(RobotController rc) throws GameActionException {
        // Pick a random robot type to build.
        if (rc.getRoundNum() < 8 && nextSpawnLoc != null) {
            if (rc.getMapHeight()*rc.getMapWidth()<3000){
                nextRobotType = spawnCounter % 3;
            } else {
                nextRobotType = spawnCounter % 2;
            }

            if ((nextRobotType == 1 || nextRobotType == 0) && rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)){
                rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
                // System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            }
            else if ((nextRobotType == 2) && rc.canBuildRobot(UnitType.SPLASHER, nextSpawnLoc)) {
                rc.buildRobot(UnitType.SPLASHER, nextSpawnLoc);
                // System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        }
        else if (nextSpawnLoc != null){
            boolean checkForMoney = (rc.getChips() > 1100);
//            boolean checkForMoney = true;

//            if (rc.getMapWidth()*rc.getMapHeight()>=3000 && rc.getRoundNum() < 125){
//                if (checkForMoney && rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)) {
//                    // assign random initial direction
//                    rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
//                    System.out.println("BUILT A SOLDIER");
//                    spawnCounter += 1;
//                }
//            }

            if (enemiesNearby) {
                if (rc.canBuildRobot(UnitType.MOPPER, nextSpawnLoc)) {
                    rc.buildRobot(UnitType.MOPPER, nextSpawnLoc);
                    spawnCounter += 1;
                }
            }

//            if (Util.getGenericTowerType(rc) == MONEY) {
//                if (rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)) {
//                    rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
//                }
//            }

            int nextRobotType;
            if (rc.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || rc.getType() == UnitType.LEVEL_THREE_PAINT_TOWER){
                nextRobotType = spawnCounter % 3;
            } else {
                nextRobotType = spawnCounter % 2;
            }

            if ((nextRobotType == 0) && checkForMoney && rc.canBuildRobot(UnitType.SOLDIER, nextSpawnLoc)) {
                // assign random initial direction
                rc.buildRobot(UnitType.SOLDIER, nextSpawnLoc);
                // System.out.println("BUILT A SOLDIER");
                spawnCounter += 1;
            } else if ((nextRobotType == 1) && checkForMoney && rc.canBuildRobot(UnitType.SPLASHER, nextSpawnLoc)) {
                rc.buildRobot(UnitType.SPLASHER, nextSpawnLoc);
                // System.out.println("BUILT A MOPPER");
                spawnCounter += 1;
            } else if ((nextRobotType == 2) && checkForMoney && rc.canBuildRobot(UnitType.MOPPER, nextSpawnLoc)) {
                rc.buildRobot(UnitType.MOPPER, nextSpawnLoc);
                // System.out.println("BUILT A SPLASHER");
                spawnCounter += 1;
            }
        }
    }

    static void upgradeTower(RobotController rc) throws GameActionException{

        if (rc.getType() == UnitType.LEVEL_ONE_PAINT_TOWER){ // try to favor upgrading paint first
            if (rc.getChips() > 2500 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
                nextRobotType = 2;
            }
        } else if (rc.getType() == UnitType.LEVEL_ONE_MONEY_TOWER){
            if (rc.getChips() > 3000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_ONE_DEFENSE_TOWER){
            if (rc.getChips() > 3500 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_PAINT_TOWER){
            if (rc.getChips() > 5000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
                nextRobotType = 2;
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_MONEY_TOWER){
            if (rc.getChips() > 6000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        } else if (rc.getType() == UnitType.LEVEL_TWO_DEFENSE_TOWER){
            if (rc.getChips() > 7000 && rc.canUpgradeTower(rc.getLocation())){
                rc.upgradeTower(rc.getLocation());
            }
        }


    }

}
