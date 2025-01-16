package gen_13;

import battlecode.common.*;

import static gen_13.Global.GenericTowerType.MONEY;
import static gen_13.Global.GenericTowerType.PAINT;

public class Soldier {


    // important surrounding information
    static MapInfo assignedRuin;
    static MapInfo assignedSRPCenter;
    static MapInfo nearestSafeTile;
    static MapInfo targetNonTowerTile;
    static MapInfo flaggedRuin;

    // temporary variables - idc if they global
    static MapInfo farthestRuinTile;
    static MapInfo tooFarRuinTile; // too far to attack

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
        // advanced refill that checks if it can complete a tower before moving
        // doesn't work well if the tower type changes mid build
//        if(soldierRefill(rc)){
//            return;
//        }

//        System.out.println("Soldier Start" + Clock.getBytecodeNum());

        // overall refactor logic?
        // step by step

        // TODO: add attack and lock on to towers somewhere
        // check and attempt refill - check
        // look for tower tiles
        // look for srp tiles
        // wander

        if (RobotPlayer.attemptRefill(rc, true)){
            return;
        }

//        if (rc.getPaint()<=5){
//            rc.disintegrate();
//        }

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();


        towerTypeRn = Util.getTypeTowerToBuild(rc, assignedRuin);
        if (rc.getPaint()>5){
            attackTowerIfPossible(rc);

            checkForWorkableRuin(rc, nearbyTiles);

            // check for srp
//            int bytecodebefore = Clock.getBytecodeNum();
            understandSurroundings(rc, nearbyTiles, towerTypeRn);
//            System.out.println(Clock.getBytecodeNum() - bytecodebefore);
            towerBuilding(rc);

        } else {
            //  get tf out of the way
//            Navigation.wanderTarget = Navigation.spawnLocation;

            assignedRuin = null;
            targetNonTowerTile = null;
        }


//        System.out.println("Soldier Tower Building Or Scan" + Clock.getBytecodeNum());

