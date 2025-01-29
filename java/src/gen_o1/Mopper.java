package gen_o1;

import battlecode.common.*;

public class Mopper {

    static MapInfo assignedNonTowerTile;
    static MapInfo ememyTileToRuin;
    static int numOfTurnsWandered = 0;

    static int[] swingCheck = new int[4];

    static boolean retreating = false;

    /** Stores locations of the towers that have receieved our curr frontier msg */
    public static FastSet towersContactedAboutFrontier = new FastSet();
    public static int amountOfTimeAtRuin;

    public static void initMopper(RobotController rc){
        //wander Target is being set from outside this class?
        Navigation.wanderTarget = null;
    }

    public static void runMopper(RobotController rc) throws GameActionException {
        Comms.checkMessagesAndUpdateMemory(rc);
        RobotPlayer.scanRefillTower(rc);

        Surroundings.updateRawSensedSurroundingsONLY(rc);
        WanderNodes.updateClosestNode(rc);

        mopAttack(rc);
        tryAttack(rc);

        retreating = RobotPlayer.attemptMopperRefill(rc, rc.getType().paintCapacity/5, (int) (rc.getType().paintCapacity/2.5),  true);

//        if (retreating) {
//            // if in here:
//            boolean gotBetterSnapshot = Memory.updateFrontierSnapshotIfBetter(rc, Memory.nearbyRefillTowerLocation);
//            if (gotBetterSnapshot) {
//                // System.out.println("SPLASHER @ " + rc.getLocation() + " got better snapshot: " + Memory.currentStoredSnapshot);
//                towersContactedAboutFrontier.clear();
//            }
//        } this block of code is buggy and throws errors

        // handleSendingMessages(rc);

        if (rc.isMovementReady()) {

            RobotInfo[] ris;
            int minDistanceToRuin = 999;
            int highestPaintEnemy = -999;
            int minDistanceToEnemyPaint = 999;
            MapInfo[] mapInfos = rc.senseNearbyMapInfos(-1);
            boolean foundRobot = false;

            //Stick with one ruin until its done, priortize ruins over ememy over paint
            //Also make sure that we don't go to the same ruin if we are moving away from one
            if (!isRuin(rc, assignedNonTowerTile)){
                for (MapInfo mapInfo : mapInfos) {
                    int distanceToMapInfo = rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation());
                    //Find the closest ruin (without a tower) and set it as a target
                    if (isRuin(rc, mapInfo) && distanceToMapInfo < minDistanceToRuin && (amountOfTimeAtRuin > 9 || amountOfTimeAtRuin == 0)) {
                        minDistanceToRuin = distanceToMapInfo;
                        assignedNonTowerTile = mapInfo;
                    }
                    //Find a enemy robot on ally paint (NOT A TOWER)
                    else if (!isRuin(rc, assignedNonTowerTile) && rc.canSenseRobotAtLocation(mapInfo.getMapLocation()) && distanceToMapInfo < highestPaintEnemy && mapInfo.getPaint().isAlly()){
                        RobotInfo robot = rc.senseRobotAtLocation(mapInfo.getMapLocation());
                        UnitType type = robot.getType();
                        if (!type.canUpgradeType() && robot.getPaintAmount() > highestPaintEnemy && robot.getTeam() != rc.getTeam()) {
                            highestPaintEnemy = distanceToMapInfo;
                            assignedNonTowerTile = mapInfo;
                            foundRobot = true;
                        }
                    }
                    //Find a enemy paint tile if a ruin or enemy hasn't been found yet
                    else if (!isRuin(rc, assignedNonTowerTile) && mapInfo.getPaint().isEnemy() && distanceToMapInfo < minDistanceToEnemyPaint && !foundRobot){
                        minDistanceToEnemyPaint = distanceToMapInfo;
                        assignedNonTowerTile = mapInfo;
                    }
                }
                //Nothing found or enemy bot is gone
                if (minDistanceToRuin == 999 && highestPaintEnemy == -999 & minDistanceToEnemyPaint == 999){
                    assignedNonTowerTile = null;
                }
            }

            /* 1. Go to the closet ruin, attacking along the way.
               2. Once ememy tile on ruin pattern found, go to that tile and mop it
             */
            if (isRuin(rc, assignedNonTowerTile)) {
                //Dont spend too long if no ememy paint near tower
                if (rc.canSenseRobotAtLocation(assignedNonTowerTile.getMapLocation()) && amountOfTimeAtRuin > 5){
                    assignedNonTowerTile = null;
                    ememyTileToRuin = null;
                    Navigation.wanderTarget = Navigation.informedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
                    tryAttack(rc);
                }
                else {
                    updateEmemyTileToRuin(rc);
                    if (ememyTileToRuin == null){
                        rc.setIndicatorString("NAVIGATING TO (no tile)" + assignedNonTowerTile);
                        amountOfTimeAtRuin++;
                        Navigation.weightedBugNav(rc, assignedNonTowerTile.getMapLocation(), Global.mopperWanderPathfindParams, true);
                    }
                    else if (rc.getLocation().distanceSquaredTo(ememyTileToRuin.getMapLocation())>UnitType.MOPPER.actionRadiusSquared){
                        rc.setIndicatorString("NAVIGATING TO" + ememyTileToRuin);
                        Navigation.weightedBugNav(rc, ememyTileToRuin.getMapLocation(), Global.mopperPathfindParams, true);
                        amountOfTimeAtRuin = 0;
                    }
                    tryAttack(rc);
                }
            }
            //Targeting ememy on ally paint
            else if (assignedNonTowerTile != null && !isRuin(rc, assignedNonTowerTile) && foundRobot){
                rc.setIndicatorString("wander NAVIGATING TO" + assignedNonTowerTile);
                Navigation.weightedBugNav(rc, assignedNonTowerTile.getMapLocation(), Global.mopperWanderPathfindParams, true);
                tryAttack(rc);
            }
            //Targeting ememy tile outside of ruin
            else if (assignedNonTowerTile != null && !isRuin(rc, assignedNonTowerTile) && rc.getLocation().distanceSquaredTo(assignedNonTowerTile.getMapLocation())>UnitType.MOPPER.actionRadiusSquared){
                rc.setIndicatorString("NAVIGATING TO" + assignedNonTowerTile);
                Navigation.weightedBugNav(rc, assignedNonTowerTile.getMapLocation(), Global.mopperPathfindParams, true);
                tryAttack(rc);
            }
            //Couldn't find a ruin or ememy paint
            else {
                //Wandering for too long? Pick a different target
                if (Navigation.wanderTarget == null || numOfTurnsWandered >= Math.max(rc.getMapHeight(), rc.getMapWidth())) {
                    numOfTurnsWandered =0;
                    Navigation.wanderTarget = Navigation.informedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
                    // Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
                }
                rc.setIndicatorString("WANDERING " + Navigation.wanderTarget);

                if (Memory.currentDuty != null){
                    Navigation.weightedBugNav(rc, Memory.currentDuty, Global.mopperPathfindParams, true);
                    numOfTurnsWandered++;
                    if (rc.canSenseLocation(Navigation.wanderTarget)) {
                        if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable())  {
                            Navigation.wanderTarget = null;
                        } else if (rc.getLocation().equals(Navigation.wanderTarget)) {
                            Navigation.wanderTarget = null;
                        }
                    }
                    tryAttack(rc);
                } else {
                    Navigation.weightedBugNav(rc, Navigation.wanderTarget, Global.mopperWanderPathfindParams, true);
                    numOfTurnsWandered++;
                    tryAttack(rc);
                }
                if(amountOfTimeAtRuin != 0){
                    amountOfTimeAtRuin++;
                }

            }

