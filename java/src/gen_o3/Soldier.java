package gen_o3;

import battlecode.common.*;

import static gen_o3.GenericTowerType.*;


public class Soldier {

    // important surrounding information
    static MapInfo assignedRuin;
    static MapInfo lastAssignedRuin;
    static GenericTowerType assignedTowerType;
    static MapLocation currentTowerMarkLocation;

    static MapInfo assignedSRPCenter;
    static MapInfo nearestSafeTile;

    static MapInfo lastTargetNonTowerTile;
    static MapInfo targetNonTowerTile;
    static MapInfo flaggedRuin;

    // temporary variables - idc if they global
    static MapInfo farthestRuinTile;
    static MapInfo tooFarRuinTile; // too far to attack
    static int countSRPReadyAroundPlayer = 0;

    static MapLocation potentialSRPCenter;
    static int potentialSRPTileCounter;

    // other goofy crap
    static boolean bullyMode = false;
    static boolean foundInitialEnemyTower;
    static int whenFlagged;


    static GenericTowerType towerTypeRn;
    static GenericTowerType nextTowerType;



    /** Stores locations of the towers that have receieved our curr frontier msg */
    public static FastSet towersContactedAboutFrontier = new FastSet();

    /* stores locs of towers that have been gossiped to */
    public static FastSet towersContactedAboutPaintTowers = new FastSet();



    static MapLocation[] possibleEnemySpawnLocations = new MapLocation[3];


