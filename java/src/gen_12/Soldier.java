package gen_12;

import battlecode.common.*;

public class Soldier {

    static MapInfo assignedTile;
    static MapInfo nearestSafeTile;
    static MapInfo targetNonTowerTile;

    static boolean zerg = false;
    static boolean foundInitialEnemyTower;

    static MapInfo flaggedRuin;
    static int whenFlagged;



    public static void initSoldier(RobotController rc, boolean _zurg) throws GameActionException {
        // zerg rush?
//        if (rc.getRoundNum() < 5) {
//            zerg = true;
//            Navigation.wanderTarget = new MapLocation(rc.getMapWidth()-1 - Navigation.spawnLocation.x, rc.getMapHeight()-1 - Navigation.spawnLocation.y);
//        }

        if (!zerg){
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
    }



    public static void runSoldier(RobotController rc) throws GameActionException {
        // attempt refill
        // depending on how far away it is scale minimum paint it needs before refilling
        // that way it can make it back

        // check if can complete tower

//        if(soldierRefill(rc)){
//            return;
//        }

        if (RobotPlayer.attemptRefill(rc, true)){
            return;
        }

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();

        // will tower build and check for safe tiles
        // if not check for safe tiles
        attackTowerIfPossible(rc);


        if(!towerBuilding(rc, nearbyTiles)){
            scanForNonTowerAndSafetyTile(rc, nearbyTiles);
        }


        // resense
        if (targetNonTowerTile != null && rc.canSenseLocation(targetNonTowerTile.getMapLocation())){
            if (assignedTile == null){
                targetNonTowerTile = rc.senseMapInfo(targetNonTowerTile.getMapLocation());
            } else if (assignedTile.getMapLocation().distanceSquaredTo(targetNonTowerTile.getMapLocation())<=GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED){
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
                rc.setIndicatorString("ack non tower "  + targetNonTowerTile.getMapLocation() + " asigned? " + (assignedTile != null));
                rc.attack(targetNonTowerTile.getMapLocation(), Util.getSRPPaintColor(targetNonTowerTile.getMapLocation()));


                // try to complete possible pattern
                MapLocation[] centers = Util.getSRPCenters(targetNonTowerTile.getMapLocation());
                MapLocation closest = centers[0];
                boolean didComplete = false;
                for (MapLocation center : centers) {
                    if (rc.canCompleteResourcePattern(center)) {
                        System.out.println("Center: " + center.x + " " + center.y);
                        rc.completeResourcePattern(center);
                        didComplete = true;
                    } else {

                        if (rc.getLocation().distanceSquaredTo(center)<rc.getLocation().distanceSquaredTo(closest) && rc.getRoundNum() < 30){
                            closest = center;
                        }
                    }
                }

                // if it didn't complete pattern, go to the center of it
                if (!didComplete){
                    Navigation.bugNav(rc, closest);
                }

                targetNonTowerTile = null;
                Navigation.lastLeftInBugNav = null;
            }

            // other wise go to it  but check if attacked already, BECUZ THAT MEANS TOWERBUILDING ATTACKED ALREADY
            else if (rc.isActionReady() && !Navigation.bugNav(rc, targetNonTowerTile.getMapLocation())) {
                targetNonTowerTile = null;
                Navigation.lastLeftInBugNav = null;
                System.out.println("cant move towards empty tile");
            }
        }

        else if (targetNonTowerTile != null && !targetNonTowerTile.getMark().isAlly() && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20) {
            if (!Navigation.bugNav(rc, nearestSafeTile.getMapLocation())) {
                nearestSafeTile = null;
                Navigation.lastLeftInBugNav = null;
            }
        }


        if (Navigation.wanderTarget == null) {
            int spreadOutOrCenter = Global.rng.nextInt(2);

            if (assignedTile != null){
                Navigation.biasedWander(rc, assignedTile.getMapLocation(), 5, 5);
            } else {
                if (spreadOutOrCenter == 0 && rc.getRoundNum() > 40){
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
                } else {
                    Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth(), rc.getMapHeight());
                }
            }
        }

        // dont wander if there is an assigned ruin
        if (rc.isMovementReady() && assignedTile == null) {
            rc.setIndicatorString("Wander Target " + Navigation.wanderTarget.x + " " + Navigation.wanderTarget.y);
            if (!Navigation.bugNavAvoidEnemy(rc, Navigation.wanderTarget)) {
                Navigation.wanderTarget = null;
                Navigation.lastLeftInBugNav = null;
            }
        }
        // try to reach assigned tile if not already
        else if (rc.isMovementReady() && assignedTile != null && rc.getLocation().distanceSquaredTo(assignedTile.getMapLocation())>8){
            if (!Navigation.bugNav(rc, assignedTile.getMapLocation())){
                rc.setIndicatorString("cant reach assigned tile " + assignedTile.getMapLocation().toString());
            }
        }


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
        if (!zerg){
            MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
            if (!currentTile.getPaint().isAlly() && RobotPlayer.canAttackSafely(rc, rc.getLocation())) {
                rc.attack(rc.getLocation());
            }
        }


        RobotPlayer.scanRefillTower(rc);
    }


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