            // at the end cuz i dont want to prioritize action on this
            // crappy mopper refill?
            ris = rc.senseNearbyRobots(-1, rc.getTeam());
            for (RobotInfo ri : ris){
                if (ri.getType().isRobotType()){
                    if (ri.getType() == UnitType.MOPPER){
                        int transferAmount = rc.getPaint() - (rc.getPaint() + ri.getPaintAmount()) / 2;
                        if (rc.getPaint() > ri.getPaintAmount() && rc.canTransferPaint(ri.getLocation(), transferAmount)){
                            rc.transferPaint(ri.getLocation(), transferAmount);
                        }
                    }
                    else {
                        int transferAmount = Math.min(rc.getPaint()-30, ri.getType().paintCapacity-ri.getPaintAmount());
                        if (transferAmount > 20){
                            if (rc.canTransferPaint(ri.getLocation(), transferAmount)){
                                rc.transferPaint(ri.getLocation(), transferAmount);
                            }
                        }
                    }
                }
            }


        }
        tryAttack(rc);
    }
    //hasRuin returns true even with a tower
    private static boolean isRuin(RobotController rc, MapInfo mapInfo) {
        if (mapInfo == null){
            return false;
        }
        return mapInfo.hasRuin() && !rc.canSenseRobotAtLocation(mapInfo.getMapLocation());
    }

    private static MapLocation getMopperWanderLoc(RobotController rc){
        //Divide the map into 4 quadrants
        MapLocation mapLoc = rc.getLocation();
        int cartX = mapLoc.x - Global.mapCenter.x;
        int cartY = mapLoc.y - Global.mapCenter.y;

        cartX = cartX == 0 ? -1 : cartX;
        cartY = cartY == 0 ? -1 : cartY;

        //Stay away from opposite quadrant (most likely ememy towers)
        int ranInt = Global.rng.nextInt(100);
        if (ranInt < 30){
            return new MapLocation(cartX / Math.abs(cartX) == -1 ? 0 : rc.getMapWidth()-1, cartY * -1 / Math.abs(cartY) == -1 ? 0 : rc.getMapHeight()-1);
        }
        else if (ranInt < 60){
            return new MapLocation(cartX * -1 / Math.abs(cartX) == -1 ? 0 : rc.getMapWidth()-1, cartY / Math.abs(cartY) == -1 ? 0 : rc.getMapHeight()-1);
        }
        else if (ranInt < 90){
            return Global.mapCenter;
        }
        else {
            return new MapLocation(cartX / Math.abs(cartX) == -1 ? 0 : rc.getMapWidth()-1, cartY / Math.abs(cartY) == -1 ? 0 : rc.getMapHeight()-1);
        }
    }

    private static void updateEmemyTileToRuin(RobotController rc) throws GameActionException {

        if (ememyTileToRuin == null){
            MapInfo[] mapInfos = rc.senseNearbyMapInfos(-1);
            for (MapInfo mapInfo : mapInfos) {
                if (ememyTileToRuin != null && mapInfo.getPaint().isEnemy() && mapInfo.getMapLocation().isWithinDistanceSquared(assignedNonTowerTile.getMapLocation(), 8) && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation())<rc.getLocation().distanceSquaredTo(ememyTileToRuin.getMapLocation())) {
                    ememyTileToRuin = mapInfo;
                } else if (ememyTileToRuin == null){
                    ememyTileToRuin = mapInfo;
                }
            }
            return;
        }
        if (rc.canSenseLocation(ememyTileToRuin.getMapLocation())) {
            ememyTileToRuin = rc.senseMapInfo(ememyTileToRuin.getMapLocation());
        }
        if (ememyTileToRuin.getPaint() != PaintType.ENEMY_PRIMARY && ememyTileToRuin.getPaint() != PaintType.ENEMY_SECONDARY){
            ememyTileToRuin = null;
        }

    }

    //Attack the tile based on if its within range of the targeted ruin(if it exists) and if there is an ememy bot
    static void tryAttack(RobotController rc) throws GameActionException{
        MapInfo[] tiles = rc.senseNearbyMapInfos(2);
        //min weight to attack is 1
        int maxWeight = 0;
        MapInfo attackTile = null;
        for (MapInfo tile : tiles){
            int weight = 0;

            if (!tile.isPassable()){
                continue;
            }
            if (tile.getPaint().isEnemy()){
                weight += checkIfTileInTowerPattern(tile) ? 3 : 1;
            }
            RobotInfo senseRobot = rc.senseRobotAtLocation(tile.getMapLocation());
            //If robot is an opp
            if (senseRobot != null && senseRobot.getTeam().opponent() == rc.getTeam()){
                weight += 2;
            }

            if (maxWeight < weight){
                maxWeight = weight;
                attackTile = tile;
            }
        }
        if (attackTile != null && rc.canAttack(attackTile.getMapLocation())){
            rc.attack(attackTile.getMapLocation());
        }

    }

    static boolean checkIfTileInTowerPattern(MapInfo tile){
        return (assignedNonTowerTile != null && assignedNonTowerTile.getMapLocation().isWithinDistanceSquared(tile.getMapLocation(), 8));
    }

    private static void mopAttack(RobotController rc) throws GameActionException {
        if (rc.isActionReady()){
            // attack!
            // iterate through directions?
            // radius sqrt(7) so that basically 5x5 without the corners
            RobotInfo[] swingables = rc.senseNearbyRobots(7, rc.getTeam().opponent());
            int swingableLength = swingables.length;
            for (int i = swingableLength; --i >= 0;){
                if (swingables[i].getType().isTowerType()) continue;
                if (swingables[i].getLocation().x > rc.getLocation().x){
                    swingCheck[1]++; // right side
                } else if (swingables[i].getLocation().x < rc.getLocation().x){
                    swingCheck[3]++; // left side
                }

                if (swingables[i].getLocation().y > rc.getLocation().y){
                    swingCheck[0]++; // above
                } else if (swingables[i].getLocation().y < rc.getLocation().y){
                    swingCheck[2]++; // below
                }
            }
            int maxIndex = 3;
            for (int i = 3; --i>=0;){
                if (swingCheck[i] > swingCheck[maxIndex]){
                    maxIndex = i;
                }
            }
//            if (swingCheck[maxIndex] <= 0) maxIndex = 10; // make it out of bounds so that we don't try to attack

            // only worth if there is more one robot
            if (swingCheck[maxIndex]> Global.robotSwingThreshold){
                rc.setIndicatorString("about to swing!");
                if (rc.canMopSwing(Global.directions[maxIndex*2])){
                    rc.mopSwing(Global.directions[maxIndex*2]);
                    rc.setIndicatorString("swung!");
                } else {
                    for (int i = 4; --i>=0;){
                        if (swingCheck[i] > Global.robotSwingThreshold && rc.canMopSwing(Global.directions[i*2])) {
                            rc.mopSwing(Global.directions[i*2]);
                            rc.setIndicatorString("swung!");
                            break;
                        }
                    }
                }
            }

            swingCheck[0] = 0; swingCheck[1] = 0; swingCheck[2] = 0; swingCheck[3] = 0;
        }
    }



    private static void handleSendingMessages(RobotController rc) throws GameActionException {
        // sending message to towers if any are in reach
        if (Memory.currentStoredSnapshot != null
                && Memory.currentStoredSnapshot.isUnexpired(rc.getRoundNum())) {

            if (Memory.currentSnapshotEval >= FrontierSnapshot.GOOD_MESSAGE_EVAL_THRESHOLD) {

                Memory.currentStoredSnapshot.updateAge(rc.getRoundNum());
                for (RobotInfo ri : rc.senseNearbyRobots(-1, rc.getTeam())) {

                    // only attempt send if 1. is legal, 2. twr hasnt already heard us, 3. msg is actually good
                    if (rc.canSendMessage(ri.getLocation())) {

                        // send frontier msg. prioritize this
                        if (!towersContactedAboutFrontier.containsLocation(ri.getLocation())) {
                            rc.sendMessage(ri.getLocation(), Memory.currentStoredSnapshot.rawContent);
                            towersContactedAboutFrontier.addLocation(ri.getLocation());
                        }

                    }
                }
            } else {
                System.out.println("refusing to send bad snapshot: " + Memory.currentStoredSnapshot + "(Eval " + Memory.currentSnapshotEval + " < 25)");
            }
        }
    }
}
