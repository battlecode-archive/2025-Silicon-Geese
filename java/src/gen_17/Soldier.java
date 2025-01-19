package gen_17;

import battlecode.common.*;

import static gen_17.Global.GenericTowerType.MONEY;
import static gen_17.Global.GenericTowerType.PAINT;

public class Soldier {

    // important surrounding information
    static MapInfo assignedRuin;
    static MapInfo lastAssignedRuin;
    static MapInfo assignedSRPCenter;
    static MapInfo nearestSafeTile;

    static MapInfo lastTargetNonTowerTile;
    static MapInfo targetNonTowerTile;
    static MapInfo flaggedRuin;

    // temporary variables - idc if they global
    static MapInfo farthestRuinTile;
    static MapInfo tooFarRuinTile; // too far to attack
    static int countSRPReadyAroundPlayer = 0;

    static MapLocation[] potentialSRPCenters = new MapLocation[5]; // only check the four potential ones around the player cuz of radius
    static int[] potentialSRPTileCounters = new int[5];

    // other goofy crap
    static boolean bullyMode = false;
    static boolean foundInitialEnemyTower;
    static int whenFlagged;
    static boolean isTeamA;

    static Global.GenericTowerType towerTypeRn;



    public static void initSoldier(RobotController rc, boolean _zurg) throws GameActionException {
        // zerg rush?
//        if (rc.getRoundNum() < 5) {
//            zerg = true;
//            Navigation.wanderTarget = new MapLocation(rc.getMapWidth()-1 - Navigation.spawnLocation.x, rc.getMapHeight()-1 - Navigation.spawnLocation.y);
//        }

        if (!bullyMode){
            RobotInfo[] ris = rc.senseNearbyRobots();
            for (RobotInfo ri : ris){
                if (ri.getType().isTowerType()){
                    MapLocation relLoc = rc.getLocation().translate(ri.getLocation().x, ri.getLocation().y);
                    if (relLoc.x != 0){
                        Navigation.wanderTarget = new MapLocation(rc.getMapWidth()/2, rc.getLocation().y);
                    } else if (relLoc.y != 0){
                        Navigation.wanderTarget = new MapLocation(rc.getLocation().x, rc.getMapHeight()/2);
                    }
                }
            }
        }

        isTeamA = rc.getTeam() == Team.A; // activates sigma mode - nvm not anymore
    }

    public static void runSoldier(RobotController rc) throws GameActionException {

        RobotPlayer.scanRefillTower(rc);
        Comms.checkMessagesAndUpdateMemory(rc);
        // advanced refill that checks if it can complete a tower before moving
        // doesn't work well if the tower type changes mid build
//        if(soldierRefill(rc)){
//            return;
//        }
        if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/4, (int) (rc.getType().paintCapacity/2), true)){
            return;
        }


        MapInfo[] mapInfos = rc.senseNearbyMapInfos();
        RobotInfo[] robotInfos = rc.senseNearbyRobots();


        towerTypeRn = Util.getTypeTowerToBuild(rc, assignedRuin);
        if (rc.getPaint()>5){
            attackTowerIfPossible(rc);

            checkForWorkableRuin(rc, mapInfos);

            countSRPReadyAroundPlayer = 0;
            understandSurroundings(rc, mapInfos, robotInfos, towerTypeRn);

//            if (assignedSRPCenter == null)
            towerBuilding(rc, robotInfos);

        } else {
            //  get tf out of the way
            Navigation.wanderTarget = Navigation.spawnLocation;

            lastAssignedRuin = assignedRuin;
            assignedRuin = null;
            targetNonTowerTile = null;
        }


