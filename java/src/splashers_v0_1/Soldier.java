package splashers_v0_1;

import battlecode.common.*;

public class Soldier {

    static MapInfo assignedTile;
    static RobotInfo nearbyPaintTower;
    static MapInfo nearestSafeTile;
    static MapInfo assignedEnemyTile;

    public static void runSoldier(RobotController rc) throws GameActionException {

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();

        // attempt refill
        if (RobotPlayer.attemptRefill(rc)){
            return;
        }


        // will tower build and check for safe tiles
        // if not check for safe tiles
        MapInfo tempTile = null;
        if(!towerBuilding(rc, nearbyTiles)){
            for (MapInfo patternTile : nearbyTiles) {
                if (patternTile.getPaint().isAlly()) {
                    if (nearestSafeTile !=  null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
                        nearestSafeTile = patternTile;
                    } else if (nearestSafeTile == null) {
                        nearestSafeTile = patternTile;
                    }
                }

                if (assignedEnemyTile == null && patternTile.getPaint() == PaintType.EMPTY && !patternTile.hasRuin() && patternTile.isPassable()) {
                    if (tempTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(tempTile.getMapLocation())){
                        tempTile = patternTile;
                    } else if (tempTile == null) {
                        tempTile = patternTile;
                    }
                }
            }


//            if (team.a == rc.getteam()) {
//                for (int i = nearbytiles.length; --i >= 0;) {
//                    mapinfo patterntile = nearbytiles[i];
//                    if (patterntile.getpaint().isally()) {
//                        if (nearestsafetile !=  null && rc.getlocation().distancesquaredto(patterntile.getmaplocation()) < rc.getlocation().distancesquaredto(nearestsafetile.getmaplocation())) {
//                            nearestsafetile = patterntile;
//                        } else if (nearestsafetile == null) {
//                            nearestsafetile = patterntile;
//                        }
//                    }
//
//                    if (assignedenemytile == null && patterntile.getpaint() == painttype.empty) {
//                        assignedenemytile = patterntile;
//                    }
//                }
//            } else {
//                for (mapinfo patterntile : nearbytiles) {
//                    if (patterntile.getpaint().isally()) {
//                        if (nearestsafetile !=  null && rc.getlocation().distancesquaredto(patterntile.getmaplocation()) < rc.getlocation().distancesquaredto(nearestsafetile.getmaplocation())) {
//                            nearestsafetile = patterntile;
//                        } else if (nearestsafetile == null) {
//                            nearestsafetile = patterntile;
//                        }
//                    }
//
//                    if (assignedenemytile == null && patterntile.getpaint() == painttype.empty) {
//                        assignedenemytile = patterntile;
//                    }
//                }
//            }

        }
        if (tempTile != null) {
            assignedEnemyTile = tempTile;
        }

        // srp building for now just paint whatever
//        for (MapInfo mapInfo : nearbyTiles) {
//            if (mapInfo.getPaint() == PaintType.EMPTY && rc.canAttack(mapInfo.getMapLocation())) {
//                rc.attack(mapInfo.getMapLocation());
//            }
//        }


        // if see enemy territory
        // go in and out
        if (assignedEnemyTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20) {
            if (rc.canAttack(assignedEnemyTile.getMapLocation())){
                rc.attack(assignedEnemyTile.getMapLocation());
                assignedEnemyTile = null;
            }
            else if (!Navigation.bugNav(rc, assignedEnemyTile.getMapLocation())) {
                assignedEnemyTile = null;
            }
        } else if (assignedEnemyTile != null && nearestSafeTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20) {
            if (!Navigation.bugNav(rc, nearestSafeTile.getMapLocation())) {
                nearestSafeTile = null;
            }
        }

//      maybe only check every few turns?
        int spreadOutOrCenter = Parameters.rng.nextInt(2);
        if (spreadOutOrCenter == 0){
            Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()*2/3, rc.getMapHeight()*2/3);
        } else {
            Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2, rc.getMapHeight()/2), rc.getMapWidth()/3, rc.getMapHeight()/3);
        }

        rc.setIndicatorString("Wander Target " + Navigation.wanderTarget.x + " " + Navigation.wanderTarget.y);

        if (Navigation.bugNav(rc, Navigation.wanderTarget)) {

        }

        if (rc.canSenseLocation(Navigation.wanderTarget)) {
            if (!rc.senseMapInfo(Navigation.wanderTarget).isPassable()){
                Navigation.wanderTarget = null;
            }
        }



        // Try to paint beneath us as we walk to avoid paint penalties.
        // Avoiding wasting paint by re-painting our own tiles.
        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (!currentTile.getPaint().isAlly() && rc.canAttack(rc.getLocation())) {
            rc.attack(rc.getLocation());
        }

        RobotPlayer.scanRefillTower(rc, nearbyTiles);
    }


    static boolean shouldWorkForTowerAtTarget(RobotController rc, MapInfo tile) throws GameActionException {
        if (!tile.hasRuin()) return false;
        if (rc.canSenseRobotAtLocation(tile.getMapLocation())) return false;


        // check if there are enemy tiles near ruin
        return true;
//        MapInfo[] mapInfos = rc.senseNearbyMapInfos(tile.getMapLocation(), 4);
//
//        for (MapInfo mi : mapInfos) {
//            if (mi.getPaint() == PaintType.EMPTY && !mi.hasRuin()) {
//                return true;
//            }
//        }
//
//        return false;
    }

    static void attemptTowerBuild(RobotController rc) throws GameActionException {

        if (rc.getNumberTowers() < 25) {
            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedTile.getMapLocation())) {
                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, assignedTile.getMapLocation());
                rc.setTimelineMarker("Tower Built", 0, 255, 0);
            } else if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation())) {
                rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, assignedTile.getMapLocation());
                rc.setTimelineMarker("Tower Built", 0, 255, 0);
            }

        }

    }

    static boolean towerBuilding(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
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
        } else if (rc.getNumberTowers() < 25){
            if (rc.canSenseRobotAtLocation(assignedTile.getMapLocation())) {
                assignedTile = null;
            }
            else {
                attemptTowerBuild(rc);
            }
        }
        else {
            assignedTile = null;
        }

        if (rc.getNumberTowers() < 25 && assignedTile != null) {
            rc.setIndicatorString("have target!  " + assignedTile.getMapLocation().x + " " + assignedTile.getMapLocation().y);
            MapLocation targetLoc = assignedTile.getMapLocation();
            Direction dir = rc.getLocation().directionTo(targetLoc);
            if (rc.canMove(dir))
                rc.move(dir);


            UnitType tower = Util.getTypeTowerToBuild();
            MapLocation shouldBeMarked = assignedTile.getMapLocation().subtract(dir);
            if (rc.canSenseLocation(shouldBeMarked) && rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(tower, targetLoc)){
                rc.markTowerPattern(tower, targetLoc);
            }


            MapInfo farthestTile = null;
            MapInfo tooFarTile = null;
            for (MapInfo patternTile : nearbyTiles) {

//                if (patternTile.getPaint().isAlly()) {
//                    if (nearestSafeTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())) {
//                        nearestSafeTile = patternTile;
//                    } else if (nearestSafeTile == null) {
//                        nearestSafeTile = patternTile;
//                    }
//                }
//
//                if (assignedEnemyTile == null && patternTile.getPaint() == PaintType.EMPTY) {
//                    assignedEnemyTile = patternTile;
//                }


                boolean useSecondaryColor = patternTile.getMark().isSecondary();
                if ((patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isSecondary() != useSecondaryColor && patternTile.getPaint().isAlly())) && !patternTile.hasRuin() && patternTile.getMark().isAlly()) {
                    if (rc.canAttack(patternTile.getMapLocation())) {
                        if (farthestTile != null && rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) > rc.getLocation().distanceSquaredTo(farthestTile.getMapLocation()))
                        {
                            farthestTile = patternTile;
                        }
                        else if (farthestTile == null){
                            farthestTile = patternTile;
                        }

                        break;
                    }else {
                        tooFarTile = patternTile;
                    }
                }
            }

            if (farthestTile == null){
                if (tooFarTile != null && Navigation.bugNav(rc, tooFarTile.getMapLocation())) {
                    boolean useSecondaryColor = tooFarTile.getMark().isSecondary();
                    rc.attack(tooFarTile.getMapLocation(), useSecondaryColor);
//                    rc.setIndicatorString("attacked " + farthestTile.getMapLocation().x + " " + farthestTile.getMapLocation().y);
                    // check if it was the last tile
                    if (Util.checkIfLastTileInPattern(tooFarTile, assignedTile)) {
                        // mark spot so that we dont come back?
                        attemptTowerBuild(rc);
//                            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc)){
//                                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc);
//                                rc.setTimelineMarker("Tower built", 0, 255, 0);
//                            }

                        assignedTile = null;
                        rc.setIndicatorString("looking for target");
                    }
                }
            }

            else {
                boolean useSecondaryColor = farthestTile.getMark().isSecondary();
                rc.attack(farthestTile.getMapLocation(), useSecondaryColor);
                rc.setIndicatorString("attacked " + farthestTile.getMapLocation().x + " " + farthestTile.getMapLocation().y);
                // check if it was the last tile
                if (Util.checkIfLastTileInPattern(farthestTile, assignedTile)) {
                    // mark spot so that we dont come back?
                    attemptTowerBuild(rc);
//                            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc)){
//                                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc);
//                                rc.setTimelineMarker("Tower built", 0, 255, 0);
//                            }

                    assignedTile = null;
                    rc.setIndicatorString("looking for target");
                }
            }

            return true;
        }
        return false;

    }

}