    public static void initSoldier(RobotController rc) throws GameActionException {

        if (Global.rng.nextInt(Global.mapSize/300)==0){
            nextTowerType = PAINT;
        }

        //Start going to corners to attack/check blind spots early game solders didn't check
        boolean goToCorners = rc.getRoundNum() > (Global.mapSize < 1000 ? 100 : 160);


        if (goToCorners){
            //Divide the map into 4 quadrants
            MapLocation mapLoc = rc.getLocation();
            int cartX = mapLoc.x - Global.mapCenter.x;
            int cartY = mapLoc.y - Global.mapCenter.y;

            cartX = cartX == 0 ? -1 : cartX;
            cartY = cartY == 0 ? -1 : cartY;

            //60% to go to opposite quadrant (most likely ememy towers)
            int ranInt = Global.rng.nextInt(100);
            if (ranInt < 50){
                //Negative quadrant? Go to coord 0. Positive? Go to the other side
                Navigation.wanderTarget = new MapLocation(cartX * -1 / Math.abs(cartX) == -1 ? 0 : Global.mapWidth-1, cartY * -1 / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
                //Use paint for attacking the tower
            }
            else if (ranInt < 70){
                Navigation.wanderTarget = new MapLocation(cartX / Math.abs(cartX) == -1 ? 0 : Global.mapWidth-1, cartY * -1 / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
            }
            else if (ranInt < 90){
                Navigation.wanderTarget = new MapLocation(cartX * -1 / Math.abs(cartX) == -1 ? 0 : Global.mapWidth-1, cartY / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
            }
            else {
                Navigation.wanderTarget = new MapLocation(cartX / Math.abs(cartX) == -1 ? 0 : Global.mapHeight-1, cartY / Math.abs(cartY) == -1 ? 0 : Global.mapHeight-1);
            }


        }
        else {
            //North, NorthEast, East...
            MapLocation[] possibleSpawnLoc = new MapLocation[]{ Global.mapCenter.translate(0, rc.getMapHeight() / 4),
                    new MapLocation(rc.getMapWidth()-1, rc.getMapHeight()-1),
                    Global.mapCenter.translate(rc.getMapWidth() / 4, 0),
                    new MapLocation(rc.getMapWidth()-1, 0),
                    Global.mapCenter.translate(0, rc.getMapHeight() / 4 * -1),
                    new MapLocation(0, 0),
                    Global.mapCenter.translate(rc.getMapHeight() / 4 * -1, 0),
                    new MapLocation(0, rc.getMapHeight()-1)
                    };
            int offset = (searchDirArray(rc.getLocation().directionTo(Global.mapCenter)) + rc.getRoundNum() -1) % 8;
            //Don't set as target if the target location is too close to our current location
            while (possibleSpawnLoc[offset % 8].isWithinDistanceSquared(rc.getLocation(), (int) Math.pow(Math.min(rc.getMapHeight() * .25, rc.getMapWidth() * .25), 2.0))) {
                offset++;
            }
            Navigation.wanderTarget = possibleSpawnLoc[offset % 8];
        }

        possibleEnemySpawnLocations[0] = new MapLocation(Global.mapWidth - Navigation.spawnLocation.x, Global.mapHeight - Navigation.spawnLocation.y);
        possibleEnemySpawnLocations[1] = new MapLocation(Navigation.spawnLocation.x, Global.mapHeight - Navigation.spawnLocation.y);
        possibleEnemySpawnLocations[2] = new MapLocation(Global.mapWidth - Navigation.spawnLocation.x, Navigation.spawnLocation.y);

//        Navigation.wanderTarget = possibleEnemySpawnLocations[0];

        RobotInfo[] ris = rc.senseNearbyRobots(9, rc.getTeam());
        for (RobotInfo ri : ris){
            if (ri.getType().isTowerType()){
                Direction toRobot = ri.getLocation().directionTo(rc.getLocation());
                Navigation.wanderTarget = rc.getLocation().translate(toRobot.dx*25, toRobot.dy*25);
            }
        }
        Navigation.wanderTarget = new MapLocation(Math.clamp(Navigation.wanderTarget.x, 0, Global.mapWidth-1), Math.clamp(Navigation.wanderTarget.y, 0, Global.mapHeight-1));


    }

    private static int searchDirArray(Direction direction) {
        for (int i = 7; --i >= 0;){
            if (Global.directions[i].equals(direction)){
                return i;
            }
        }
        //Uh oh!
        return 0;
    }

    public static void runSoldier(RobotController rc) throws GameActionException {
        RobotPlayer.scanRefillTower(rc);
        Comms.checkMessagesAndUpdateMemory(rc);
        Surroundings.updateRawSensedSurroundingsONLY(rc);

        if (rc.getRoundNum() % 200 == 0) {
            int prev = Clock.getBytecodeNum();
            WanderNodes.updateClosestNode(rc);
            System.out.println("updateClosestNode uses " + (Clock.getBytecodeNum() - prev));
        } else {
            WanderNodes.updateClosestNode(rc);
        }


        // advanced refill that checks if it can complete a tower before moving
        // doesn't work well if the tower type changes mid build
        if (soldierRefill(rc)) {
            return;
        }


        RobotInfo[] robotInfos = rc.senseNearbyRobots();

        if (towerTypeRn == nextTowerType) {
            nextTowerType = Util.getTypeTowerToBuild(rc, assignedRuin);
        }

        if (nextTowerType == DEFENSE) {
            towerTypeRn = nextTowerType;
        }


//        kamikaze
//        if (Global.behavior == RobotBehavior.KAMIKAZE) {
//            kamikaze(rc, Surroundings.rawSensedSurroundings, robotInfos);
//            return;
//        }

        if (rc.getPaint() > 5) {
            if (rc.getPaint() > 50 && rc.getHealth() > 35) {
                //scan for opponent paint/chip towers to attack
                RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
                for (RobotInfo ri : ris) {
                    UnitType type = ri.getType();
                    if (type.isTowerType() && type != UnitType.LEVEL_ONE_DEFENSE_TOWER && type != UnitType.LEVEL_TWO_DEFENSE_TOWER && type != UnitType.LEVEL_THREE_DEFENSE_TOWER) {
                        attackTowerIfPossible(rc, ri.getLocation());
                    }
                }
            }


            // what a great way to fix this problem... courtesy of yours truly
            MapLocation rcLocation = rc.getLocation();
            MapLocation closestCenter = rc.getLocation().translate(-(rcLocation.x % 4 == 0 ? 4 : rcLocation.x % 4) + Global.srpXOffset, -(rcLocation.y % 4 == 0 ? 4 : rcLocation.y % 4) + Global.srpYOffset);
            if (rc.canCompleteResourcePattern(closestCenter)) {
                rc.completeResourcePattern(closestCenter);
            }


            checkForWorkableRuin(rc, Surroundings.rawSensedSurroundings);

            countSRPReadyAroundPlayer = 0;
            understandSurroundings(rc, Surroundings.rawSensedSurroundings, towerTypeRn);

            towerBuilding(rc, robotInfos);
        } else {
            //  get tf out of the way
            Navigation.wanderTarget = Navigation.spawnLocation;

            lastAssignedRuin = assignedRuin;
            assignedRuin = null;
            targetNonTowerTile = null;
            assignedTowerType = null;
        }


//        System.out.println(targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20);
        // check to see if within safe tile and has a target
        if (assignedRuin == null && targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20) {
            // attack if possible
            if (RobotPlayer.canAttackSafely(rc, targetNonTowerTile.getMapLocation())) {
//                rc.setIndicatorString("ack non tower "  + targetNonTowerTile.getMapLocation() + " asigned? " + (assignedRuin != null));
                if (assignedSRPCenter != null) {
//                    rc.setIndicatorString("attacked for srp!");
                    rc.attack(targetNonTowerTile.getMapLocation(), Util.getSRPPaintColor(targetNonTowerTile.getMapLocation(), assignedSRPCenter.getMapLocation()));

                    // try to complete possible pattern
//                  MapLocation[] centers = Util.getSRPCenters(targetNonTowerTile.getMapLocation());
//                  MapLocation closest = centers[0];
                    boolean didComplete = false;
                    if (rc.canCompleteResourcePattern(assignedSRPCenter.getMapLocation())) {
                        rc.completeResourcePattern(assignedSRPCenter.getMapLocation());
                        didComplete = true;
                    }

                    // if it didn't complete pattern, go to the center of it
                    if (!didComplete) {
                        rc.setIndicatorString("Center Target " + assignedSRPCenter.getMapLocation());
                        Navigation.weightedBugNav(rc, assignedSRPCenter.getMapLocation(), Global.normalPathfindParams, false);
                    }

                }

                // means its probably done with a tower waiting for it to build
                // so its just gonna go for some empty squares nearby
                else {
                    rc.attack(targetNonTowerTile.getMapLocation(), Util.shouldTileBeSecondaryColor(targetNonTowerTile.getMapLocation()));
                }

                targetNonTowerTile = null;
            }

//            // other wise go to it  but check if attacked already
            else if (rc.isActionReady() && assignedSRPCenter != null) {
                rc.setIndicatorString("Non Tower Target " + targetNonTowerTile.getMapLocation());
                Navigation.weightedBugNav(rc, targetNonTowerTile.getMapLocation(), Global.normalPathfindParams, true);
            }
        }



        // assign wander target
        if (Navigation.wanderTarget == null) {
            int spreadOutOrCenter = Global.rng.nextInt(2);
//            int spreadOutOrCenter = 0;
            if (rc.getPaint() <= 5) spreadOutOrCenter = 1;
            if (assignedRuin != null && rc.getPaint() > 5) {
                Navigation.wanderTarget = assignedRuin.getMapLocation();
//                Navigation.husseinWander(rc, assignedRuin.getMapLocation(), 5, 5);
            } else {


                //Navigation.wanderTarget = WanderNodes.getRandomActiveLocation();

                //OR
                //

                Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth() / 2, rc.getMapHeight() / 2), rc.getMapWidth(), rc.getMapHeight(), true);


                // shouldnt happen but could ig
                if (Navigation.wanderTarget == null) {
                    if (spreadOutOrCenter == 0) {
                        Navigation.wanderTarget = Navigation.informedWander(rc, new MapLocation(rc.getMapWidth() / 2, rc.getMapHeight() / 2), rc.getMapWidth() / 3, rc.getMapHeight() / 3);
                    } else {
                        Navigation.wanderTarget = Navigation.informedWander(rc, new MapLocation(rc.getMapWidth() / 2, rc.getMapHeight() / 2), rc.getMapWidth(), rc.getMapHeight());
                    }
                    if (spreadOutOrCenter == 0) {
                        Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth() / 2, rc.getMapHeight() / 2), rc.getMapWidth(), rc.getMapHeight(), true);
                    } else {
                        Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth() / 2, rc.getMapHeight() / 2), rc.getMapWidth(), rc.getMapHeight(), false);
                    }
                }
            }
        }

        // Wandering - dont do it if there is an assigned tile
        if (rc.isMovementReady() && assignedRuin == null) {
            rc.setIndicatorString("Wander Target " + Navigation.wanderTarget + " ");
            if (false && rc.getNumberTowers() >= Util.estimateRuinsPerMap()/2-2){
                Navigation.wanderTarget = possibleEnemySpawnLocations[0];
                Navigation.weightedBugNav(rc, Navigation.wanderTarget, Global.attackPathfindParams, false);
            }
            else {
                Navigation.weightedBugNav(rc, Navigation.wanderTarget, Global.normalPathfindParams, true);
            }
        }
        // try to reach assigned tile if not already
        else if (rc.isMovementReady() && assignedRuin != null && rc.getLocation().distanceSquaredTo(assignedRuin.getMapLocation()) > 6) {
            rc.setIndicatorString("Assigned Ruin Target " + assignedRuin.getMapLocation());
            Navigation.weightedBugNav(rc, assignedRuin.getMapLocation(), Global.normalPathfindParams, false);
        }


        // check if wanderTarget is still valid
        if (Navigation.wanderTarget != null && rc.canSenseLocation(Navigation.wanderTarget)) {
            if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable()) {
                System.out.println("nulling wander targ 285");
                Navigation.wanderTarget = null;
            } else if (rc.getLocation().equals(Navigation.wanderTarget)) {
                System.out.println("nulling wander targ 287");
                Navigation.wanderTarget = null;
            }
        }


        // Paint ruins as we walk if there is ememy paint nearby (might not be better somehow????)
        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (currentTile.getPaint() == PaintType.EMPTY && RobotPlayer.canAttackSafely(rc, rc.getLocation()) && flaggedRuin != null
                && currentTile.getMapLocation().isWithinDistanceSquared(flaggedRuin.getMapLocation(), 4)) {
            rc.attack(rc.getLocation());
        }


