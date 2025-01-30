package gen_o1;

import battlecode.common.*;

public class Mopper {

    static MapInfo assignedRuin;
    static MapInfo enemyTileNearRuin;
    static MapInfo generalEnemyTile;
    static RobotInfo enemyRobotToHarass;
    static int numOfTurnsWandered = 0;

    static int[] swingCheck = new int[4];

    static boolean retreating = false;

    /** Stores locations of the towers that have receieved our curr frontier msg */
    static FastSet towersContactedAboutFrontier = new FastSet();
    static int amountOfTimeAtRuin;

    static MapLocation safeTile;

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
//        tryAttack(rc);

        retreating = RobotPlayer.attemptMopperRefill(rc, rc.getType().paintCapacity/4, (int) 50,  true);

        MapInfo[] mapInfos = rc.senseNearbyMapInfos();
        RobotInfo[] robotInfos;

        MapLocation currentLocation = rc.getLocation();


        // should i be doing this?
        enemyRobotToHarass = null;
        enemyTileNearRuin = null;

        // assign a ruin, enemy tile, and enemy robot
        for (MapInfo mi : mapInfos){
            if (!mi.hasRuin() && rc.canSenseRobotAtLocation(mi.getMapLocation())){
                RobotInfo ri = rc.senseRobotAtLocation(mi.getMapLocation());
                if (enemyRobotToHarass != null && ri.getType().isRobotType() && ri.getTeam() != rc.getTeam() && ri.getPaintAmount() > 0 && rc.canSenseRobotAtLocation(mi.getMapLocation()) && currentLocation.distanceSquaredTo(mi.getMapLocation()) < currentLocation.distanceSquaredTo(enemyRobotToHarass.getLocation())){
                    enemyRobotToHarass = ri;
                } else if (enemyRobotToHarass == null && ri.getTeam() != rc.getTeam() && ri.getType().isRobotType() && ri.getPaintAmount() > 0){
                    enemyRobotToHarass = ri;
                }
            }


            if (mi.hasRuin() && assignedRuin == null){
                assignedRuin = mi;
            } else if (assignedRuin != null && currentLocation.distanceSquaredTo(assignedRuin.getMapLocation())>GameConstants.VISION_RADIUS_SQUARED){
                assignedRuin = null;
            }

            if (assignedRuin != null && enemyTileNearRuin != null && mi.getPaint().isEnemy() && currentLocation.distanceSquaredTo(mi.getMapLocation())<currentLocation.distanceSquaredTo(enemyTileNearRuin.getMapLocation())){
                enemyTileNearRuin = mi;
            } else if (assignedRuin != null && enemyTileNearRuin == null && mi.getPaint().isEnemy()){
                enemyTileNearRuin = mi;
            }


            if (generalEnemyTile != null && mi.getPaint().isEnemy() && currentLocation.distanceSquaredTo(mi.getMapLocation())<currentLocation.distanceSquaredTo(generalEnemyTile.getMapLocation())){
                generalEnemyTile = mi;
            } else if (generalEnemyTile == null){
                generalEnemyTile = mi;
            }

        }

        if (enemyRobotToHarass != null){
//            rc.setIndicatorString();
            if (currentLocation.distanceSquaredTo(enemyRobotToHarass.getLocation())>UnitType.MOPPER.actionRadiusSquared){
                rc.setIndicatorString("to enemy robot " + enemyRobotToHarass.getLocation());
                Navigation.weightedBugNav(rc, enemyRobotToHarass.getLocation(), Global.mopperPathfindParams, true);
            }
            if (rc.canAttack(enemyRobotToHarass.getLocation())){
                rc.setIndicatorString("attacked enemy robot " + enemyRobotToHarass.getLocation());
                rc.attack(enemyRobotToHarass.getLocation());
            }
        }