//        System.out.println(targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20);
        // check to see if within safe tile and has a target

        if (assignedRuin == null && targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20) {
            // attack if possible

            if (RobotPlayer.canAttackSafely(rc, targetNonTowerTile.getMapLocation())){
                rc.setIndicatorString("ack non tower "  + targetNonTowerTile.getMapLocation() + " asigned? " + (assignedRuin != null));
                if (assignedSRPCenter != null){
                    rc.setIndicatorString("attacked for srp!");
                    rc.attack(targetNonTowerTile.getMapLocation(), Util.getSRPPaintColor(targetNonTowerTile.getMapLocation(), assignedSRPCenter.getMapLocation()));

                    // try to complete possible pattern
//                MapLocation[] centers = Util.getSRPCenters(targetNonTowerTile.getMapLocation());
//                MapLocation closest = centers[0];
                    boolean didComplete = false;
                    if (rc.canCompleteResourcePattern(assignedSRPCenter.getMapLocation())){
                        rc.completeResourcePattern(assignedSRPCenter.getMapLocation());
                        didComplete = true;
                    }

                    // if it didn't complete pattern, go to the center of it
                    if (!didComplete){
                        NewNav.weightedBugNav(rc, assignedSRPCenter.getMapLocation(), Global.normal, false);
                    }

                }

                // means its probably done with a tower waiting for it to build
                // so its just gonna go for some empty squares nearby
                else {
                    rc.setIndicatorString("attacked empty ");
                    rc.attack(targetNonTowerTile.getMapLocation(), false);
                }

                targetNonTowerTile = null;
                Navigation.lastLeftInBugNav = null;

            }

            // other wise go to it  but check if attacked already
            else if (rc.isActionReady()) {
                if (!NewNav.weightedBugNav(rc, targetNonTowerTile.getMapLocation(), Global.normal, false)){
                    targetNonTowerTile = null;
                    Navigation.lastLeftInBugNav = null;
//                System.out.println("cant move towards empty tile");
                } else {
                    rc.setIndicatorString("non tower " + targetNonTowerTile.getMapLocation().toString());
                }
            }
//            System.out.println("6 " + Clock.getBytecodeNum());
        }


        else if (targetNonTowerTile != null && !targetNonTowerTile.getMark().isAlly() && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20) {
            if (NewNav.weightedBugNav(rc, nearestSafeTile.getMapLocation(), Global.normal, false)) {
                nearestSafeTile = null;
                Navigation.lastLeftInBugNav = null;
            } else {
                rc.setIndicatorString("moving to safe tile!");
            }
        }


        // assign wander target
        if (Navigation.wanderTarget == null) {
            int spreadOutOrCenter = Global.rng.nextInt(2);
            if (rc.getPaint() <= 5) spreadOutOrCenter = 1;
            spreadOutOrCenter = 0;
            if (assignedRuin != null && rc.getPaint() > 5){
                Navigation.biasedWander(rc, assignedRuin.getMapLocation(), 5, 5);
            } else {
                if (spreadOutOrCenter == 0){
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
                } else {
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth(), rc.getMapHeight());
                }
            }
        }


        // Wandering - dont do it if there is an assigned tile
        if (rc.isMovementReady()) {
            rc.setIndicatorString("Wander Target " + Navigation.wanderTarget + " " + Navigation.lastLeftInBugNav);
            if (rc.getPaint() <= 5){
                if (!NewNav.weightedBugNav(rc, Navigation.wanderTarget, Global.avoidEnemyAndEmpty, true)) {
                    Navigation.wanderTarget = null;
                    Navigation.lastLeftInBugNav = null;
                }
//                if (!NewNav.weightedBugNav(rc, Navigation.wanderTarget)){
//                    NewNav.resetPathfinding();
//                }
            } else {
                if (rc.isActionReady()){
                    if (!NewNav.weightedBugNav(rc, Navigation.wanderTarget, Global.avoidEnemyTiles, true)) {
                        Navigation.wanderTarget = null;
                        Navigation.lastLeftInBugNav = null;
                    }
                } else {
                    if (!NewNav.weightedBugNav(rc, Navigation.wanderTarget, Global.avoidEnemyAndEmpty, true)) {
                        Navigation.wanderTarget = null;
                        Navigation.lastLeftInBugNav = null;
                    }
                }

//                if (!NewNav.weightedBugNav(rc, Navigation.wanderTarget)){
//                    NewNav.resetPathfinding();
//                }
            }

        }
        // try to reach assigned tile if not already
        else if (rc.isMovementReady() && assignedRuin != null && rc.getLocation().distanceSquaredTo(assignedRuin.getMapLocation())>8){
            rc.setIndicatorString("moving towards assigned ruin!");
            if (!Navigation.bugNavBalls(rc, assignedRuin.getMapLocation())){
                rc.setIndicatorString("cant reach assigned tile " + assignedRuin.getMapLocation().toString());
            }
        }


        // check if wanderTarget is still valid
        if (Navigation.wanderTarget != null && rc.canSenseLocation(Navigation.wanderTarget)) {
            if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable())  {
                Navigation.wanderTarget = null;
                Navigation.lastLeftInBugNav = null;
            } else if (rc.getLocation().equals(Navigation.wanderTarget)) {
                Navigation.wanderTarget = null;
                Navigation.lastLeftInBugNav = null;
            }
        }



        // Try to paint beneath us as we walk to avoid paint penalties.
        // Avoiding wasting paint by re-painting our own tiles.

        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (currentTile.getPaint() == PaintType.EMPTY && RobotPlayer.canAttackSafely(rc, rc.getLocation())) {
            rc.attack(rc.getLocation());
        }