    static void zergRush(RobotController rc) throws GameActionException{
        if (zerg){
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
//                    zerg = false;
                    Navigation.wanderTarget = Navigation.spawnLocation;
                    if (rc.canSenseLocation(Navigation.spawnLocation)){
                        zerg = false;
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


    static boolean shouldWorkForTowerAtTarget(RobotController rc, MapInfo tile) throws GameActionException {
        if (!tile.hasRuin()) return false;
        if (rc.canSenseRobotAtLocation(tile.getMapLocation())) return false;

        if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation()) && (rc.getRoundNum() - whenFlagged) < 10){
            return false;
        } else if (flaggedRuin != null && flaggedRuin.getMapLocation().equals(tile.getMapLocation())){
            flaggedRuin = null;
            whenFlagged = 0;
        }




        // check how many tiles there are to even paint
        MapInfo[] towerTiles = rc.senseNearbyMapInfos(tile.getMapLocation(), 8);
        int toBePainted = 0;
        int enemyTiles = 0;


        for (MapInfo mi : towerTiles){
            boolean isSecondary = Util.getTowerPatternColor(rc, tile, mi, Util.getTypeTowerToBuild(rc, mi));
            if (mi.getPaint() == PaintType.EMPTY || (mi.getPaint().isSecondary() != isSecondary && mi.getPaint().isAlly())){
                toBePainted++;
            }
            if (mi.getPaint().isEnemy()){
                enemyTiles++;
            }

        }

        if (toBePainted <= 0) return false;


        if (enemyTiles > 0){
            flaggedRuin = tile;
            whenFlagged = rc.getRoundNum();
            return false;
        }


//        // in early game, check if a ruin has enemy tiles near it, because then its not worth to complete it since we don't have enough mopping
//        if (rc.getRoundNum() < 30){
//            MapInfo[] mis = rc.senseNearbyMapInfos(tile.getMapLocation(), 8);
//            for (MapInfo mi : mis){
//                if (mi.getPaint().isEnemy()){
//                    return false;
//                }
//            }
//        }


        // check if there are enemy tiles near ruin
        return true;
    }

    static void attemptTowerBuild(RobotController rc) throws GameActionException {
        if (rc.getNumberTowers() < 25) {

            if (rc.getLocation().distanceSquaredTo(assignedTile.getMapLocation()) > GameConstants.BUILD_TOWER_RADIUS_SQUARED && rc.senseNearbyRobots(assignedTile.getMapLocation(), GameConstants.BUILD_TOWER_RADIUS_SQUARED, rc.getTeam()).length < 1){
                Navigation.bugNavAvoidEnemy(rc, assignedTile.getMapLocation());
            } else {
                if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedTile.getMapLocation())) {
                    RobotPlayer.overrideRefill = true;
                    rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedTile.getMapLocation());
                    rc.setTimelineMarker("Tower Built", 0, 255, 0);
                    assignedTile = null;
                } else if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation())) {
                    RobotPlayer.overrideRefill = true;
                    rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation());
                    rc.setTimelineMarker("Tower Built", 0, 255, 0);
                    assignedTile = null;
                } else if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedTile.getMapLocation())){
                    rc.completeTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, assignedTile.getMapLocation());
                    rc.setTimelineMarker("Tower Built", 0, 255, 0);
                    assignedTile = null;
                }
            }
        }
    }


    static void scanForNonTowerAndSafetyTile(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException{
        targetNonTowerTile = null;
        MapInfo tempTile = null;

        for (MapInfo patternTile : nearbyTiles) {
            if (Util.isSRPCenter(patternTile.getMapLocation())) {
                if(rc.canCompleteResourcePattern(patternTile.getMapLocation())){
                    rc.completeResourcePattern(patternTile.getMapLocation());
                }
            }

            if (patternTile.getPaint().isAlly()) {
                if (nearestSafeTile !=  null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                    nearestSafeTile = patternTile;
                } else if (nearestSafeTile == null) {
                    nearestSafeTile = patternTile;
                }
            }


            boolean color = Util.getSRPPaintColor(patternTile.getMapLocation());


            if (rc.getRoundNum() > 20){
                if (targetNonTowerTile == null && (patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isAlly() && color != patternTile.getPaint().isSecondary())) && !patternTile.hasRuin() && (patternTile.isPassable() || patternTile.getMapLocation().equals(rc.getLocation()))) {
                    if (tempTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                        tempTile = patternTile;
                    } else if (tempTile == null) {
                        tempTile = patternTile;
                    }
                }
            }

        }

        if (tempTile != null) {
            targetNonTowerTile = tempTile;
            rc.setIndicatorString("Empty " + targetNonTowerTile.getMapLocation());
        }
    }




    static boolean towerBuilding(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
        targetNonTowerTile = null;
        // Search for a nearby ruin to complete.
        if (assignedTile == null && rc.getNumberTowers() < 25) {
            if (rc.getTeam() == Team.B) {
                for (int i = nearbyTiles.length; --i >= 0; ) {
                    if (shouldWorkForTowerAtTarget(rc, nearbyTiles[i])) {
                        assignedTile = nearbyTiles[i];
                        break;
                    }
                }
            } else {
                for (MapInfo tile : nearbyTiles) {
                    if (shouldWorkForTowerAtTarget(rc, tile)) {
                        assignedTile = tile;
                        break;
                    }
                }
            }
        } else if (assignedTile != null && rc.getNumberTowers() < 25){
            if (rc.canSenseRobotAtLocation(assignedTile.getMapLocation())) {
                assignedTile = null;
            }
            else if (shouldWorkForTowerAtTarget(rc, assignedTile)){
                attemptTowerBuild(rc);
            } else {
                assignedTile = null;
            }
        }
        else {
            System.out.println("Cancel Towering");
            assignedTile = null;
        }

//        Global.GenericTowerType tower = Util.getTypeTowerToBuild(rc, assignedTile);

        if (rc.getNumberTowers() < 25 && assignedTile != null) {
            rc.setIndicatorString("have target!  " + assignedTile.getMapLocation().x + " " + assignedTile.getMapLocation().y);

            MapInfo farthestTile = null;
            MapInfo tooFarTile = null;
            MapInfo tempTile = null;

//            nearbyTiles = rc.senseNearbyMapInfos(assignedTile.getMapLocation(), 8);
            for (MapInfo patternTile : nearbyTiles) {
                if (patternTile.getPaint().isAlly()) {
                    if (nearestSafeTile !=  null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                        nearestSafeTile = patternTile;
                    } else if (nearestSafeTile == null) {
                        nearestSafeTile = patternTile;
                    }
                }


                if (rc.getRoundNum() > 20){
                    boolean check = patternTile.getMapLocation().distanceSquaredTo(assignedTile.getMapLocation())>GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED;
                    boolean color = Util.getSRPPaintColor(patternTile.getMapLocation());
                    if (targetNonTowerTile == null && (patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isAlly() && color != patternTile.getPaint().isSecondary() && !patternTile.getMark().isAlly())) && !patternTile.hasRuin() && (patternTile.isPassable() || rc.getLocation().equals(patternTile.getMapLocation())) && check) {
                        if (tempTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                            tempTile = patternTile;
                        } else if (tempTile == null) {
                            tempTile = patternTile;
                        }
                    }
                }


                // check for tower tile
                if (patternTile.getMapLocation().distanceSquaredTo(assignedTile.getMapLocation())<=GameConstants.RESOURCE_PATTERN_RADIUS_SQUARED){
                    boolean useSecondaryColor = Util.getTowerPatternColor(rc, assignedTile, patternTile, Util.getTypeTowerToBuild(rc, assignedTile));
                    if ((patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isSecondary() != useSecondaryColor && patternTile.getPaint().isAlly())) && !patternTile.hasRuin()) {
                        if (RobotPlayer.canAttackSafely(rc, patternTile.getMapLocation())) {
                            if (farthestTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(farthestTile.getMapLocation()))
                            {
                                farthestTile = patternTile;
                            }
                            else if (farthestTile == null){
                                farthestTile = patternTile;
                            }
                        }else {
                            tooFarTile = patternTile;
                        }
                    }
                }

            }

            if (tempTile != null) {
                targetNonTowerTile = tempTile;
            }


            // means no more building left to do
            if (farthestTile == null && tooFarTile == null){
                if (rc.getChips() > 1000){
                    attemptTowerBuild(rc);
                }
            }



            if (farthestTile == null){
                if (tooFarTile != null && Navigation.bugNav(rc, tooFarTile.getMapLocation())) {
//                    boolean useSecondaryColor = tooFarTile.getMark().isSecondary();
                    boolean useSecondaryColor = Util.getTowerPatternColor(rc, assignedTile, tooFarTile, Util.getTypeTowerToBuild(rc, assignedTile));
                    if (RobotPlayer.canAttackSafely(rc, tooFarTile.getMapLocation())) {
                        rc.setIndicatorString("attacked too far" + tooFarTile.getMapLocation().x + " " + tooFarTile.getMapLocation().y);
                        rc.attack(tooFarTile.getMapLocation(), useSecondaryColor);
                    }

                    attemptTowerBuild(rc);

//                    assignedTile = null;
//                    rc.setIndicatorString("looking for target");

                }
            }

            else {
//                boolean useSecondaryColor = farthestTile.getMark().isSecondary();
                boolean useSecondaryColor = Util.getTowerPatternColor(rc, assignedTile, farthestTile, Util.getTypeTowerToBuild(rc, assignedTile));
                rc.attack(farthestTile.getMapLocation(), useSecondaryColor);
                rc.setIndicatorString("farthest " + farthestTile.getMapLocation().toString() + " " + assignedTile.getMapLocation().toString());

                attemptTowerBuild(rc);

//                assignedTile = null;
//                rc.setIndicatorString("looking for target");

            }

            return true;
        }
        return false;

    }


    public static boolean soldierRefill(RobotController rc) throws GameActionException{
        if (assignedTile != null){
            MapInfo[] towerTiles = rc.senseNearbyMapInfos(assignedTile.getMapLocation(), 8);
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
                boolean isSecondary = Util.getTowerPatternColor(rc, assignedTile, mi, Util.getTypeTowerToBuild(rc, mi));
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


}