        // resense
        if (targetNonTowerTile != null && rc.canSenseLocation(targetNonTowerTile.getMapLocation())){
            if (assignedRuin == null){
                targetNonTowerTile = rc.senseMapInfo(targetNonTowerTile.getMapLocation());
            } else if (assignedRuin.getMapLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())<=GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED){
                targetNonTowerTile = null;
                Navigation.lastLeftInBugNav = null;
            }
        }
        else {
            targetNonTowerTile = null;
            Navigation.lastLeftInBugNav = null;
        }



        // check to see if within safe tile and has a target
        if (targetNonTowerTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20) {
            // attack if possible
            if (RobotPlayer.canAttackSafely(rc, targetNonTowerTile.getMapLocation())){
                rc.setIndicatorString("ack non tower "  + targetNonTowerTile.getMapLocation() + " asigned? " + (assignedRuin != null));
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
                    Navigation.bugNavAvoidEnemy(rc, assignedSRPCenter.getMapLocation());
                }

                targetNonTowerTile = null;
                Navigation.lastLeftInBugNav = null;
            }

            // other wise go to it  but check if attacked already, BECUZ THAT MEANS TOWERBUILDING ATTACKED ALREADY
            else if (rc.isActionReady()) {
                if (!Navigation.bugNavBalls(rc, targetNonTowerTile.getMapLocation())){
                    targetNonTowerTile = null;
                    Navigation.lastLeftInBugNav = null;
//                System.out.println("cant move towards empty tile");
                } else {
                    rc.setIndicatorString("non tower " + targetNonTowerTile.getMapLocation().toString());
                }
            }
        }

        else if (targetNonTowerTile != null && !targetNonTowerTile.getMark().isAlly() && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20) {
            if (!Navigation.bugNavBalls(rc, nearestSafeTile.getMapLocation())) {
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
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/5, rc.getMapHeight()/5);
                } else {
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth(), rc.getMapHeight());
                }
            }
        }

        // Wandering - dont do it if there is an assigned tile
        if (rc.isMovementReady() && assignedRuin == null) {
            rc.setIndicatorString("Wander Target " + Navigation.wanderTarget.x + " " + Navigation.wanderTarget.y);
            if (rc.getPaint() <= 5){
                if (!Navigation.bugNavMopperScaredyCat(rc, Navigation.wanderTarget)) {
                    Navigation.wanderTarget = null;
                    Navigation.lastLeftInBugNav = null;
                }
            } else {
                if (!Navigation.bugNavBalls(rc, Navigation.wanderTarget)) {
                    Navigation.wanderTarget = null;
                    Navigation.lastLeftInBugNav = null;
                }
            }

        }
        // try to reach assigned tile if not already
        else if (rc.isMovementReady() && assignedRuin != null && rc.getLocation().distanceSquaredTo(assignedRuin.getMapLocation())>8){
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
        if (!currentTile.getPaint().isAlly() && RobotPlayer.canAttackSafely(rc, rc.getLocation())) {
            rc.attack(rc.getLocation());
        }


        RobotPlayer.scanRefillTower(rc);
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
        if (rc.getChips() < 1000){
            MapLocation east = assignedRuin.getMapLocation().add(Direction.EAST);
            if (rc.canSenseLocation(east)){
                MapInfo mi = rc.senseMapInfo(east);
                if (mi.getMark() == PaintType.EMPTY){
                    if (rc.canMark(east)){
                        rc.mark(east, towerTypeRn == MONEY ? true : false);
                    }
                }
            }
            return false;
        }

        if (rc.getNumberTowers() < 25) {
            if (rc.getLocation().distanceSquaredTo(assignedRuin.getMapLocation()) > GameConstants.BUILD_TOWER_RADIUS_SQUARED && rc.senseNearbyRobots(assignedRuin.getMapLocation(), GameConstants.BUILD_TOWER_RADIUS_SQUARED, rc.getTeam()).length < 1){
                Navigation.bugNavAvoidEnemy(rc, assignedRuin.getMapLocation());
            }
            else {
                switch (towerType){
                    case PAINT:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedRuin.getMapLocation());
                            assignedRuin = null;
                            return true;
                        } else { return false; }

                    case MONEY:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedRuin.getMapLocation());
                            assignedRuin = null;
                            return true;
                        } else { return false; }

                    case DEFENSE:
                        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation())){
                            rc.completeTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedRuin.getMapLocation());
                            assignedRuin = null;
                            return true;
                        } else { return false; }

                    default: return false;

                }
            }
        }

        return false;
    }



    static boolean towerBuilding(RobotController rc) throws GameActionException {
        if (rc.getNumberTowers() < 25 && assignedRuin != null) {
            rc.setIndicatorString("have target!  " + assignedRuin.getMapLocation().x + " " + assignedRuin.getMapLocation().y);

//             means no more tower building left to do
            // so if we can't build it rn
            // just mark it! wow right
            if (farthestRuinTile == null && tooFarRuinTile == null){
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


            if (farthestRuinTile == null && tooFarRuinTile != null && Navigation.bugNav(rc, tooFarRuinTile.getMapLocation())){
                // toofartowertile we can't attack yet so try to move there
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
                }

                // uncommenting this causes soldiers to immediately lock in a tower for a select ruin
                MapLocation east = assignedRuin.getMapLocation().add(Direction.EAST);
                if (rc.canSenseLocation(east)){
                    MapInfo mi = rc.senseMapInfo(east);
                    if (mi.getMark() == PaintType.EMPTY){
                        if (rc.canMark(east)){
                            rc.mark(east, toweryType == MONEY ? true : false);
                        }
                    }
                }
            }
            else if (farthestRuinTile != null){
                Global.GenericTowerType toweryType = towerTypeRn;
                MapLocation colorMark = assignedRuin.getMapLocation().add(Direction.EAST);
                if (rc.canSenseLocation(colorMark)){
                    MapInfo east = rc.senseMapInfo(colorMark);
                    if (east.getMark()!=PaintType.EMPTY){
                        toweryType = east.getMark().isSecondary() ? MONEY : PAINT;
                    }
                }
                boolean useSecondaryColor = Util.getTowerPatternColor(assignedRuin, farthestRuinTile, toweryType);

                rc.attack(farthestRuinTile.getMapLocation(), useSecondaryColor);
                rc.setIndicatorString("farthest " + farthestRuinTile.getMapLocation().toString() + " " + assignedRuin.getMapLocation().toString());

                // uncommenting this causes soldiers to immediately lock in a tower for a select ruin
                MapLocation east = assignedRuin.getMapLocation().add(Direction.EAST);
                if (rc.canSenseLocation(east)){
                    MapInfo mi = rc.senseMapInfo(east);
                    if (mi.getMark() == PaintType.EMPTY){
                        if (rc.canMark(east)){
                            rc.mark(east, toweryType == MONEY ? true : false);
                        }
                    }
                }
            }


            return true;
        }
        return false;
    }


    public static boolean soldierRefill(RobotController rc) throws GameActionException{
        if (assignedRuin != null){
            MapInfo[] towerTiles = rc.senseNearbyMapInfos(assignedRuin.getMapLocation(), 8);
            int toBePainted = 0;

            if (towerTiles.length < 24){
                if (RobotPlayer.attemptRefill(rc, true)){
//                    rc.setIndicatorString("REFILLING RETURN TURE!");
                    return true;
                }
                else if (rc.getPaint() <= 5){
//                    attemptTowerBuild(rc);
//                    return;
                }
            }

            for (MapInfo mi : towerTiles){
                boolean isSecondary = Util.getTowerPatternColor(assignedRuin, mi, Util.getTypeTowerToBuild(rc, mi));
                if (mi.getPaint() == PaintType.EMPTY || (mi.getPaint().isSecondary() != isSecondary && mi.getPaint().isAlly())){
                    toBePainted++;
                }

                // refill if there is enemy tile because can't complete
                if (mi.getPaint().isEnemy()){
                    if (RobotPlayer.attemptRefill(rc, true)){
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
                if (RobotPlayer.attemptRefill(rc, true)){
                    rc.setIndicatorString("REFILLING RETURN TURE!");
                    return true;
                } else if (rc.getPaint() <= 5){
//                    attemptTowerBuild(rc);
//                    return;
                }
            }
        } else {
            // refill if no assigned ruin
            if (RobotPlayer.attemptRefill(rc, true)){
                rc.setIndicatorString("REFILLING RETURN TURE!");
                return true;
            } else if (rc.getPaint() < 5){
//                return;
            }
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
                assignedRuin = null;
                return false;
            }
            else if (!shouldWorkForTowerAtTarget(rc, assignedRuin, nearbyTiles)){
                assignedRuin = null;
                return false;
            }
        }
        else {
//            System.out.println("Cancel Towering");
            assignedRuin = null;
            return false;
        }
        return true;
    }


    public static void understandSurroundings(RobotController rc, MapInfo[] nearbyTiles, Global.GenericTowerType towerTypeRn) throws GameActionException {
        farthestRuinTile = null;
        tooFarRuinTile = null;

        for (MapInfo patternTile : nearbyTiles) {
            // remove common undesirable candidates
            if (patternTile.isWall()) continue;
            if (patternTile.hasRuin()) continue;
            // what else ^ is automatically undesirable?

            if ((assignedSRPCenter == null || assignedSRPCenter.getMapLocation().distanceSquaredTo(rc.getLocation())>16) && Util.isSRPCenter(patternTile.getMapLocation())) {
                assignedSRPCenter = patternTile;
            }

            boolean isPatternAlly = patternTile.getPaint().isAlly();
            boolean isPatternSecondary = patternTile.getPaint().isSecondary();

            int rcDistanceToTile = rc.getLocation().distanceSquaredTo(patternTile.getMapLocation());
            int patternDistanceToAssigned = assignedRuin != null ? patternTile.getMapLocation().distanceSquaredTo(assignedRuin.getMapLocation()) : Integer.MAX_VALUE;

            if (isPatternAlly) {
                if (nearestSafeTile !=  null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                    nearestSafeTile = patternTile;
                } else if (nearestSafeTile == null) {
                    nearestSafeTile = patternTile;
                }
            }

//             find tile for srp (non tower tile)
             // should be ignored if there is a robot tower built already?
            if (assignedSRPCenter != null && assignedRuin == null){
                boolean check = patternDistanceToAssigned>GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED;
                boolean otherCheck = patternTile.getMapLocation().distanceSquaredTo(assignedSRPCenter.getMapLocation())<=8;
                if (otherCheck) {
                    boolean color = Util.getSRPPaintColor(patternTile.getMapLocation(), assignedSRPCenter.getMapLocation());
                    if (check && (patternTile.getPaint() == PaintType.EMPTY || (isPatternAlly && color != isPatternSecondary))) {
                        if (targetNonTowerTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())){
                            targetNonTowerTile = patternTile;
                        } else if (targetNonTowerTile == null) {
                            targetNonTowerTile = patternTile;
                        }
                    }
                }
            }



            // check for tower tile
            if (assignedRuin == null) continue; // can't do rest without an assigned ruin
            if (patternDistanceToAssigned<=GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED){
                Global.GenericTowerType toweryType = towerTypeRn;
                MapLocation colorMark = assignedRuin.getMapLocation().add(Direction.EAST);
                if (rc.canSenseLocation(colorMark)){
                    MapInfo east = rc.senseMapInfo(colorMark);
                    if (east.getMark()!=PaintType.EMPTY){
                        toweryType = east.getMark().isSecondary() ? MONEY : PAINT;
                    }
                } else {
                    // maybe move towards it?
                    continue;
                }

                boolean useSecondaryColor  = Util.getTowerPatternColor(assignedRuin, patternTile, toweryType);;

                if ((patternTile.getPaint() == PaintType.EMPTY || (isPatternSecondary != useSecondaryColor && isPatternAlly))) {
                    if (RobotPlayer.canAttackSafely(rc, patternTile.getMapLocation())) {
                        if (farthestRuinTile != null && rcDistanceToTile < rc.getLocation().distanceSquaredTo(farthestRuinTile.getMapLocation()))
                        {
                            farthestRuinTile = patternTile;
                        }
                        else if (farthestRuinTile == null){
                            farthestRuinTile = patternTile;
                        }
                    }else {
                        tooFarRuinTile = patternTile;
                    }
                }
            }

        }
    }


}