//        System.out.println("9 " + Clock.getBytecodeNum());


    }
    // end of run soldier function - just a marker cuz i get lost



    static boolean attackTowerIfPossible(RobotController rc) throws GameActionException {
        RobotInfo[] ris = rc.senseNearbyRobots(9, rc.getTeam().opponent());
        for (RobotInfo ri : ris){
            if(ri.getType().isTowerType() && RobotPlayer.canAttackSafely(rc, ri.getLocation())){
                rc.attack(ri.getLocation());
                return true;
            }
        }
        return false;
    }



    static boolean shouldWorkForTowerAtTarget(RobotController rc, MapInfo tile, MapInfo[] nearbyTiles) throws GameActionException {
        if (!tile.hasRuin()) return false;
        if (rc.canSenseRobotAtLocation(tile.getMapLocation())) return false;

        if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation()) && (rc.getRoundNum() - whenFlagged) < 10){
            return false;
        } else if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation())){
            flaggedRuin = null;
            whenFlagged = 0;
        }

        // check how many tiles there are to even paint
        int toBePainted = 0;
        int enemyTiles = 0;


        // TODO: gotta try to optimize this
        for (MapInfo mi : nearbyTiles){
            if (mi.getMapLocation().distanceSquaredTo(tile.getMapLocation()) > 8) continue;

            boolean isSecondary = Util.getTowerPatternColor(tile, mi, towerTypeRn);
            if (mi.getPaint() == PaintType.EMPTY || (mi.getPaint().isSecondary() != isSecondary && mi.getPaint().isAlly())){
                toBePainted++;
            }
            if (mi.getPaint().isEnemy()){
                enemyTiles++;
            }
        }

        // if there are enemy tiles don't work here. save it so that you don't try to work here for a bit
        if (enemyTiles > 0){
            flaggedRuin = tile;
            whenFlagged = rc.getRoundNum();
            return false;
        }

        return true;
    }

    static boolean attemptTowerBuild(RobotController rc, Global.GenericTowerType towerType) throws GameActionException {
//        if (rc.getChips() < 1000){
//            MapLocation east = assignedRuin.getMapLocation().add(Direction.EAST);
//            if (rc.canSenseLocation(east)){
//                MapInfo mi = rc.senseMapInfo(east);
//                if (mi.getMark() == PaintType.EMPTY){
//                    if (rc.canMark(east)){
//                        rc.mark(east, towerTypeRn == MONEY ? true : false);
//                    }
//                }
//            }
//            return false;
//        }

        if (rc.getNumberTowers() < 25) {
            if (rc.getChips() > 750 && rc.getLocation().distanceSquaredTo(assignedRuin.getMapLocation()) >= GameConstants.BUILD_TOWER_RADIUS_SQUARED && rc.senseNearbyRobots(assignedRuin.getMapLocation(), GameConstants.BUILD_TOWER_RADIUS_SQUARED, rc.getTeam()).length < 1){
                Navigation.bugNavBalls(rc, assignedRuin.getMapLocation());
            }
            else {
                switch (towerType){
                    case PAINT:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation());
                            lastAssignedRuin = assignedRuin;
                            assignedRuin = null;
                            return true;
                        } else { return false; }

                    case MONEY:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation());
                            lastAssignedRuin = assignedRuin;
                            assignedRuin = null;
                            return true;
                        } else { return false; }

                    case DEFENSE:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation());
                            lastAssignedRuin = assignedRuin;
                            assignedRuin = null;
                            return true;
                        } else { return false; }

                    default: return false;

                }
            }
        }

        return false;
    }



    static boolean towerBuilding(RobotController rc, RobotInfo[] ris) throws GameActionException {

        if (rc.getNumberTowers() < 25 && assignedRuin != null) {
//            rc.setIndicatorString("have ass ruin!  " + assignedRuin.getMapLocation() + " " + (targetNonTowerTile != null ? targetNonTowerTile.getMapLocation() : null) + " " + assignedSRPCenter.getMapLocation() + " " + nearestSafeTile.getMapLocation());

//             means no more tower building left to do
            // so if we can't build it rn
            // just mark it! wow right
            if (farthestRuinTile == null && tooFarRuinTile == null){

//                int numOthers = 0;
//                for (RobotInfo ri : ris){
//                    if (ri.getTeam() == rc.getTeam() && ri.getType().isRobotType() && ri.getLocation().isWithinDistanceSquared(assignedRuin.getMapLocation(), 8)){
//                        numOthers += 1;
//                    }
//                }
//
//                if (numOthers > 0){
//
//                }

                Global.GenericTowerType toweryType = towerTypeRn;
                MapLocation colorMark = assignedRuin.getMapLocation().add(Direction.EAST);
                if (rc.canSenseLocation(colorMark)){
                    MapInfo east = rc.senseMapInfo(colorMark);
                    if (east.getMark()!=PaintType.EMPTY){
                        toweryType = east.getMark().isSecondary() ? MONEY : PAINT;
                    }
                }
                attemptTowerBuild(rc, toweryType);
                return true;
            }

            if (assignedRuin != null && rc.isMovementReady() && tooFarRuinTile == null){
                Navigation.bugNavMopperScaredyCat(rc, assignedRuin.getMapLocation());
            }


            rc.setIndicatorString(farthestRuinTile + " " + tooFarRuinTile);

            if (farthestRuinTile == null && tooFarRuinTile != null && Navigation.bugNavBalls(rc, tooFarRuinTile.getMapLocation())){
                // toofartowertile we can't attack yet so try to move there
                rc.setIndicatorString("have too far tile! " + tooFarRuinTile.getMapLocation());
                Global.GenericTowerType toweryType = towerTypeRn;
                MapLocation colorMark = assignedRuin.getMapLocation().add(Direction.EAST);
                if (rc.canSenseLocation(colorMark)){
                    MapInfo east = rc.senseMapInfo(colorMark);
                    if (east.getMark()!=PaintType.EMPTY){
                        toweryType = east.getMark().isSecondary() ? MONEY : PAINT;
                    }
                }
                boolean useSecondaryColor = Util.getTowerPatternColor(assignedRuin, tooFarRuinTile, toweryType);

                if (RobotPlayer.canAttackSafely(rc, tooFarRuinTile.getMapLocation())) {
                    rc.setIndicatorString("attacked too far" + tooFarRuinTile.getMapLocation().x + " " + tooFarRuinTile.getMapLocation().y);
                    rc.attack(tooFarRuinTile.getMapLocation(), useSecondaryColor);
                    lastTargetNonTowerTile = targetNonTowerTile;
                    targetNonTowerTile = null;
                }

                // uncommenting this causes soldiers to immediately lock in a tower for a select ruin
                // not a bad thing but then sometimes enough paint towers aren't built or too many are built
//                MapLocation east = assignedRuin.getMapLocation().add(Direction.EAST);
//                if (rc.canSenseLocation(east)){
//                    MapInfo mi = rc.senseMapInfo(east);
//                    if (mi.getMark() == PaintType.EMPTY){
//                        if (rc.canMark(east)){
//                            rc.mark(east, toweryType == MONEY ? true : false);
//                        }
//                    }
//                }
            }
            else if (farthestRuinTile != null){
                rc.setIndicatorString("have farthest tile! " + farthestRuinTile.getMapLocation() + " " + rc.isMovementReady());
//                Global.GenericTowerType toweryType = towerTypeRn;
//                MapLocation colorMark = assignedRuin.getMapLocation().add(Direction.EAST);
//                if (rc.canSenseLocation(colorMark)){
//                    MapInfo east = rc.senseMapInfo(colorMark);
//                    if (east.getMark()!=PaintType.EMPTY){
//                        toweryType = east.getMark().isSecondary() ? MONEY : PAINT;
//                    }
//                }
                boolean useSecondaryColor = Util.getTowerPatternColor(assignedRuin, farthestRuinTile, towerTypeRn);

                if (rc.canAttack(farthestRuinTile.getMapLocation()))
                    rc.attack(farthestRuinTile.getMapLocation(), useSecondaryColor);

                lastTargetNonTowerTile = targetNonTowerTile;
                targetNonTowerTile = null;
                rc.setIndicatorString("farthest " + farthestRuinTile.getMapLocation().toString() + " " + assignedRuin.getMapLocation().toString() + " " + rc.isMovementReady());

                // uncommenting this causes soldiers to immediately lock in a tower for a select ruin
//                MapLocation east = assignedRuin.getMapLocation().add(Direction.EAST);
//                if (rc.canSenseLocation(east)){
//                    MapInfo mi = rc.senseMapInfo(east);
//                    if (mi.getMark() == PaintType.EMPTY){
//                        if (rc.canMark(east)){
//                            rc.mark(east, toweryType == MONEY ? true : false);
//                        }
//                    }
//                }
            }


            return true;
        }
        return false;
    }



    public static boolean checkForWorkableRuin(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
        // Search for a nearby ruin to complete.
        if (assignedRuin == null && rc.getNumberTowers() < 25) {
            int length = nearbyTiles.length;
            for (int i = length; --i >= 0;) {
                if (shouldWorkForTowerAtTarget(rc, nearbyTiles[i], nearbyTiles)) {
                    assignedRuin = nearbyTiles[i];
                    return true;
                }
            }
        } else if (assignedRuin != null && rc.getNumberTowers() < 25){
            if (rc.canSenseRobotAtLocation(assignedRuin.getMapLocation())) {
                lastAssignedRuin = assignedRuin;
                assignedRuin = null;
                return false;
            }
            else if (!shouldWorkForTowerAtTarget(rc, assignedRuin, nearbyTiles)){
                lastAssignedRuin = assignedRuin;
                assignedRuin = null;
                return false;
            }
        }
        else {
//            System.out.println("Cancel Towering");
            lastAssignedRuin = assignedRuin;
            assignedRuin = null;
            return false;
        }
        return true;
    }



    public static void understandSurroundings(RobotController rc, MapInfo[] mapInfos, RobotInfo[] robotInfos, Global.GenericTowerType towerTypeRn) throws GameActionException {
        farthestRuinTile = null;
        tooFarRuinTile = null;

        MapInfo tempSRPCenter = null;


        // calculate potential coordinates
        MapLocation myfkinlocation = rc.getLocation();
//        potentialSRPCenters[0] = rc.getLocation();
        potentialSRPCenters[0] = rc.getLocation().translate(-(myfkinlocation.x % 4 == 0 ? 4 : myfkinlocation.x % 4)+2, -(myfkinlocation.y % 4 == 0 ? 4 : myfkinlocation.y % 4)+2);
        potentialSRPTileCounters[0] = 0;
        potentialSRPCenters[1] = rc.getLocation().translate(-2+(myfkinlocation.x % 4), 2-(myfkinlocation.y % 4));
        potentialSRPTileCounters[1] = 0;
        potentialSRPCenters[2] = potentialSRPCenters[0].translate(-4, 0);
        potentialSRPTileCounters[2] = 0;
        potentialSRPCenters[3] = potentialSRPCenters[0].translate(0, 4);
        potentialSRPTileCounters[3] = 0;
        potentialSRPCenters[4] = potentialSRPCenters[0].translate(0, -4);
        potentialSRPTileCounters[4] = 0;



        for (MapInfo patternTile : mapInfos) {
            // immediately skip common undesirable candidates
            if (patternTile.isWall()) continue;
            if (patternTile.hasRuin()) continue;
            // what else ^ is automatically undesirable?


            MapLocation patternTileLocation = patternTile.getMapLocation();

            boolean isPatternAlly = patternTile.getPaint().isAlly();
            boolean isPatternSecondary = patternTile.getPaint().isSecondary();

            int rcDistanceToTile = rc.getLocation().distanceSquaredTo(patternTileLocation);
            int patternDistanceToAssigned = assignedRuin != null ? patternTileLocation.distanceSquaredTo(assignedRuin.getMapLocation()) : Integer.MAX_VALUE;

            // detect srps by counting valid squares around potential spots
//            System.out.println("before " + Clock.getBytecodeNum());
//            if (assignedSRPCenter == null){
            for (int i = 1; --i >= 0;){
                int distanceToPotentialCenter = patternTile.getMapLocation().distanceSquaredTo(potentialSRPCenters[i]);
                if (distanceToPotentialCenter <= 8){
                    // means now the tower marking will not work
//                    RobotInfo t = rc.senseRobotAtLocation(patternTileLocation);
                    boolean color = Util.getSRPPaintColor(patternTileLocation, potentialSRPCenters[i]);
                    if (patternTile.getMark() == PaintType.EMPTY || (isPatternAlly && color != isPatternSecondary)){
                        potentialSRPTileCounters[i] += 1;
                    }
                    if (patternTile.getMark() != PaintType.EMPTY || patternTile.getPaint().isEnemy()){
                        potentialSRPTileCounters[i] -= 1;
                    }
                } else if (distanceToPotentialCenter < 16){
                    if (patternTile.getMark() != PaintType.EMPTY || patternTile.getPaint().isEnemy()){
                        potentialSRPTileCounters[i] -= 1;
                    }
                }
                if (potentialSRPTileCounters[i]==25){
                    assignedSRPCenter = rc.senseMapInfo(potentialSRPCenters[i]);
                    if (assignedSRPCenter.getMark() == PaintType.EMPTY && rc.canMark(assignedSRPCenter.getMapLocation())){
                        rc.mark(assignedSRPCenter.getMapLocation(), false);
                    }
                    break;
                }
            }


            if (assignedSRPCenter == null){
                if ((patternTile.getMark() == PaintType.ALLY_PRIMARY && isPatternAlly)){
                    tempSRPCenter = patternTile;
                }
            }

            if (tempSRPCenter != null && assignedSRPCenter == null){
                if (patternTile.getMapLocation().distanceSquaredTo(tempSRPCenter.getMapLocation())<=8){
                    boolean color = Util.getSRPPaintColor(patternTileLocation, tempSRPCenter.getMapLocation());
                    if (!patternTile.getPaint().isEnemy() && isPatternSecondary != color || patternTile.getPaint() == PaintType.EMPTY){
                        assignedSRPCenter = tempSRPCenter;
                    }
                }
            }

            if (isPatternAlly) {
                if (nearestSafeTile !=  null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                    nearestSafeTile = patternTile;
                } else if (nearestSafeTile == null) {
                    nearestSafeTile = patternTile;
                }
            }

//             find tile for srp (non tower tile)
             // should be ignored if there is a robot tower built already?

            if (rc.getRoundNum() > Global.roundsBeforeSRP){
                if (assignedSRPCenter != null){
//                    boolean check = patternDistanceToAssigned>GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED;
                    boolean otherCheck = patternTileLocation.distanceSquaredTo(assignedSRPCenter.getMapLocation())<=8;
                    if (otherCheck) {
                        boolean color = Util.getSRPPaintColor(patternTileLocation, assignedSRPCenter.getMapLocation());
                        if (!patternTile.getMapLocation().equals(lastTargetNonTowerTile) && (patternTile.getPaint() == PaintType.EMPTY || (isPatternAlly && color != isPatternSecondary))) {
                            if (targetNonTowerTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())){
                                targetNonTowerTile = patternTile;
                            } else if (targetNonTowerTile == null) {
                                targetNonTowerTile = patternTile;
                            }
                        }
                    }
                }
                // should it go for empty tiles? yes for now
//                else {
//                    if ((patternTile.getPaint() == PaintType.EMPTY)) {
//                        if (targetNonTowerTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())){
//                            targetNonTowerTile = patternTile;
//                        } else if (targetNonTowerTile == null) {
//                            targetNonTowerTile = patternTile;
//                        }
//                    }
//                }
            }


            // check for tower tile
            if (assignedRuin == null) continue; // can't do rest without an assigned ruin
            if (patternDistanceToAssigned<=GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED){
//                Global.GenericTowerType toweryType = towerTypeRn;

                // tower marking not being used right now
//                MapLocation colorMark = assignedRuin.getMapLocation().add(Direction.EAST);
//                if (rc.canSenseLocation(colorMark)){
//                    MapInfo east = rc.senseMapInfo(colorMark);
//                    if (east.getMark()!=PaintType.EMPTY){
//                        toweryType = east.getMark().isSecondary() ? MONEY : PAINT;
//                    }
//                } else {
//                    // maybe move towards it?
//                    Navigation.bugNav(rc, colorMark);
//                    continue;
//                }

                boolean useSecondaryColor  = Util.getTowerPatternColor(assignedRuin, patternTile, towerTypeRn);;

                if ((patternTile.getPaint() == PaintType.EMPTY || (isPatternSecondary != useSecondaryColor && isPatternAlly))) {
                    if (RobotPlayer.canAttackSafely(rc, patternTileLocation)) {
                        if (farthestRuinTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(farthestRuinTile.getMapLocation()))
                        {
                            farthestRuinTile = patternTile;
                        }
                        else if (farthestRuinTile == null){
                            farthestRuinTile = patternTile;
                        }
                    } else {
                        if (tooFarRuinTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(tooFarRuinTile.getMapLocation())){
                            tooFarRuinTile = patternTile;
                        } else if (tooFarRuinTile == null){
                            tooFarRuinTile = patternTile;
                        }

                    }
                }

            }
        }

        lastTargetNonTowerTile = targetNonTowerTile;
    }



    // putting all unused functions at the end
    // dont wanna delete them in case ideas come up

    static void bullyMode(RobotController rc) throws GameActionException{
        if (bullyMode){
            rc.setIndicatorString("wander target " + Navigation.wanderTarget.toString());
            boolean foundOneRn = false;

            MapLocation closest = null;

            if (!foundInitialEnemyTower && rc.getLocation().equals(Navigation.wanderTarget)){
                RobotInfo[] ris = rc.senseNearbyRobots(9);
                for (RobotInfo ri : ris){
                    if (ri.getTeam() != rc.getTeam() && ri.getType().isTowerType()){
                        if (closest != null && rc.getLocation().distanceSquaredTo(ri.getLocation())<rc.getLocation().distanceSquaredTo(closest)){
                            closest = ri.getLocation();
                        } else if (closest == null){
                            closest = ri.getLocation();
                        }
                    }
                }
                if (closest != null){
                    Navigation.wanderTarget = closest;
                    foundOneRn = true;
                }
            }



            if (foundOneRn){
                foundInitialEnemyTower = true;
            } else if (foundInitialEnemyTower && !foundOneRn){
                if (!rc.canSenseRobotAtLocation(Navigation.wanderTarget)){
                    Navigation.wanderTarget = Navigation.spawnLocation;
                    if (rc.canSenseLocation(Navigation.spawnLocation)){
                        bullyMode = false;
                    }
                }
            }

            Navigation.bugNav(rc, Navigation.wanderTarget);

            if (foundInitialEnemyTower){
                if (RobotPlayer.canAttackSafely(rc, Navigation.wanderTarget)){
                    rc.attack(Navigation.wanderTarget);
                }
            }

            return;
        }
    }

    // we might still use this at some point
    public static boolean soldierRefill(RobotController rc) throws GameActionException{
        if (assignedRuin != null){
            MapInfo[] towerTiles = rc.senseNearbyMapInfos(assignedRuin.getMapLocation(), 8);
            int toBePainted = 0;

            for (MapInfo mi : towerTiles){
                boolean isSecondary = Util.getTowerPatternColor(assignedRuin, mi, Util.getTypeTowerToBuild(rc, mi));
                if (mi.getPaint() == PaintType.EMPTY || (mi.getPaint().isSecondary() != isSecondary && mi.getPaint().isAlly())){
                    toBePainted++;
                }

                // refill if there is enemy tile because can't complete
                if (mi.getPaint().isEnemy()){
                    if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/3, (int) (rc.getType().paintCapacity/1.5), true)){
                        rc.setIndicatorString("REFILLING RETURN TURE!");
                        return true;
                    } else if (rc.getPaint() <= 5){
//                        attemptTowerBuild(rc);
//                        return;
                    }
                    break;
                }
            }

            if (toBePainted*5 > rc.getPaint()){
                // refill if there are too many empty tiles to complete
                if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/3, (int) (rc.getType().paintCapacity/1.5), true)){
                    rc.setIndicatorString("REFILLING RETURN TURE!");
                    return true;
                } else if (rc.getPaint() <= 5){
//                    attemptTowerBuild(rc);
//                    return;
                }
            }
        } else {
            // refill if no assigned ruin
            if (RobotPlayer.attemptRefill(rc, rc.getType().paintCapacity/3, (int) (rc.getType().paintCapacity/1.5), true)){
                rc.setIndicatorString("REFILLING RETURN TURE!");
                return true;
            } else if (rc.getPaint() < 5){
//                return;
            }
        }
        return false;
    }
}