//        rc.setIndicatorString(assignedTowerType + " " + nextTowerType + " " + towerTypeRn + "  " + Memory.nearbyRefillTower + " " + Memory.fallbackPaintRefillTower + " " + Navigation.wanderTarget);


    }
        // end of run soldier function - just a marker cuz i get lost

    //spaghetti slop
    static void kamikaze (RobotController rc, MapInfo[] mapInfos, RobotInfo[] robotInfos) throws GameActionException {
        RobotInfo towerTarget = null;
        //scan for opponent paint/chip towers to attack
        RobotInfo[] ris = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        for (RobotInfo ri : ris) {
            UnitType type = ri.getType();
            if (type.isTowerType() && type != UnitType.LEVEL_ONE_DEFENSE_TOWER && type != UnitType.LEVEL_TWO_DEFENSE_TOWER && type != UnitType.LEVEL_THREE_DEFENSE_TOWER) {
                towerTarget = ri;
            }

        }

        //attackTowerIfPossible(rc, ri.getLocation());
        //WANDER
        if (Navigation.wanderTarget == null && towerTarget == null) {
            Navigation.husseinWander(rc, new MapLocation(rc.getMapWidth() / 2, rc.getMapHeight() / 2), rc.getMapWidth(), rc.getMapHeight(), true);
        }
        //IF IT FINDS TOWER THEN RUSH IT
        if (towerTarget != null) {
            Navigation.wanderTarget = towerTarget.getLocation();
            attackTowerIfPossible(rc, Navigation.wanderTarget);
        }

        if (rc.isMovementReady()) {
            Navigation.weightedBugNav_wrapper(rc, Navigation.wanderTarget, Global.normalPathfindParams, false, "");
        }
    }

    static void attackTowerIfPossible (RobotController rc, MapLocation towerLoc) throws GameActionException {
        if (!rc.isMovementReady() || !rc.isActionReady()) {
            return;
        }
        int distanceSq = rc.getLocation().distanceSquaredTo(towerLoc);

        //Not close enough to the tower
        if (distanceSq > 18) {
            Navigation.weightedBugNav(rc, towerLoc, Global.attackPathfindParams, false); // Whatever this is, hopefully it gets closers to the tower
            return;
        }

        //TODO Be wary of 2 bots trying to move to the same space... make sure there is enough space between the attacking bots

    /*Execute the following sequence:
      1. Move within 3 blocks of the tower
      2. Attack
      3. End turn
      4. Attack
      5. Move further than 3 blocks of the tower
     */
        Direction dirTowardsTower = rc.getLocation().directionTo(towerLoc);
        if (rc.getLocation().distanceSquaredTo(towerLoc) > 9) {
            Navigation.weightedBugNav(rc, towerLoc, Global.attackPathfindParams, false);
            if (rc.canAttack(towerLoc)) rc.attack(towerLoc);
        } else {
            if (rc.canAttack(towerLoc)) rc.attack(towerLoc);
            if (rc.canMove(dirTowardsTower.opposite())) {
                rc.move(dirTowardsTower.opposite());
            }
        }

    }


    static boolean shouldWorkForTowerAtTarget (RobotController rc, MapInfo tile, MapInfo[]nearbyTiles) throws GameActionException {
        if (!tile.hasRuin()) return false;
        if (rc.canSenseRobotAtLocation(tile.getMapLocation())) return false;

        if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation()) && (rc.getRoundNum() - whenFlagged) < 10) {
            return false;
        } else if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation())) {
            flaggedRuin = null;
            whenFlagged = 0;
        }


        // TODO: gotta try to optimize this
        for (MapInfo mi : nearbyTiles) {
            if (mi.getMapLocation().distanceSquaredTo(tile.getMapLocation()) > 8) continue;
            if (mi.getPaint().isEnemy()) {
                // if there are enemy tiles don't work here. save it so that you don't try to work here for a bit
                flaggedRuin = tile;
                whenFlagged = rc.getRoundNum();
                return false;
            }
        }
        return true;
    }

    static void attemptTowerBuild (RobotController rc, GenericTowerType towerType) throws GameActionException {

        if (rc.getNumberTowers() < 25) {
            if (rc.getChips() > 750 && currentTowerMarkLocation !=null && rc.getLocation().distanceSquaredTo(currentTowerMarkLocation) >= 2 && rc.senseNearbyRobots(assignedRuin.getMapLocation(), GameConstants.BUILD_TOWER_RADIUS_SQUARED, rc.getTeam()).length < 1) {
                rc.setIndicatorString("Attempt Tower Target " + assignedRuin.getMapLocation());
                Navigation.weightedBugNav(rc, currentTowerMarkLocation, Global.normalPathfindParams, false);
            } else {
                switch (towerType) {
                    case PAINT:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation())) {
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation());
                            RobotPlayer.overrideRefill = true;
                            lastAssignedRuin = assignedRuin;
                            if (rc.canRemoveMark(currentTowerMarkLocation)){
                                rc.removeMark(currentTowerMarkLocation);
                            }
                            assignedRuin = null;
                        }
                        return;

                    case MONEY:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation())) {
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation());
                            RobotPlayer.overrideRefill = true;
                            lastAssignedRuin = assignedRuin;
                            if (rc.canRemoveMark(currentTowerMarkLocation)){
                                rc.removeMark(currentTowerMarkLocation);
                            }
                            assignedRuin = null;
                        }
                        return;

                    case DEFENSE:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation())) {
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation());
                            RobotPlayer.overrideRefill = true;
                            lastAssignedRuin = assignedRuin;
                            if (rc.canRemoveMark(currentTowerMarkLocation)){
                                rc.removeMark(currentTowerMarkLocation);
                            }
                            assignedRuin = null;
                        }
                        return;

                    default:

                }
            }
        }

    }


    static void towerBuilding (RobotController rc, RobotInfo[]ris) throws GameActionException {
        if (rc.getNumberTowers() < 25 && assignedRuin != null) {
//             means no more tower building left to do
            if (farthestRuinTile == null && tooFarRuinTile == null) {
                GenericTowerType towerTypeToBuild = null;
                if (assignedTowerType != null) {
                    towerTypeToBuild = assignedTowerType;
                    markTowerType(rc, towerTypeToBuild);
                } else {
                    markTowerType(rc, towerTypeRn);
                    towerTypeToBuild = towerTypeRn;
                }

                attemptTowerBuild(rc, towerTypeToBuild);
                return;
            }

            if (rc.isMovementReady() && tooFarRuinTile == null) {
                rc.setIndicatorString("Tower Building Ruin " + assignedRuin.getMapLocation());
                Navigation.weightedBugNav(rc, assignedRuin.getMapLocation(), Global.normalPathfindParams, true);
            }


            if (farthestRuinTile == null && tooFarRuinTile != null && Navigation.weightedBugNav(rc, tooFarRuinTile.getMapLocation(), Global.normalPathfindParams, false)) {
                // toofartowertile we can't attack yet so try to move there

                GenericTowerType towerTypeToBuild = null;
                if (assignedTowerType != null) {
                    towerTypeToBuild = assignedTowerType;
                    markTowerType(rc, towerTypeToBuild);
                } else {
                    markTowerType(rc, towerTypeRn);
                    towerTypeToBuild = towerTypeRn;
                }

                rc.setIndicatorString("have too far tile! " + tooFarRuinTile.getMapLocation() + " " + towerTypeToBuild + " " + assignedTowerType);

                boolean useSecondaryColor = Util.getTowerPatternColor(assignedRuin, tooFarRuinTile, towerTypeToBuild);

                if (rc.canAttack(tooFarRuinTile.getMapLocation())) {
                    rc.setIndicatorString("attacked too far" + tooFarRuinTile.getMapLocation().x + " " + tooFarRuinTile.getMapLocation().y);
                    rc.attack(tooFarRuinTile.getMapLocation(), useSecondaryColor);
                    lastTargetNonTowerTile = targetNonTowerTile;
                    targetNonTowerTile = null;
                }

            } else if (farthestRuinTile != null) {
                rc.setIndicatorString("have farthest tile! " + farthestRuinTile.getMapLocation() + " " + rc.isMovementReady());
                GenericTowerType towerTypeToBuild = null;
                if (assignedTowerType != null) {
                    towerTypeToBuild = assignedTowerType;
                    markTowerType(rc, towerTypeToBuild);
                } else {
                    markTowerType(rc, towerTypeRn);
                    towerTypeToBuild = towerTypeRn;
                }
                boolean useSecondaryColor = Util.getTowerPatternColor(assignedRuin, farthestRuinTile, towerTypeToBuild);

                if (rc.canAttack(farthestRuinTile.getMapLocation()))
                    rc.attack(farthestRuinTile.getMapLocation(), useSecondaryColor);

                lastTargetNonTowerTile = targetNonTowerTile;
                targetNonTowerTile = null;
                rc.setIndicatorString("farthest " + farthestRuinTile.getMapLocation().toString() + " " + assignedRuin.getMapLocation().toString() + " ");

            }


        }
    }


    static void markTowerType (RobotController rc, GenericTowerType towerType) throws GameActionException {
//        System.out.println("attempting mark " + towerType.toString());
        if (towerType == MONEY && rc.canSenseLocation(assignedRuin.getMapLocation().add(Direction.NORTH)) && rc.senseMapInfo(assignedRuin.getMapLocation().add(Direction.NORTH)).getMark() == PaintType.EMPTY) {
            if (rc.canMark(assignedRuin.getMapLocation().add(Direction.NORTH))) {
                rc.mark(assignedRuin.getMapLocation().add(Direction.NORTH), true);
            } else {
                Navigation.weightedBugNav(rc, assignedRuin.getMapLocation().add(Direction.NORTH), Global.normalPathfindParams, true);
            }
        } else if (towerType == PAINT && rc.canSenseLocation(assignedRuin.getMapLocation().add(Direction.EAST)) && rc.senseMapInfo(assignedRuin.getMapLocation().add(Direction.EAST)).getMark() == PaintType.EMPTY) {
            if (rc.canMark(assignedRuin.getMapLocation().add(Direction.EAST))) {
                rc.mark(assignedRuin.getMapLocation().add(Direction.EAST), true);
            } else {
                Navigation.weightedBugNav(rc, assignedRuin.getMapLocation().add(Direction.EAST), Global.normalPathfindParams, true);
            }
        } else if (towerType == DEFENSE && rc.canSenseLocation(assignedRuin.getMapLocation().add(Direction.WEST)) && rc.senseMapInfo(assignedRuin.getMapLocation().add(Direction.WEST)).getMark() == PaintType.EMPTY) {
            if (rc.canMark(assignedRuin.getMapLocation().add(Direction.WEST))) {
                rc.mark(assignedRuin.getMapLocation().add(Direction.WEST), true);
            } else {
                Navigation.weightedBugNav(rc, assignedRuin.getMapLocation().add(Direction.WEST), Global.normalPathfindParams, true);
            }
        }
    }

    static void removeTowerMark (RobotController rc, GenericTowerType towerType) throws GameActionException {

    }


    public static void checkForWorkableRuin (RobotController rc, MapInfo[]nearbyTiles) throws GameActionException {
        // Search for a nearby ruin to complete.
        if (assignedRuin == null && rc.getNumberTowers() < 25) {
            int length = nearbyTiles.length;
            for (int i = length; --i >= 0; ) {
                if (shouldWorkForTowerAtTarget(rc, nearbyTiles[i], nearbyTiles)) {
                    assignedRuin = nearbyTiles[i];
                    towerTypeRn = nextTowerType;
                    assignedTowerType = null;
//                    assignedTowerType = nextTowerType;
                    return;
                }
            }
        } else if (assignedRuin != null && rc.getNumberTowers() < 25) {
            if (rc.canSenseRobotAtLocation(assignedRuin.getMapLocation())) {
                RobotPlayer.overrideRefill = true;
                lastAssignedRuin = assignedRuin;
                assignedTowerType = null;
                assignedRuin = null;

                if (currentTowerMarkLocation != null && rc.canRemoveMark(currentTowerMarkLocation)){
                    rc.removeMark(currentTowerMarkLocation);
                }
                currentTowerMarkLocation = null;

            } else if (!shouldWorkForTowerAtTarget(rc, assignedRuin, nearbyTiles)) {
                RobotPlayer.overrideRefill = true;
                lastAssignedRuin = assignedRuin;
                assignedTowerType = null;
                assignedRuin = null;

                if (currentTowerMarkLocation != null && rc.canRemoveMark(currentTowerMarkLocation)){
                    rc.removeMark(currentTowerMarkLocation);
                }
                currentTowerMarkLocation = null;
            }
        } else {
            lastAssignedRuin = assignedRuin;
            assignedTowerType = null;
            assignedRuin = null;
        }
    }

    static boolean awayFromCenterSRPCheck(RobotController rc) throws GameActionException {
        return Math.abs(rc.getLocation().x - Global.mapWidth/2) > Global.mapWidth/4 && Math.abs(rc.getLocation().y - Global.mapHeight/2) > Global.mapHeight/4;
    }


    static void understandSurroundings (RobotController rc, MapInfo[]mapInfos, GenericTowerType towerTypeRn) throws GameActionException {
        farthestRuinTile = null;
        tooFarRuinTile = null;

        MapInfo tempSRPCenter = null;

        // calculate potential coordinate
        MapLocation rcLocation = rc.getLocation();
        potentialSRPCenter = rc.getLocation().translate(-(rcLocation.x % 4 == 0 ? 4 : rcLocation.x % 4) + Global.srpXOffset, -(rcLocation.y % 4 == 0 ? 4 : rcLocation.y % 4) + Global.srpYOffset);
        potentialSRPTileCounter = 0;
        boolean failedSRPCheck = false; // could clean up more by not using int but just trying to reduce bytecode for now

        MapInfo assignedRuinLocal = assignedRuin;
        MapInfo patternTile;


        for (int i = mapInfos.length; --i >= 0; ) {
            patternTile = mapInfos[i];

            // immediately skip common undesirable candidates
            if (patternTile.isWall()) continue;
            if (patternTile.hasRuin()) continue;
            // what else ^ is automatically undesirable?


            MapLocation patternTileLocation = patternTile.getMapLocation();

            boolean isPatternAlly = patternTile.getPaint().isAlly();
            boolean isPatternSecondary = patternTile.getPaint().isSecondary();

            int rcDistanceToTile = rc.getLocation().distanceSquaredTo(patternTileLocation);
            int patternDistanceToAssigned = assignedRuinLocal != null ? patternTileLocation.distanceSquaredTo(assignedRuinLocal.getMapLocation()) : Integer.MAX_VALUE;


            // detect srps by counting valid squares around potential spot
            if (!failedSRPCheck && rc.getRoundNum() > Global.roundsBeforeSRP && rc.getLocation().distanceSquaredTo(Global.mapCenter)>(Global.mapSize/300)) {
                int distanceToPotentialCenter = patternTile.getMapLocation().distanceSquaredTo(potentialSRPCenter);
                if (distanceToPotentialCenter <= 8) {
                    boolean color = Util.getSRPPaintColor(patternTileLocation, potentialSRPCenter);
                    if (patternTile.getMark() == PaintType.EMPTY || (isPatternAlly && color != isPatternSecondary)) {
                        potentialSRPTileCounter += 1;
                    }
                    if (patternTile.getMark() != PaintType.EMPTY || patternTile.getPaint().isEnemy()) {
                        potentialSRPTileCounter -= 1;
                        failedSRPCheck = true;
                    }
                } else if (distanceToPotentialCenter < 16) {
                    if (patternTile.getMark() != PaintType.EMPTY || patternTile.getPaint().isEnemy()) {
                        potentialSRPTileCounter -= 1;
                        failedSRPCheck = true;
                    }
                }
                if (potentialSRPTileCounter == 25) {
                    assignedSRPCenter = rc.senseMapInfo(potentialSRPCenter);
                    if (assignedSRPCenter.getMark() == PaintType.EMPTY && rc.canMark(assignedSRPCenter.getMapLocation())) {
                        rc.mark(assignedSRPCenter.getMapLocation(), false);
                    }
                }
            }


            if (assignedSRPCenter == null) {
                if ((patternTile.getMark() == PaintType.ALLY_PRIMARY && isPatternAlly)) {
                    tempSRPCenter = patternTile;
                }
            }

            if (tempSRPCenter != null && assignedSRPCenter == null) {
                if (patternTile.getMapLocation().distanceSquaredTo(tempSRPCenter.getMapLocation()) <= 8) {
                    boolean color = Util.getSRPPaintColor(patternTileLocation, tempSRPCenter.getMapLocation());
                    if (!patternTile.getPaint().isEnemy() && isPatternSecondary != color || patternTile.getPaint() == PaintType.EMPTY) {
                        assignedSRPCenter = tempSRPCenter;
                    }
                }
            }

            if (isPatternAlly) {
                if (nearestSafeTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                    nearestSafeTile = patternTile;
                } else if (nearestSafeTile == null) {
                    nearestSafeTile = patternTile;
                }
            }


            if (rc.getRoundNum() > Global.roundsBeforeSRP) {
                if (assignedSRPCenter != null) {
                    boolean otherCheck = patternTileLocation.distanceSquaredTo(assignedSRPCenter.getMapLocation()) <= 8;
                    if (otherCheck) {
                        boolean color = Util.getSRPPaintColor(patternTileLocation, assignedSRPCenter.getMapLocation());
                        if (patternTile.getPaint() == PaintType.EMPTY || (isPatternAlly && color != isPatternSecondary)) {
                            if (targetNonTowerTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())) {
                                targetNonTowerTile = patternTile;
                            } else if (targetNonTowerTile == null) {
                                targetNonTowerTile = patternTile;
                            }
                        }
                    }
                }
                // should it go for empty tiles? based on constant
                else if (rc.getRoundNum() > Global.roundsBeforeAttackingRandomEmpties) {
                    if ((patternTile.getPaint() == PaintType.EMPTY)) {
                        if (targetNonTowerTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())) {
                            targetNonTowerTile = patternTile;
                        } else if (targetNonTowerTile == null) {
                            targetNonTowerTile = patternTile;
                        }
                    }
                }
            }


            // check for tower tile
            if (assignedRuinLocal == null) continue; // can't do rest without an assigned ruin
            if (patternDistanceToAssigned <= GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED) {
                MapLocation patternTileRelLoc = patternTileLocation.translate(-assignedRuinLocal.getMapLocation().x, -assignedRuinLocal.getMapLocation().y);
                boolean useSecondaryColor;

                if (patternTileRelLoc.x == 0 && patternTileRelLoc.y == 1) {
                    // north
                    if (patternTile.getMark() == PaintType.ALLY_SECONDARY) {
                        assignedTowerType = MONEY;
                        currentTowerMarkLocation = patternTileLocation;
                    }
                } else if (patternTileRelLoc.x == 1 && patternTileRelLoc.y == 0) {
                    // east
                    if (patternTile.getMark() == PaintType.ALLY_SECONDARY) {
                        assignedTowerType = PAINT;
                        currentTowerMarkLocation = patternTileLocation;
                    }
                } else if (patternTileRelLoc.x == -1 && patternTileRelLoc.y == 0) {
                    // west
                    if (patternTile.getMark() == PaintType.ALLY_SECONDARY) {
                        assignedTowerType = DEFENSE;
                        currentTowerMarkLocation = patternTileLocation;
                    }
                }
                if (assignedTowerType != null)
                    useSecondaryColor = Util.getTowerPatternColor(assignedRuinLocal, patternTile, assignedTowerType);
                else
                    useSecondaryColor = Util.getTowerPatternColor(assignedRuinLocal, patternTile, towerTypeRn);


                if ((patternTile.getPaint() == PaintType.EMPTY || (isPatternSecondary != useSecondaryColor && isPatternAlly))) {
                    if (RobotPlayer.canAttackSafely(rc, patternTileLocation)) {
                        if (farthestRuinTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(farthestRuinTile.getMapLocation())) {
                            farthestRuinTile = patternTile;
                        } else if (farthestRuinTile == null) {
                            farthestRuinTile = patternTile;
                        }
                    } else {
                        if (tooFarRuinTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(tooFarRuinTile.getMapLocation())) {
                            tooFarRuinTile = patternTile;
                        } else if (tooFarRuinTile == null) {
                            tooFarRuinTile = patternTile;
                        }
                    }
                }
            }
        }

        lastTargetNonTowerTile = targetNonTowerTile;
    }


    public static boolean soldierRefill (RobotController rc) throws GameActionException {
        if (RobotPlayer.refilling || RobotPlayer.overrideRefill) {
            return RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity / 7, (int) (rc.getType().paintCapacity / 1.5), true);
        }

        if (assignedRuin != null) {
            MapInfo[] towerTiles = rc.senseNearbyMapInfos(assignedRuin.getMapLocation(), 8);
            int toBePainted = 0;

            for (MapInfo mi : towerTiles) {
                boolean isSecondary = assignedTowerType != null ? Util.getTowerPatternColor(assignedRuin, mi, assignedTowerType) : Util.getTowerPatternColor(assignedRuin, mi, towerTypeRn);
                if (mi.getPaint() == PaintType.EMPTY || (mi.getPaint().isSecondary() != isSecondary && mi.getPaint().isAlly())) {
                    toBePainted++;
                }

                // refill if there is enemy tile because can't complete
                if (mi.getPaint().isEnemy()) {
                    if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity / 7, (int) (rc.getType().paintCapacity / 1.5), true)) {                        rc.setIndicatorString("766");
                        return true;
                    } else if (rc.getPaint() <= 5) {
                        attemptTowerBuild(rc, assignedTowerType);
                        return true;
                    }
                    return false;
                }
            }

            if (toBePainted * 5 > rc.getPaint()) {
                // refill if there are too many empty tiles to complete
                return RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity / 7, (int) (rc.getType().paintCapacity / 1.5), true);
            }
        } else {
            return RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity / 7, (int) (rc.getType().paintCapacity / 1.5), true);
        }
        return false;
    }



    private static void handleSendingMessages (RobotController rc) throws GameActionException {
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

                        // gossip abt paint towres last. kinda unimporatnt,
                        // cuz other splashers can do it too and the info barely ever changes.
                        if (!towersContactedAboutPaintTowers.containsLocation(ri.getLocation())) {
                            Comms.suggestPaintTowerLocToTower(rc, ri.getLocation());
                            towersContactedAboutPaintTowers.addLocation(ri.getLocation());
                        }
                    }
                }
            } else {
                System.out.println("refusing to send bad snapshot: " + Memory.currentStoredSnapshot + "(Eval " + Memory.currentSnapshotEval + " < 25)");
            }

        }
    }
}
