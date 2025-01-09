package generation_5;

import battlecode.common.*;

public class Soldier {

    static MapInfo assignedTile;
    static RobotInfo nearbyPaintTower;
    static MapInfo nearestSafeTile;
    static MapInfo assignedEnemyTile;

    public static void runSoldier(RobotController rc) throws GameActionException {

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();

//      attempt refill
        RobotPlayer.attemptRefill(rc);


        towerBuilding(rc, nearbyTiles);

        // srp building for now just paint whatever
//        for (MapInfo mapInfo : nearbyTiles) {
//            if (mapInfo.getPaint() == PaintType.EMPTY && rc.canAttack(mapInfo.getMapLocation())) {
//                rc.attack(mapInfo.getMapLocation());
//            }
//        }


        // if see enemy territory
        // go in and out
        if (assignedEnemyTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) < 20) {
            Direction dir = rc.getLocation().directionTo(assignedEnemyTile.getMapLocation());
            if (rc.canMove(dir)) {
                rc.move(dir);
            }
        } else if (assignedEnemyTile != null && rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation()) >= 20) {
            Direction dir = rc.getLocation().directionTo(nearestSafeTile.getMapLocation());
            if (rc.canMove(dir)) {
                rc.move(dir);
            }
        }

//      maybe only check every few turns?
//        Navigation.biasedWander(rc, new MapLocation(rc.getMapWidth()/2+2, rc.getMapHeight()/2+2), 5, 5);
        Navigation.wander(rc);
        // check if lots of people near that location?
        // if so choose perpendicular?
        Direction dir = rc.getLocation().directionTo(Navigation.wanderTarget);
        if (rc.canMove(dir)) {
            rc.move(dir);
        } else {
            Navigation.wanderTarget = null;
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

    static void towerBuilding(RobotController rc, MapInfo[] nearbyTiles) throws GameActionException {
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


            // Fill in any spots in the pattern with the appropriate paint.
            for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, GameConstants.VISION_RADIUS_SQUARED)) {
//                if (patternTile.getPaint().isAlly()) {
//                    if (rc.getLocation().distanceSquaredTo(patternTile.getMapLocation()) < rc.getLocation().distanceSquaredTo(nearestSafeTile.getMapLocation())){
//                        nearestSafeTile = patternTile;
//                    } else if (nearestSafeTile == null) {
//                        nearestSafeTile = patternTile;
//                    }
//                } else if (!patternTile.getPaint().isAlly() && patternTile.getPaint() != PaintType.EMPTY) {
//                    assignedEnemyTile = patternTile;
//                } else {
//                    assignedEnemyTile = null;
//                }

//                boolean useSecondaryColor = Util.getRuinPaintMarkNeeded(patternTile, assignedTile);
                boolean useSecondaryColor = patternTile.getMark().isSecondary();
                if ((patternTile.getPaint() == PaintType.EMPTY || (patternTile.getPaint().isSecondary() != useSecondaryColor && patternTile.getPaint().isAlly())) && !patternTile.hasRuin() && patternTile.getMark().isAlly()) {
                    if (rc.canAttack(patternTile.getMapLocation())) {
                        rc.attack(patternTile.getMapLocation(), useSecondaryColor);
                        rc.setIndicatorString("attacked " + patternTile.getMapLocation().x + " " + patternTile.getMapLocation().y);
                        // check if it was the last tile
                        if (Util.checkIfLastTileInPattern(patternTile, assignedTile)) {
                            // mark spot so that we dont come back?
                            attemptTowerBuild(rc);
//                            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc)){
//                                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc);
//                                rc.setTimelineMarker("Tower built", 0, 255, 0);
//                            }

                            assignedTile = null;
                            rc.setIndicatorString("looking for target");
                        }

                        break;
                    }
                }
            }
        }

    }

}