        else if (enemyTileNearRuin != null && assignedRuin != null){
            if (currentLocation.distanceSquaredTo(enemyTileNearRuin.getMapLocation())>UnitType.MOPPER.actionRadiusSquared){
                rc.setIndicatorString("to enemy tile " + enemyTileNearRuin.getMapLocation());
                Navigation.weightedBugNav(rc, enemyTileNearRuin.getMapLocation(), Global.mopperWanderPathfindParams, true);
            }
            if (rc.canAttack(enemyTileNearRuin.getMapLocation())){
                rc.setIndicatorString("attacked enemy tile " + enemyTileNearRuin.getMapLocation());
                rc.attack(enemyTileNearRuin.getMapLocation());
                enemyTileNearRuin = null;
            }
        }


        if (rc.isMovementReady() && enemyRobotToHarass == null && enemyTileNearRuin == null){
            rc.setIndicatorString("trying to wander ig");
            if (Navigation.wanderTarget == null){
                Navigation.wanderTarget = Navigation.informedWander(rc, Global.mapCenter, Global.mapWidth/3, Global.mapHeight/3);
            }

            if (rc.getLocation().distanceSquaredTo(Navigation.wanderTarget)>UnitType.MOPPER.actionRadiusSquared){
                rc.setIndicatorString("wandering " + Navigation.wanderTarget);
                Navigation.weightedBugNav(rc, Navigation.wanderTarget, Global.mopperWanderPathfindParams, true);
            } else {
                Navigation.wanderTarget = Navigation.informedWander(rc, Global.mapCenter, 0, 0);
            }

        }




        // at the end cuz i dont want to prioritize action on this
        // crappy mopper refill?
        robotInfos = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo ri : robotInfos){
            if (ri.getType().isRobotType()){
//                if (ri.getType() == UnitType.MOPPER){
//                    int transferAmount = rc.getPaint() - (rc.getPaint() + ri.getPaintAmount()) / 2;
//                    if (rc.getPaint() > ri.getPaintAmount() && rc.canTransferPaint(ri.getLocation(), transferAmount)){
//                        rc.transferPaint(ri.getLocation(), transferAmount);
//                    }
//                }
                if (ri.getType() != UnitType.MOPPER) {
                    int transferAmount = Math.min(rc.getPaint()-30, ri.getType().paintCapacity-ri.getPaintAmount());
                    if (transferAmount > 20){
                        if (rc.canTransferPaint(ri.getLocation(), transferAmount)){
                            rc.transferPaint(ri.getLocation(), transferAmount);
                        }
                    }
                }
            }
        }

        mopAttack(rc);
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

//    private static void updateEnemyTileToRuin(RobotController rc) throws GameActionException {
//        boolean foundEnemyTile = false;
//        if (enemyTileToRuin == null){
//            MapInfo[] mapInfos = rc.senseNearbyMapInfos(-1);
//            for (MapInfo mapInfo : mapInfos) {
//                if (enemyTileToRuin != null && mapInfo.getPaint().isEnemy() && mapInfo.getMapLocation().isWithinDistanceSquared(assignedNonTowerTile.getMapLocation(), 8) && rc.getLocation().distanceSquaredTo(mapInfo.getMapLocation())<rc.getLocation().distanceSquaredTo(enemyTileToRuin.getMapLocation())) {
//                    foundEnemyTile = true;
//                    enemyTileToRuin = mapInfo;
//                } else if (enemyTileToRuin == null){
//                    enemyTileToRuin = mapInfo;
//                }
//            }
//            if (!foundEnemyTile){
//                enemyTileToRuin = null;
//            }
//            return;
//        }
//
//
//
//        if (rc.canSenseLocation(enemyTileToRuin.getMapLocation())) {
//            enemyTileToRuin = rc.senseMapInfo(enemyTileToRuin.getMapLocation());
//        }
//        if (enemyTileToRuin.getPaint() != PaintType.ENEMY_PRIMARY && enemyTileToRuin.getPaint() != PaintType.ENEMY_SECONDARY){
//            enemyTileToRuin = null;
//        }
//
//    }

    //Attack the tile based on if its within range of the targeted ruin(if it exists) and if there is an ememy bot
    static void tryAttack(RobotController rc) throws GameActionException{
        if (!rc.isActionReady()) return;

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
        return (assignedRuin != null && assignedRuin.getMapLocation().isWithinDistanceSquared(tile.getMapLocation(), 8));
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
